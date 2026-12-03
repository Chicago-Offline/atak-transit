package com.atakmap.android.transit.plugin;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Route-line geometry: fetched per agency, cached on disk, decoded on demand.
 *
 * The geometry cannot ship inside the plugin. Deduplicated to one polyline per
 * (route, direction) and simplified at ~9 m it is 2.8 MB across the 87
 * agencies that publish usable shapes -- against an APK that is currently
 * 113 KB. So tools/fetch_shapes.py publishes one file per agency to the repo
 * and this pulls only the agencies the user actually switched on. Someone
 * running Chicago pays 55 KB once, not 2.8 MB.
 *
 * Everything here is advisory. A route line that fails to download is a map
 * without route lines, never a map without vehicles, so every failure path
 * ends in a log line and an empty list.
 */
final class ShapeStore {

    private static final String TAG = "TransitShapes";

    private static final String BASE =
            "https://raw.githubusercontent.com/Chicago-Offline/atak-transit/main/shapes/";

    /**
     * Schedule geometry changes when an agency reroutes a line, which is a
     * seasonal event, not a daily one. Re-checking once a month is far more
     * often than the data actually moves and still costs one conditional GET.
     */
    private static final long MAX_AGE_MS = 30L * 24 * 60 * 60 * 1000;

    /** A published file is tens of KB; a megabyte means something is wrong. */
    private static final int MAX_BODY = 4 * 1024 * 1024;

    static final class Line {
        String routeId;
        int direction;
        String mode;
        /** Route colour from the GTFS feed, or 0 when the agency left it blank. */
        int color;
        /** Interleaved lat, lon. Flat because it is handed straight to a decoder. */
        double[] pts;
    }

