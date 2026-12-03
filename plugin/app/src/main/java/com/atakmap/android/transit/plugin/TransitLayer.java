package com.atakmap.android.transit.plugin;

import com.atakmap.android.maps.MapGroup;
import com.atakmap.android.maps.MapItem;
import com.atakmap.android.maps.MapView;
import com.atakmap.android.maps.Marker;
import com.atakmap.coremap.log.Log;
import com.atakmap.coremap.maps.coords.GeoPoint;
import com.atakmap.coremap.maps.coords.GeoPointMetaData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Owns every marker this plugin draws.
 *
 * Hard rule: transit vehicles are local map furniture, never network traffic.
 * A 1,300-vehicle TTC feed polled every 30 seconds would be roughly 2,600 CoT
 * events a minute onto a TAK server, which is how you get removed from someone's
 * network. Every marker is created with "nevercot" so ATAK will not emit it, and
 * it is kept out of the overlay object list so it cannot be bulk-exported or
 * swept into Data Sync by accident.
 */
final class TransitLayer {

    private static final String TAG = "TransitLayer";
    static final String GROUP_NAME = "Transit";
    static final String COT_TYPE = "a-n-G-E-V-C";
    /** Feed-position age at which a chip is drawn dimmed rather than removed. */
    private static final long ICON_STALE_SECONDS = 120L;

    private final MapView mapView;
    /** route_id -> short name / mode / colour, baked from every agency's routes.txt. */
    private final RouteTable routes;
    private MapGroup group;

    /** uid -> marker, so a repeated poll updates in place. */
    private final Map<String, Marker> markers = new HashMap<>();
    /** uid -> last time we saw the vehicle in a feed, device clock millis. */
    private final Map<String, Long> lastSeen = new HashMap<>();

    TransitLayer(MapView mapView, RouteTable routes) {
        this.mapView = mapView;
        this.routes = routes;
    }

    private synchronized MapGroup group() {
        if (group == null || !group.getVisible()) {
            MapGroup existing = mapView.getRootGroup().findMapGroup(GROUP_NAME);
            group = existing != null ? existing : mapView.getRootGroup().addGroup(GROUP_NAME);
            group.setMetaBoolean("addToObjList", false);
            group.setMetaBoolean("permaGroup", false);
        }
        return group;
    }

    /**
     * Applies one agency's poll result on the UI thread.
     *
     * @param agency   the source agency, for colour and callsign
     * @param vehicles decoded positions, already viewport/limit filtered
     */
    void apply(final Agency agency, final List<Vehicle> vehicles) {
        if (vehicles == null)
            return;
        mapView.post(new Runnable() {
            @Override
            public void run() {
                applyOnUi(agency, vehicles);
            }
        });
    }

    private void applyOnUi(Agency agency, List<Vehicle> vehicles) {
        // Only the fallback. A real route_color beats it whenever routes.txt has one.
        int agencyColor = IconFactory.colorFor(agency.id);
        long now = System.currentTimeMillis();
        MapGroup g = group();
        for (Vehicle v : vehicles) {
            RouteTable.Route route = routes == null
                    ? null
                    : routes.lookup(agency.id, v.routeId);
            String label = v.shortLabel(route);
            String mode = route == null ? "bus" : route.mode;
            int color = route != null && route.color != 0 ? route.color : agencyColor;
            String uid = v.uid();
            Marker m = markers.get(uid);
            GeoPoint gp = new GeoPoint(v.lat, v.lon);
            if (m == null) {
                m = new Marker(gp, uid);
                m.setType(COT_TYPE);
                m.setMetaString("how", "m-g");
                m.setMetaString("entry", "user");
                // Local-only, and invisible to export/dissemination paths.
                m.setMetaBoolean("nevercot", true);
                m.setMetaBoolean("addToObjList", false);
                m.setMetaBoolean("editable", false);
                m.setMetaBoolean("movable", false);
                m.setMovable(false);
                m.setMetaString("transit_agency", agency.id);
                m.setMetaString("menu", "");
                IconFactory.style(m, color);
                g.addItem(m);
                markers.put(uid, m);
            } else {
                m.setPoint(GeoPointMetaData.wrap(gp));
            }
            String callsign = v.callsign(agency, route);
            m.setTitle(callsign);
            m.setMetaString("callsign", callsign);
            if (!Float.isNaN(v.bearing))
                m.setTrack(v.bearing, Double.isNaN(v.speedMps) ? 0d : v.speedMps);
            m.setMetaString("transit_route", v.routeId == null ? "" : v.routeId);
            m.setMetaString("transit_trip", v.tripId == null ? "" : v.tripId);
            m.setMetaString("transit_mode", mode);
            m.setMetaString("remarks", remarks(agency, v, route));

            // The icon is applied AFTER g.addItem(), never before it. ATAK's icon
            // mapper re-resolves a marker's icon from its CoT type on item-add, and
            // a-n-G-E-V-C resolves to the stock neutral civilian-vehicle symbol —
            // the green "civ" rectangle that was replacing every route chip.
            // Re-applied on each poll so the chip follows route changes and goes
            // dim when the feed position ages out.
            boolean stale = v.timestamp > 0
                    && (now / 1000L) - v.timestamp > ICON_STALE_SECONDS;
            // Mode and colour are part of the cache key: a route whose table entry
            // resolves on a later poll must not keep the chip it was drawn with
            // before the lookup landed.
            String iconKey = label + "|" + mode + "|" + color + "|" + stale;
            if (!iconKey.equals(m.getMetaString("transit_icon_key", null))) {
                IconFactory.apply(m, label, mode, color, stale);
                m.setMetaString("transit_icon_key", iconKey);
            }
            lastSeen.put(uid, now);
        }
    }

