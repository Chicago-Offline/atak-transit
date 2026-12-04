package com.atakmap.android.transit.plugin;

import android.content.Context;

import com.atakmap.android.maps.MapView;
import com.atakmap.coremap.log.Log;
import com.atakmap.coremap.maps.coords.GeoBounds;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/**
 * The poll loop: for every enabled agency, fetch vehicle positions, decode,
 * filter to what is worth drawing, and hand the result to the map layer.
 */
public final class TransitController {

    private static final String TAG = "TransitController";
    /** How far from the map centre we consider an agency "nearby" in the pane. */
    static final double NEARBY_KM = 120d;

    public interface StatusListener {
        void onStatus(String summary);
    }

    /** Per-agency outcome of the most recent poll, for the pane. */
    public static final class AgencyStatus {
        public String agencyId;
        public String text = "idle";
        public int vehicles;
        public long lastPollMs;
        public boolean error;
    }

    private final MapView mapView;
    private final Context pluginContext;
    private final TransitPrefs prefs;
    private final Registry registry;
    private final RouteTable routes;
    private final TransitLayer layer;
    /** Route geometry: fetched per agency from the repo, cached on disk. */
    private final ShapeStore shapes;
    private final ShapeLayer shapeLayer;

    private final Map<String, AgencyStatus> statuses = new HashMap<>();
    private final List<StatusListener> listeners = new ArrayList<>();

    private ScheduledExecutorService pool;
    private ScheduledFuture<?> job;
    private volatile boolean running;

    public TransitController(MapView mapView, Context pluginContext) {
        this.mapView = mapView;
        this.pluginContext = pluginContext;
        this.prefs = new TransitPrefs(mapView.getContext());
        File cacheDir = cacheDir(pluginContext, mapView);
        this.registry = new Registry(pluginContext, cacheDir);
        this.routes = new RouteTable(pluginContext);
        this.layer = new TransitLayer(mapView, routes);
        this.shapes = new ShapeStore(cacheDir);
        this.shapeLayer = new ShapeLayer(mapView, routes);
    }

    /**
     * A cache directory that can actually be written to.
     *
     * An ATAK plugin runs inside the host process but keeps its own package
     * identity, and nothing ever launches that package as a process of its
     * own, so /data/user/0/&lt;plugin package&gt; is never created and the host
     * UID is not allowed to create it. getCacheDir() still cheerfully returns
     * that path instead of null, so a null check does not catch it -- the
     * failure surfaces only as ENOENT at the first write, which is how the
     * registry cache spent its whole life quietly never being written.
     *
     * So probe it instead of trusting it, and fall back to a subdirectory of
     * the host's cache, which always exists.
     */
    private static File cacheDir(Context pluginContext, MapView mapView) {
        File c = pluginContext == null ? null : pluginContext.getCacheDir();
        if (c != null && (c.isDirectory() || c.mkdirs())) {
            return c;
        }
        File host = mapView.getContext().getCacheDir();
        File mine = new File(host, "transit");
        if (mine.isDirectory() || mine.mkdirs()) {
            Log.d(TAG, "plugin cache dir unavailable, using " + mine);
            return mine;
        }
        Log.w(TAG, "no writable cache dir; downloads will not be cached");
        return host;
    }

    public ShapeLayer shapeLayer() {
        return shapeLayer;
    }

    /**
     * Applies the route-lines preference. Switching it on re-draws on the next
     * poll from cache, which is why this only has to handle the off case.
     */
    public void setRouteLines(boolean on) {
        prefs.setRouteLines(on);
        if (!on) {
            shapeLayer.clear();
        } else {
            pollNow();
        }
    }

    /**
     * Asks for an agency's route geometry and draws it when it lands.
     *
     * Deliberately not gated on the agency's API key. The geometry comes from
     * the repo, not the agency, so a user who has enabled CTA but not yet
     * pasted a Train Tracker key still gets to see where the 'L' runs --
     * which is also the most useful possible prompt that the key is missing.
     */
    private void ensureRouteLines(final Agency agency) {
        if (!prefs.routeLines()) {
            return;
        }
        List<ShapeStore.Line> have = shapes.peek(agency.id);
        if (have != null) {
            if (!shapeLayer.hasAgency(agency.id)) {
                shapeLayer.show(agency, have);
            }
            return;
        }
        shapes.request(agency.id, new Runnable() {
            @Override
            public void run() {
                List<ShapeStore.Line> lines = shapes.peek(agency.id);
                if (lines != null) {
                    shapeLayer.show(agency, lines);
                }
            }
        });
    }

