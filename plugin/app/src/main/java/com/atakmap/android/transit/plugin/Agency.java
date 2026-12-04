package com.atakmap.android.transit.plugin;

import org.json.JSONArray;
import org.json.JSONObject;

/** One row of the remote registry. A city is data, not code. */
public final class Agency {

    public static final String AUTH_NONE = "none";
    public static final String AUTH_HEADER = "header_key";
    public static final String AUTH_QUERY = "query_key";
    /**
     * RFC 6750 bearer token. Distinct from AUTH_HEADER, which sends the key
     * verbatim: a bearer endpoint needs the "Bearer " prefix, and sending the
     * bare key to one is indistinguishable from sending no key at all.
     */
    public static final String AUTH_BEARER = "bearer";

    public String id;
    public String metro;
    public String city;
    public String name;
    public String region;
    public String protocol;
    public boolean supported;
    public String vehiclePositionsUrl;
    public String auth = AUTH_NONE;
    public String authParam;
    public String signupUrl;
    public String testKey;
    /** [west, south, east, north] or null when the catalog had no static sibling. */
    public double[] bbox;
    /** Last desktop probe verdict: open, needs_key, empty, unreachable. */
    public String status;

    static Agency fromJson(JSONObject o) {
        Agency a = new Agency();
        a.id = o.optString("id", null);
        a.metro = o.optString("metro", null);
        a.city = o.optString("city", null);
        a.name = o.optString("name", a.id);
        a.region = o.optString("region", null);
        a.protocol = o.optString("protocol", "gtfs-rt");
        a.supported = o.optBoolean("supported", "gtfs-rt".equals(a.protocol));
        a.vehiclePositionsUrl = o.optString("vp", null);
        a.auth = o.optString("auth", AUTH_NONE);
        a.authParam = o.has("param") ? o.optString("param", null) : null;
        a.signupUrl = o.has("signup") ? o.optString("signup", null) : null;
        a.testKey = o.has("test_key") ? o.optString("test_key", null) : null;
        a.status = o.optString("status", "unknown");
        JSONArray bb = o.optJSONArray("bbox");
        if (bb != null && bb.length() == 4) {
            a.bbox = new double[4];
            for (int i = 0; i < 4; i++)
                a.bbox[i] = bb.optDouble(i, Double.NaN);
            for (int i = 0; i < 4; i++) {
                if (Double.isNaN(a.bbox[i])) {
                    a.bbox = null;
                    break;
                }
            }
        }
        if (a.id == null || a.vehiclePositionsUrl == null)
            return null;
        return a;
    }

    public boolean needsKey() {
        return AUTH_HEADER.equals(auth) || AUTH_QUERY.equals(auth)
                || AUTH_BEARER.equals(auth);
    }

    /** Short tag for marker callsigns: "CTA", "TTC", else the first word of the name. */
    String shortName() {
        if (name == null)
            return null;
        int open = name.indexOf('(');
        int close = name.indexOf(')');
        if (open >= 0 && close > open + 1 && close - open <= 8)
            return name.substring(open + 1, close);
        String[] parts = name.split("\\s+");
        if (parts.length > 0 && parts[0].length() <= 6)
            return parts[0];
        return null;
    }

    boolean contains(double lat, double lon) {
        if (bbox == null)
            return false;
        return lon >= bbox[0] && lon <= bbox[2] && lat >= bbox[1] && lat <= bbox[3];
    }

    boolean intersects(double west, double south, double east, double north) {
        if (bbox == null)
            return false;
        return bbox[0] <= east && bbox[2] >= west && bbox[1] <= north && bbox[3] >= south;
    }

    double[] center() {
        if (bbox == null)
            return null;
        return new double[] {
                (bbox[0] + bbox[2]) / 2d, (bbox[1] + bbox[3]) / 2d
        };
    }

    @Override
    public String toString() {
        return name == null ? id : name;
    }
}