    /** Removes anything we have not seen in a feed for staleSeconds. */
    void expire(final int staleSeconds) {
        mapView.post(new Runnable() {
            @Override
            public void run() {
                long cutoff = System.currentTimeMillis() - (staleSeconds * 1000L);
                List<String> gone = new ArrayList<>();
                for (Map.Entry<String, Long> e : lastSeen.entrySet()) {
                    if (e.getValue() < cutoff)
                        gone.add(e.getKey());
                }
                for (String uid : gone)
                    removeOnUi(uid);
                if (!gone.isEmpty())
                    Log.d(TAG, "expired " + gone.size() + " stale vehicles");
            }
        });
    }

    /** Drops every marker belonging to one agency, e.g. when it is switched off. */
    void removeAgency(final String agencyId) {
        mapView.post(new Runnable() {
            @Override
            public void run() {
                List<String> gone = new ArrayList<>();
                for (Map.Entry<String, Marker> e : markers.entrySet()) {
                    if (agencyId.equals(e.getValue().getMetaString("transit_agency", null)))
                        gone.add(e.getKey());
                }
                for (String uid : gone)
                    removeOnUi(uid);
            }
        });
    }

    void clear() {
        mapView.post(new Runnable() {
            @Override
            public void run() {
                for (String uid : new ArrayList<>(markers.keySet()))
                    removeOnUi(uid);
                MapGroup g = mapView.getRootGroup().findMapGroup(GROUP_NAME);
                if (g != null)
                    mapView.getRootGroup().removeGroup(g);
                group = null;
            }
        });
    }

    private void removeOnUi(String uid) {
        Marker m = markers.remove(uid);
        lastSeen.remove(uid);
        if (m == null)
            return;
        MapGroup g = m.getGroup();
        if (g != null)
            g.removeItem(m);
        else
            mapView.getRootGroup().removeItem((MapItem) m);
    }

    int count() {
        return markers.size();
    }

    private String remarks(Agency agency, Vehicle v, RouteTable.Route route) {
        StringBuilder sb = new StringBuilder();
        sb.append(agency.name);
        if (route != null && route.shortName != null) {
            sb.append("\nRoute: ").append(route.shortName);
            // Keep the raw id visible: it is what the feed said, and it is the
            // only thing to go on when a lookup turns out to be wrong.
            if (!route.shortName.equals(v.routeId))
                sb.append(" (id ").append(v.routeId).append(')');
            sb.append("\nMode: ").append(route.mode);
        } else if (v.routeId != null && v.routeId.length() > 0) {
            sb.append("\nRoute: ").append(v.routeId);
        }
        if (v.tripId != null && v.tripId.length() > 0)
            sb.append("\nTrip: ").append(v.tripId);
        if (v.vehicleId != null && v.vehicleId.length() > 0)
            sb.append("\nVehicle: ").append(v.vehicleId);
        if (!Float.isNaN(v.speedMps))
            sb.append("\nSpeed: ").append(Math.round(v.speedMps * 2.23694f)).append(" mph");
        if (v.occupancy >= 0)
            sb.append("\nOccupancy code: ").append(v.occupancy);
        if (v.timestamp > 0)
            sb.append("\nFeed time: ").append(new java.util.Date(v.timestamp * 1000L));
        return sb.toString();
    }
}
