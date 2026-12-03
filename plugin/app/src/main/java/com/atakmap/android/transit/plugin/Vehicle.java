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

    /** What gets drawn inside the marker chip. */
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
        StringBuilder sb = new StringBuilder();
        if (routeId != null && routeId.length() > 0)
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