    public RouteTable routes() {
        return routes;
    }

    public Registry registry() {
        return registry;
    }

    public TransitPrefs prefs() {
        return prefs;
    }

    public TransitLayer layer() {
        return layer;
    }

    public void addStatusListener(StatusListener l) {
        synchronized (listeners) {
            if (!listeners.contains(l))
                listeners.add(l);
        }
    }

    public void removeStatusListener(StatusListener l) {
        synchronized (listeners) {
            listeners.remove(l);
        }
    }

    public AgencyStatus statusFor(String agencyId) {
        synchronized (statuses) {
            return statuses.get(agencyId);
        }
    }

    public synchronized void start() {
        if (running)
            return;
        running = true;
        pool = Executors.newScheduledThreadPool(2, new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "transit-poll");
                t.setDaemon(true);
                // Network and protobuf walking must never compete with the renderer.
                t.setPriority(Thread.MIN_PRIORITY);
                return t;
            }
        });
        pool.execute(new Runnable() {
            @Override
            public void run() {
                registry.load();
                String url = prefs.registryUrl();
                if (url.length() > 0)
                    registry.refreshRemote(url);
                notifyStatus();
            }
        });
        reschedule();
        Log.d(TAG, "controller started");
    }

    public synchronized void stop() {
        running = false;
        if (job != null) {
            job.cancel(false);
            job = null;
        }
        if (pool != null) {
            pool.shutdownNow();
            pool = null;
        }
        layer.clear();
        Log.d(TAG, "controller stopped");
    }

    /** Applies the current refresh interval, cancelling any in-flight schedule. */
    public synchronized void reschedule() {
        if (!running || pool == null)
            return;
        if (job != null)
            job.cancel(false);
        int period = prefs.refreshSeconds();
        job = pool.scheduleWithFixedDelay(new Runnable() {
            @Override
            public void run() {
                try {
                    pollOnce();
                } catch (Throwable t) {
                    // A thrown task silently kills a scheduled executor forever.
                    Log.e(TAG, "poll cycle failed", t);
                }
            }
        }, 1, period, TimeUnit.SECONDS);
        Log.d(TAG, "polling every " + period + "s");
    }

    /** Fires one immediate cycle outside the schedule. */
    public void pollNow() {
        ScheduledExecutorService p = pool;
        if (p == null)
            return;
        p.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    pollOnce();
                } catch (Throwable t) {
                    Log.e(TAG, "manual poll failed", t);
                }
            }
        });
    }

    private void pollOnce() {
        if (!running)
            return;
        java.util.Set<String> enabled = prefs.enabledAgencies();
        if (enabled.isEmpty()) {
            layer.expire(prefs.staleSeconds());
            notifyStatus();
            return;
        }
        GeoBounds view = mapView.getBounds();
        boolean viewportOnly = prefs.viewportOnly();
        int max = prefs.maxVehiclesPerAgency();

        for (String id : enabled) {
            if (!running)
                return;
            Agency a = registry.byId(id);
            if (a == null) {
                record(id, "not in registry", 0, true);
                continue;
            }
            ensureRouteLines(a);
            if (!a.supported) {
                record(id, a.protocol + " adapter not implemented", 0, true);
                continue;
            }
            String key = prefs.apiKey(id);
            if (a.needsKey() && key.length() == 0 && a.testKey != null)
                key = a.testKey;
            if (a.needsKey() && key.length() == 0) {
                record(id, "API key required", 0, true);
                continue;
            }
            FeedClient.Response resp = FeedClient.fetchAgency(a, key);
            if (!resp.ok()) {
                String why = resp.error != null ? resp.error
                        : resp.code == 0 ? "no response"
                                : resp.code >= 400 ? ("HTTP " + resp.code)
                                        : "empty body";
                record(id, why, 0, true);
                continue;
            }
            GtfsRt.Result parsed;
            if (TtPositions.PROTOCOL.equals(a.protocol))
                parsed = TtPositions.parse(resp.body, id);
            else if (Amtraker.PROTOCOL.equals(a.protocol))
                parsed = Amtraker.parse(resp.body, id);
            else
                parsed = GtfsRt.parse(resp.body, id);
            List<Vehicle> keep = filter(a, parsed.vehicles, view, viewportOnly, max);
            layer.apply(a, keep);
            String note = keep.size() + " shown";
            if (keep.size() != parsed.vehicles.size())
                note += " / " + parsed.vehicles.size() + " in feed";
            if (parsed.droppedNoFix > 0)
                note += ", " + parsed.droppedNoFix + " no fix";
            record(id, note, keep.size(), false);
        }
        layer.expire(prefs.staleSeconds());
        notifyStatus();
    }

    /**
     * Viewport clip plus a hard per-agency ceiling.
     *
     * Toronto's TTC alone publishes roughly 1,300 vehicles. Drawing every one of
     * them at continental zoom is a pile of overlapping chips and a frame-rate
     * problem, so when we have to truncate we keep the ones nearest the map
     * centre rather than whichever happened to be first in the feed.
     */
    private List<Vehicle> filter(Agency agency, List<Vehicle> in, GeoBounds view, boolean viewportOnly, int max) {
        // Mode filter runs first so a muted mode never eats into the cap:
        // Boston is ~500 buses on top of ~100 trains, and a user who muted
        // buses wants 600 slots of trains, not the nearest 600 of everything.
        java.util.Set<String> modesOff = prefs.disabledModes(agency.id);
        List<Vehicle> out = new ArrayList<>(in.size());
        for (Vehicle v : in) {
            if (!modesOff.isEmpty()) {
                RouteTable.Route r = routes.lookup(agency.id, v.routeId);
                // No table or unknown route id: keep the vehicle. The filter
                // only mutes what the static GTFS positively identifies.
                if (r != null && modesOff.contains(r.mode))
                    continue;
            }
            if (viewportOnly && view != null
                    && !view.contains(new com.atakmap.coremap.maps.coords.GeoPoint(v.lat, v.lon)))
                continue;
            out.add(v);
        }
        if (out.size() <= max)
            return out;
        final double clat = mapView.getCenterPoint().get().getLatitude();
        final double clon = mapView.getCenterPoint().get().getLongitude();
        Collections.sort(out, new Comparator<Vehicle>() {
            @Override
            public int compare(Vehicle x, Vehicle y) {
                return Double.compare(
                        Registry.haversineKm(clat, clon, x.lat, x.lon),
                        Registry.haversineKm(clat, clon, y.lat, y.lon));
            }
        });
        return new ArrayList<>(out.subList(0, max));
    }

    /** Agencies worth offering for where the map is looking right now. */
    public List<Agency> nearby() {
        double lat = mapView.getCenterPoint().get().getLatitude();
        double lon = mapView.getCenterPoint().get().getLongitude();
        return registry.near(lat, lon, NEARBY_KM);
    }

    public void onAgencyToggled(String agencyId, boolean on) {
        prefs.setEnabled(agencyId, on);
        if (!on) {
            layer.removeAgency(agencyId);
            shapeLayer.removeAgency(agencyId);
            synchronized (statuses) {
                statuses.remove(agencyId);
            }
            notifyStatus();
        } else {
            pollNow();
        }
    }

    private void record(String agencyId, String text, int count, boolean error) {
        synchronized (statuses) {
            AgencyStatus s = statuses.get(agencyId);
            if (s == null) {
                s = new AgencyStatus();
                s.agencyId = agencyId;
                statuses.put(agencyId, s);
            }
            s.text = text;
            s.vehicles = count;
            s.error = error;
            s.lastPollMs = System.currentTimeMillis();
        }
        if (error)
            Log.w(TAG, agencyId + ": " + text);
    }

    private void notifyStatus() {
        mapView.post(new Runnable() {
            @Override
            public void run() {
                // summary() reads layer.count(), and TransitLayer inserts its
                // markers through mapView.post() too. Computing the summary out
                // here on the poll thread read the marker map before those posts
                // had run, which is why the header count trailed the per-agency
                // row by a full cycle. Same handler, queued after them, correct.
                final String summary = summary();
                List<StatusListener> copy;
                synchronized (listeners) {
                    copy = new ArrayList<>(listeners);
                }
                for (StatusListener l : copy) {
                    try {
                        l.onStatus(summary);
                    } catch (Exception e) {
                        Log.w(TAG, "status listener threw", e);
                    }
                }
            }
        });
    }

    public String summary() {
        int agencies = prefs.enabledAgencies().size();
        return registry.all().size() + " agencies in registry (" + registry.origin() + ")"
                + " | " + agencies + " on | " + layer.count() + " vehicles";
    }
}