    private final File dir;
    private final ExecutorService io =
            Executors.newSingleThreadExecutor(new java.util.concurrent.ThreadFactory() {
                @Override
                public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "transit-shapes");
                    t.setDaemon(true);
                    return t;
                }
            });

    private final Map<String, List<Line>> memory = new HashMap<>();
    private final Set<String> inFlight = new HashSet<>();

    /**
     * Agencies the publisher has no geometry for. 28 of the registry's rows
     * have a dead, moved or key-walled static GTFS URL, so their file will
     * 404 every time. Without this the plugin would re-request them on every
     * single poll, forever.
     */
    private final Set<String> absent = new HashSet<>();

    ShapeStore(File cacheRoot) {
        this.dir = new File(cacheRoot, "transit-shapes");
    }

    /** Decoded geometry if it is already in memory. Never touches disk or network. */
    synchronized List<Line> peek(String agencyId) {
        List<Line> v = memory.get(agencyId);
        return v == null ? null : v;
    }

    /**
     * Ensure the agency's geometry is loaded, fetching it if needed.
     * Returns immediately; onReady runs on the io thread once something new
     * is available, and not at all when nothing changed.
     */
    void request(final String agencyId, final Runnable onReady) {
        synchronized (this) {
            if (memory.containsKey(agencyId) || absent.contains(agencyId)
                    || inFlight.contains(agencyId)) {
                return;
            }
            inFlight.add(agencyId);
        }
        io.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    List<Line> lines = load(agencyId);
                    synchronized (ShapeStore.this) {
                        if (lines != null) {
                            memory.put(agencyId, lines);
                        }
                    }
                    if (lines != null && onReady != null) {
                        onReady.run();
                    }
                } catch (Throwable t) {
                    // Geometry is decoration. Nothing it does should be able to
                    // take the vehicle layer down with it.
                    Log.w(TAG, "shape load failed for " + agencyId, t);
                } finally {
                    synchronized (ShapeStore.this) {
                        inFlight.remove(agencyId);
                    }
                }
            }
        });
    }

    /** Disk first, then network. Runs only on the io thread. */
    private List<Line> load(String agencyId) {
        File f = new File(dir, agencyId + ".json");
        long age = f.isFile() ? System.currentTimeMillis() - f.lastModified() : Long.MAX_VALUE;

        if (f.isFile() && age < MAX_AGE_MS) {
            List<Line> cached = parseFile(f, agencyId);
            if (cached != null) {
                return cached;
            }
            // Truncated or half-written file. Drop it and re-fetch rather than
            // leave the agency permanently broken by one bad cache write.
            Log.w(TAG, "discarding unreadable cache for " + agencyId);
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }

        FeedClient.Response r = FeedClient.get(BASE + agencyId + ".json", null, null);
        if (r.code == 404) {
            synchronized (this) {
                absent.add(agencyId);
            }
            Log.d(TAG, "no published geometry for " + agencyId);
            return null;
        }
        if (r.code != 200 || r.body == null || r.body.length == 0) {
            // Offline, or the publisher is having a bad day. If a stale copy
            // exists, month-old route lines beat no route lines.
            if (f.isFile()) {
                Log.d(TAG, "serving stale geometry for " + agencyId
                        + " (http " + r.code + ")");
                return parseFile(f, agencyId);
            }
            Log.d(TAG, "shape fetch failed for " + agencyId + ": http " + r.code
                    + (r.error == null ? "" : " " + r.error));
            return null;
        }
        if (r.body.length > MAX_BODY) {
            Log.w(TAG, "shape file for " + agencyId + " is implausibly large, ignoring");
            return null;
        }

        List<Line> lines = parseBytes(r.body, agencyId);
        if (lines != null) {
            writeCache(f, r.body, agencyId);
        }
        return lines;
    }

    private void writeCache(File f, byte[] body, String agencyId) {
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        // Write beside the target and rename, so a kill mid-write cannot leave
        // a half file that parses as valid JSON with half the routes missing.
        File tmp = new File(f.getAbsolutePath() + ".part");
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(tmp);
            out.write(body);
            out.flush();
            out.close();
            out = null;
            if (!tmp.renameTo(f)) {
                //noinspection ResultOfMethodCallIgnored
                tmp.delete();
                Log.w(TAG, "could not install shape cache for " + agencyId);
            }
        } catch (IOException e) {
            Log.w(TAG, "could not cache shapes for " + agencyId + ": " + e.getMessage());
            //noinspection ResultOfMethodCallIgnored
            tmp.delete();
        } finally {
            Registry.quietClose(out);
        }
    }

    private List<Line> parseFile(File f, String agencyId) {
        java.io.FileInputStream in = null;
        try {
            in = new java.io.FileInputStream(f);
            return parseBytes(FeedClient.readAll(in), agencyId);
        } catch (IOException e) {
            return null;
        } finally {
            Registry.quietClose(in);
        }
    }

    private List<Line> parseBytes(byte[] body, String agencyId) {
        try {
            JSONObject root = new JSONObject(new String(body, "UTF-8"));
            JSONArray arr = root.optJSONArray("lines");
            if (arr == null) {
                return null;
            }
            List<Line> out = new ArrayList<>(arr.length());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) {
                    continue;
                }
                double[] pts = decode(o.optString("p", ""));
                if (pts == null || pts.length < 4) {
                    continue;
                }
                Line ln = new Line();
                ln.routeId = o.optString("r", "");
                ln.direction = o.optInt("d", 0);
                ln.mode = o.optString("m", "bus");
                ln.color = RouteTable.parseColor(o.optString("c", null));
                ln.pts = pts;
                out.add(ln);
            }
            Log.d(TAG, "decoded " + out.size() + " route lines for " + agencyId);
            return Collections.unmodifiableList(out);
        } catch (Exception e) {
            Log.w(TAG, "malformed shape file for " + agencyId + ": " + e.getMessage());
            return null;
        }
    }

    /**
     * Google encoded polyline, precision 5. Chosen by the publisher purely for
     * size -- straight track costs about two bytes a point instead of the
     * twenty-two a JSON float pair would -- and it decodes in a single pass
     * with no allocation per point.
     */
    static double[] decode(String s) {
        if (s == null || s.isEmpty()) {
            return null;
        }
        int n = s.length();
        // Two chars is the shortest a coordinate pair can be, so this is a
        // safe upper bound and the array gets trimmed once at the end.
        double[] buf = new double[(n / 2 + 1) * 2];
        int w = 0;
        int lat = 0;
        int lon = 0;
        int i = 0;
        while (i < n) {
            int delta;
            int shift = 0;
            int result = 0;
            int b;
            do {
                if (i >= n) {
                    return null;
                }
                b = s.charAt(i++) - 63;
                if (b < 0) {
                    return null;
                }
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            delta = ((result & 1) != 0) ? ~(result >> 1) : (result >> 1);
            lat += delta;

            shift = 0;
            result = 0;
            do {
                if (i >= n) {
                    return null;
                }
                b = s.charAt(i++) - 63;
                if (b < 0) {
                    return null;
                }
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            delta = ((result & 1) != 0) ? ~(result >> 1) : (result >> 1);
            lon += delta;

            if (w + 2 > buf.length) {
                return null;
            }
            buf[w++] = lat / 1e5;
            buf[w++] = lon / 1e5;
        }
        if (w == buf.length) {
            return buf;
        }
        double[] out = new double[w];
        System.arraycopy(buf, 0, out, 0, w);
        return out;
    }

    void shutdown() {
        io.shutdownNow();
    }
}
