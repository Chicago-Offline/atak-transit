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
    /**
     * uid -> the fix we last computed a course from, as {lat, lon}.
     *
     * Deliberately not "the previous fix". It is only replaced once the vehicle
     * has actually moved MIN_COURSE_MOVE_M, so a bus sitting at a layover does
     * not spin its pointer on GPS jitter: the old anchor is kept until there is
     * a real displacement to measure against.
     */
    private final Map<String, double[]> courseAnchor = new HashMap<>();
    /** uid -> last course we were confident about, so a stopped vehicle keeps its pointer. */
    private final Map<String, Float> lastCourse = new HashMap<>();

    /**
     * Minimum displacement before a derived course is believed.
     *
     * Consumer GPS on a stationary vehicle wanders a few metres, and a bearing
     * taken across that noise is uniformly random. 25 m is comfortably past the
     * jitter while still turning over inside one 30 s poll at any road speed.
     */
    private static final double MIN_COURSE_MOVE_M = 25d;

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
        java.util.Set<String> fresh = new java.util.HashSet<>();
        for (Vehicle v : vehicles)
            fresh.add(v.uid());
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
            float course = courseFor(uid, v);
            if (!Float.isNaN(course))
                m.setTrack(course, Double.isNaN(v.speedMps) ? 0d : v.speedMps);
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
            // Course is part of the key too, quantised to a compass point. Leave it
            // out and the pointer freezes at whatever angle the chip was first
            // drawn with, because nothing else about a turning vehicle changes.
            int courseBucket = IconFactory.bucket(course);
            String iconKey = label + "|" + mode + "|" + color + "|" + stale
                    + "|" + courseBucket;
            if (!iconKey.equals(m.getMetaString("transit_icon_key", null))) {
                IconFactory.apply(m, label, mode, color, stale, courseBucket);
                m.setMetaString("transit_icon_key", iconKey);
            }
            lastSeen.put(uid, now);
        }
        // Prune, don't wait: a vehicle this poll no longer delivers (mode just
        // muted, cap re-ranked it out, or it left the viewport clip) must leave
        // the map now, not linger until the stale timer catches it. Without
        // this, unchecking Bus on MBTA leaves ~500 dead bus markers up for
        // three minutes - which reads as "the filter does nothing".
        List<String> gone = new ArrayList<>();
        for (Map.Entry<String, Marker> e : markers.entrySet()) {
            if (agency.id.equals(e.getValue().getMetaString("transit_agency", null))
                    && !fresh.contains(e.getKey()))
                gone.add(e.getKey());
        }
        for (String uid : gone)
            removeOnUi(uid);
        if (!gone.isEmpty())
            Log.d(TAG, "pruned " + gone.size() + " vehicles no longer delivered by "
                    + agency.id);
    }

    /**
     * The heading to draw for one vehicle.
     *
     * Three sources, in descending order of trust. The feed's own bearing is
     * best, but a survey of 24 live feeds found it populated for only 72% of
     * vehicles and entirely absent from several large agencies (NYC MTA,
     * Broward, Staten Island Railway publish none at all). direction_id is no
     * better placed to fill the gap: only 9 of those 24 feeds carry it. So the
     * fallback is measured here, from where the vehicle actually went between
     * polls, which needs no cooperation from the publisher and works for every
     * feed. Costs one poll cycle before the first pointer appears.
     */
    private float courseFor(String uid, Vehicle v) {
        if (!Float.isNaN(v.bearing)) {
            lastCourse.put(uid, v.bearing);
            courseAnchor.put(uid, new double[] {
                    v.lat, v.lon
            });
            return v.bearing;
        }
        double[] from = courseAnchor.get(uid);
        if (from == null) {
            courseAnchor.put(uid, new double[] {
                    v.lat, v.lon
            });
            return lastKnownCourse(uid);
        }
        if (metres(from[0], from[1], v.lat, v.lon) < MIN_COURSE_MOVE_M)
            return lastKnownCourse(uid);
        float course = bearing(from[0], from[1], v.lat, v.lon);
        lastCourse.put(uid, course);
        courseAnchor.put(uid, new double[] {
                v.lat, v.lon
        });
        return course;
    }

    private float lastKnownCourse(String uid) {
        Float f = lastCourse.get(uid);
        return f == null ? Float.NaN : f;
    }

    /** Equirectangular approximation; over a 30 s hop the error is irrelevant. */
    private static double metres(double lat1, double lon1, double lat2, double lon2) {
        double mLat = Math.toRadians(lat2 - lat1) * 6371000d;
        double mLon = Math.toRadians(lon2 - lon1) * 6371000d
                * Math.cos(Math.toRadians((lat1 + lat2) / 2d));
        return Math.sqrt(mLat * mLat + mLon * mLon);
    }

    /** Initial great-circle bearing, degrees clockwise from true north. */
    private static float bearing(double lat1, double lon1, double lat2, double lon2) {
        double p1 = Math.toRadians(lat1);
        double p2 = Math.toRadians(lat2);
        double dl = Math.toRadians(lon2 - lon1);
        double y = Math.sin(dl) * Math.cos(p2);
        double x = Math.cos(p1) * Math.sin(p2) - Math.sin(p1) * Math.cos(p2) * Math.cos(dl);
        double deg = Math.toDegrees(Math.atan2(y, x));
        return (float) ((deg + 360d) % 360d);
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
