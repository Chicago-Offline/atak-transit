package com.atakmap.android.transit.plugin;

/** One decoded GTFS-Realtime VehiclePosition, flattened to what the map needs. */
public final class Vehicle {

    public String agencyId;
    public String vehicleId;
    public String label;
    public String routeId;
    public String tripId;
    public String stopId;
    public double lat = Double.NaN;
    public double lon = Double.NaN;
    public float bearing = Float.NaN;
    public float speedMps = Float.NaN;
    /** Feed-reported position time, epoch seconds. 0 when the feed omits it. */
    public long timestamp;
    public int occupancy = -1;

    boolean hasPosition() {
        if (Double.isNaN(lat) || Double.isNaN(lon))
            return false;
        if (lat < -90d || lat > 90d || lon < -180d || lon > 180d)
            return false;
        // Null Island. Metro Transit (MSP) publishes vehicles at exactly 0,0 when a
        // bus has no fix; those are not boats off Ghana.
        return Math.abs(lat) >= 1e-6 || Math.abs(lon) >= 1e-6;
    }

    /** Stable per-agency uid so repeated polls update one marker instead of littering. */
    String uid() {
        String id = vehicleId;
        if (id == null || id.length() == 0)
            id = label;
        if (id == null || id.length() == 0)
            id = tripId;
        if (id == null || id.length() == 0)
            id = routeId + "@" + lat + "," + lon;
        return "transit." + agencyId + "." + id;
    }

    /**
     * What gets drawn inside the marker chip, preferring the rider-facing name.
     *
     * A realtime feed names its route with an internal route_id: South Bend's
     * 4 Lincolnway-Airport reports 7900, and a chip reading "7900" is useless
     * to anyone standing at the stop. routes.txt maps that id to the short name
     * the agency prints on the bus, so use it whenever the lookup resolves.
     */
    String shortLabel(RouteTable.Route route) {
        if (route != null && route.shortName != null) {
            String s = route.shortName.trim();
            if (s.length() > 0)
                return s.length() <= 5 ? s : s.substring(0, 5);
        }
        return shortLabel();
    }

    /** Fallback chip text when no route table covers this agency. */
    String shortLabel() {
        if (routeId != null && routeId.length() > 0 && routeId.length() <= 5)
            return routeId;
        if (label != null && label.length() > 0 && label.length() <= 5)
            return label;
        if (routeId != null && routeId.length() > 0)
            return routeId.substring(0, 4);
        if (label != null && label.length() > 0)
            return label.substring(0, Math.min(4, label.length()));
        return "?";
    }

    String callsign(Agency agency) {
        return callsign(agency, null);
    }

    String callsign(Agency agency, RouteTable.Route route) {
        StringBuilder sb = new StringBuilder();
        String named = route == null ? null : route.shortName;
        if (named != null && named.length() > 0)
            sb.append(named);
        else if (routeId != null && routeId.length() > 0)
            sb.append(routeId);
        if (label != null && label.length() > 0 && !label.equals(routeId)) {
            if (sb.length() > 0)
                sb.append(' ');
            sb.append(label);
        }
        if (sb.length() == 0)
            sb.append(vehicleId == null ? "vehicle" : vehicleId);
        if (agency != null && agency.shortName() != null)
            sb.append(" (").append(agency.shortName()).append(')');
        return sb.toString();
    }
}
