package com.atakmap.android.transit.plugin;

import android.util.Log;

import com.atakmap.android.maps.MapGroup;
import com.atakmap.android.maps.MapItem;
import com.atakmap.android.maps.MapView;
import com.atakmap.android.maps.Polyline;
import com.atakmap.coremap.maps.coords.GeoPoint;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Draws route geometry under the vehicle chips.
 *
 * A chip tells you where a bus is. It does not tell you where the bus is
 * going, and at city zoom a scatter of chips over a road network is close to
 * unreadable -- you cannot tell that six of them are the same line without
 * tapping each one. The line underneath is what makes the picture legible.
 *
 * Kept separate from TransitLayer because the two have different lifetimes.
 * Chips churn every refresh and expire on staleness; a route line is drawn
 * once when an agency is switched on and then left alone until it is switched
 * off. Folding them together would mean re-examining a few hundred polylines
 * on every poll to discover nothing had changed.
 */
final class ShapeLayer {

    private static final String TAG = "TransitShapes";

    /** Nested under TransitLayer's group so one overlay owns the whole plugin. */
    static final String GROUP_NAME = "Routes";

    /** Thin enough to read as background, thick enough to follow at city zoom. */
    private static final double STROKE = 3.0d;

    /**
     * Route lines are context, not targets. Drawn fully opaque they fight the
     * chips they exist to explain, so they go on at roughly 45% and let the
     * markers win.
     */
    private static final int ALPHA = 0x73000000;

    /** Last resort when an agency ships no route_color at all. */
    private static final int FALLBACK = 0xFF9E9E9E;

    private final MapView mapView;
    private final RouteTable routes;
    private MapGroup group;

    /** uid -> polyline, so re-showing an agency updates instead of duplicating. */
    private final Map<String, Polyline> drawn = new HashMap<>();

    ShapeLayer(MapView mapView, RouteTable routes) {
        this.mapView = mapView;
        this.routes = routes;
    }

    private synchronized MapGroup group() {
        if (group == null || !group.getVisible()) {
            MapGroup parent = mapView.getRootGroup().findMapGroup(TransitLayer.GROUP_NAME);
            if (parent == null) {
                parent = mapView.getRootGroup().addGroup(TransitLayer.GROUP_NAME);
                parent.setMetaBoolean("addToObjList", false);
                parent.setMetaBoolean("permaGroup", false);
            }
            MapGroup existing = parent.findMapGroup(GROUP_NAME);
            group = existing != null ? existing : parent.addGroup(GROUP_NAME);
            group.setMetaBoolean("addToObjList", false);
            group.setMetaBoolean("permaGroup", false);
        }
        return group;
    }

    /** Draws one agency's geometry. Safe to call repeatedly; it is idempotent. */
    void show(final Agency agency, final List<ShapeStore.Line> lines) {
        if (agency == null || lines == null || lines.isEmpty()) {
            return;
        }
        mapView.post(new Runnable() {
            @Override
            public void run() {
                try {
                    showOnUi(agency, lines);
                } catch (Throwable t) {
                    Log.w(TAG, "could not draw routes for " + agency.id, t);
                }
            }
        });
    }

    private void showOnUi(Agency agency, List<ShapeStore.Line> lines) {
        MapGroup g = group();
        int added = 0;
        for (ShapeStore.Line ln : lines) {
            String uid = uid(agency.id, ln);
            if (drawn.containsKey(uid)) {
                continue;
            }
            GeoPoint[] pts = geo(ln.pts);
            if (pts.length < 2) {
                continue;
            }
            Polyline p = new Polyline(uid);
            p.setPoints(pts);
            p.setStrokeColor(colorFor(agency, ln));
            p.setStrokeWeight(STROKE);
            p.setBasicLineStyle(Polyline.BASIC_LINE_STYLE_SOLID);
            p.setTitle(title(agency, ln));
            // Route lines are scenery. Keeping them out of the overview list
            // and out of CoT stops a few hundred of them from burying the
            // user's own markers, and stops them being transmitted to a team.
            p.setMetaBoolean("addToObjList", false);
            p.setMetaBoolean("nevercot", true);
            p.setMetaBoolean("removable", false);
            p.setClickable(false);
            p.setZOrder(2000d);
            g.addItem(p);
            drawn.put(uid, p);
            added++;
        }
        if (added > 0) {
            Log.d(TAG, "drew " + added + " route lines for " + agency.id);
        }
    }

    /**
     * Colour precedence: whatever the chip uses, then the shape file, then
     * grey. The line and the chip for one route disagreeing on colour would
     * be worse than either being wrong on its own.
     */
    private int colorFor(Agency agency, ShapeStore.Line ln) {
        int rgb = 0;
        RouteTable.Route r = routes == null ? null : routes.lookup(agency.id, ln.routeId);
        if (r != null && r.color != 0) {
            rgb = r.color;
        } else if (ln.color != 0) {
            rgb = ln.color;
        }
        if (rgb == 0) {
            rgb = FALLBACK;
        }
        return (rgb & 0x00FFFFFF) | ALPHA;
    }

    private String title(Agency agency, ShapeStore.Line ln) {
        RouteTable.Route r = routes == null ? null : routes.lookup(agency.id, ln.routeId);
        String name = r != null && r.shortName != null && r.shortName.length() > 0
                ? r.shortName : ln.routeId;
        return name + " (" + agency.shortName() + ")";
    }

    private static String uid(String agencyId, ShapeStore.Line ln) {
        return "transit.route." + agencyId + "." + ln.routeId + "." + ln.direction;
    }

    private static GeoPoint[] geo(double[] flat) {
        int n = flat.length / 2;
        GeoPoint[] out = new GeoPoint[n];
        for (int i = 0; i < n; i++) {
            out[i] = new GeoPoint(flat[i * 2], flat[i * 2 + 1]);
        }
        return out;
    }

    /** Removes one agency's lines, for when it is switched off. */
    void removeAgency(final String agencyId) {
        final String prefix = "transit.route." + agencyId + ".";
        mapView.post(new Runnable() {
            @Override
            public void run() {
                Set<String> doomed = new HashSet<>();
                for (String uid : drawn.keySet()) {
                    if (uid.startsWith(prefix)) {
                        doomed.add(uid);
                    }
                }
                for (String uid : doomed) {
                    removeOnUi(uid);
                }
                if (!doomed.isEmpty()) {
                    Log.d(TAG, "removed " + doomed.size() + " route lines for " + agencyId);
                }
            }
        });
    }

    /** Drops every line, for the preference being switched off or plugin teardown. */
    void clear() {
        mapView.post(new Runnable() {
            @Override
            public void run() {
                for (String uid : new ArrayList<>(drawn.keySet())) {
                    removeOnUi(uid);
                }
                drawn.clear();
                MapGroup parent = mapView.getRootGroup().findMapGroup(TransitLayer.GROUP_NAME);
                MapGroup g = parent == null ? null : parent.findMapGroup(GROUP_NAME);
                if (g != null) {
                    g.clearItems();
                }
                synchronized (ShapeLayer.this) {
                    group = null;
                }
            }
        });
    }

    private void removeOnUi(String uid) {
        Polyline p = drawn.remove(uid);
        if (p == null) {
            return;
        }
        MapGroup g = p.getGroup();
        if (g != null) {
            g.removeItem(p);
        }
    }

    /** True once at least one line is on the map, used to skip redundant work. */
    synchronized boolean hasAgency(String agencyId) {
        String prefix = "transit.route." + agencyId + ".";
        for (String uid : drawn.keySet()) {
            if (uid.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
