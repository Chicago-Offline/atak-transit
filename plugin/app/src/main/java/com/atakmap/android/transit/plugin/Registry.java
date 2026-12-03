package com.atakmap.android.transit.plugin;

import android.content.Context;

import com.atakmap.coremap.log.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The agency registry.
 *
 * Load order: a remote URL (if configured) -> the last good cached copy ->
 * the asset baked into the APK. The whole point of the design is that a dead
 * agency URL is a data fix, not an APK release and a signing round-trip, so the
 * remote copy always wins when it parses.
 */
final class Registry {

    private static final String TAG = "TransitRegistry";
    private static final String ASSET = "transit-registry.json";
    private static final String CACHE = "transit-registry-cache.json";
    private static final Charset UTF8 = Charset.forName("UTF-8");

    private final Context pluginContext;
    private final File cacheDir;

    private List<Agency> agencies = new ArrayList<>();
    private final Map<String, double[]> metroCenters = new HashMap<>();
    private final Map<String, String> metroNames = new HashMap<>();
    private String generatedAt = "unknown";
    private String origin = "asset";

    Registry(Context pluginContext, File cacheDir) {
        this.pluginContext = pluginContext;
        this.cacheDir = cacheDir;
    }

    List<Agency> all() {
        return agencies;
    }

    String generatedAt() {
        return generatedAt;
    }

    String origin() {
        return origin;
    }

    Map<String, String> metroNames() {
        return metroNames;
    }

    double[] metroCenter(String metro) {
        return metroCenters.get(metro);
    }

    Agency byId(String id) {
        for (Agency a : agencies) {
            if (a.id.equals(id))
                return a;
        }
        return null;
    }

    /** Loads cache if present, otherwise the bundled asset. Never throws. */
    void load() {
        File cached = new File(cacheDir, CACHE);
        if (cached.isFile() && cached.length() > 0) {
            try {
                parse(new String(FeedClient.readAll(new java.io.FileInputStream(cached)), UTF8), "cache");
                return;
            } catch (Exception e) {
                Log.w(TAG, "cached registry unreadable, falling back to asset", e);
            }
        }
        loadAsset();
    }

    void loadAsset() {
        InputStream in = null;
        try {
            in = pluginContext.getAssets().open(ASSET);
            parse(new String(FeedClient.readAll(in), UTF8), "asset");
        } catch (Exception e) {
            Log.e(TAG, "bundled registry failed to load", e);
        } finally {
            quietClose(in);
        }
    }

    /**
     * Fetches a remote registry and, if it parses into at least one agency,
     * caches and adopts it. A malformed download leaves the current list alone.
     */
    boolean refreshRemote(String url) {
        if (url == null || url.length() == 0)
            return false;
        try {
            FeedClient.Response resp = FeedClient.get(url, null, null);
            if (!resp.ok()) {
                Log.w(TAG, "registry fetch HTTP " + resp.code + " for " + url);
                return false;
            }
            String body = new String(resp.body, UTF8);
            List<Agency> probe = parseAgencies(new JSONObject(body));
            if (probe.isEmpty()) {
                Log.w(TAG, "remote registry parsed to zero agencies, ignoring");
                return false;
            }
            File out = new File(cacheDir, CACHE);
            FileOutputStream fos = new FileOutputStream(out);
            try {
                fos.write(resp.body);
            } finally {
                quietClose(fos);
            }
            parse(body, "remote");
            return true;
        } catch (Exception e) {
            Log.w(TAG, "remote registry refresh failed: " + url, e);
            return false;
        }
    }

    private void parse(String json, String from) throws Exception {
        JSONObject root = new JSONObject(json);
        List<Agency> list = parseAgencies(root);
        if (list.isEmpty())
            throw new IllegalStateException("registry contained no usable agencies");
        metroCenters.clear();
        metroNames.clear();
        JSONObject metros = root.optJSONObject("metros");
        if (metros != null) {
            for (java.util.Iterator<String> it = metros.keys(); it.hasNext();) {
                String key = it.next();
                JSONObject m = metros.optJSONObject(key);
                if (m == null)
                    continue;
                JSONArray c = m.optJSONArray("center");
                if (c != null && c.length() == 2)
                    metroCenters.put(key, new double[] {
                            c.optDouble(0), c.optDouble(1)
                    });
                metroNames.put(key, m.optString("name", key));
            }
        }
        agencies = list;
        generatedAt = root.optString("generated_at", "unknown");
        origin = from;
        Log.d(TAG, "loaded " + list.size() + " agencies from " + from + " (" + generatedAt + ")");
    }

    private List<Agency> parseAgencies(JSONObject root) {
        List<Agency> list = new ArrayList<>();
        JSONArray arr = root.optJSONArray("agencies");
        if (arr == null)
            return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null)
                continue;
            Agency a = Agency.fromJson(o);
            if (a != null)
                list.add(a);
        }
        return list;
    }

    /**
     * Agencies worth offering for a map position, nearest first.
     *
     * A bbox hit is exact. Where the catalog gave us no bbox we fall back to the
     * metro center, which is why the registry ships metro centers at all: roughly
     * a third of realtime rows in the MobilityData catalog have no static sibling
     * to borrow bounds from.
     */
    List<Agency> near(final double lat, final double lon, double radiusKm) {
        List<Agency> hits = new ArrayList<>();
        for (Agency a : agencies) {
            if (a.contains(lat, lon)) {
                hits.add(a);
                continue;
            }
            double[] c = a.center();
            if (c == null)
                c = metroCenters.get(a.metro);
            if (c == null)
                continue;
            if (haversineKm(lat, lon, c[1], c[0]) <= radiusKm)
                hits.add(a);
        }
        Collections.sort(hits, new Comparator<Agency>() {
            @Override
            public int compare(Agency x, Agency y) {
                return Double.compare(distKm(x, lat, lon), distKm(y, lat, lon));
            }
        });
        return hits;
    }

    double distKm(Agency a, double lat, double lon) {
        double[] c = a.center();
        if (c == null)
            c = metroCenters.get(a.metro);
        if (c == null)
            return Double.MAX_VALUE;
        return haversineKm(lat, lon, c[1], c[0]);
    }

    static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0088;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.min(1d, Math.sqrt(a)));
    }

    static void quietClose(java.io.Closeable c) {
        if (c == null)
            return;
        try {
            c.close();
        } catch (Exception ignored) {
        }
    }

    static byte[] toBytes(ByteArrayOutputStream bos) {
        return bos.toByteArray();
    }
}
