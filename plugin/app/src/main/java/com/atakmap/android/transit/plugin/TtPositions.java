package com.atakmap.android.transit.plugin;

import com.atakmap.coremap.log.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.Charset;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

/**
 * CTA Train Tracker ("ttpositions") decoder.
 *
 * The 'L' predates GTFS-Realtime and CTA never retrofitted it: lapi answers a
 * ctatt document, XML by default, JSON on request, with trains nested two deep
 * under route. There is also no "give me everything" query -- omit rt= and you
 * get an error rather than the whole system -- so the route list is part of the
 * request, not a filter applied afterwards.
 *
 * Produces a GtfsRt.Result so the rest of the pipeline cannot tell the
 * difference between a protobuf agency and this one.
 */
final class TtPositions {

    static final String PROTOCOL = "ttpositions";

    private static final String TAG = "TransitTtPositions";
    private static final Charset UTF8 = Charset.forName("UTF-8");

    /**
     * The eight lines, in the lowercase spelling lapi expects on rt=.
     *
     * Hardcoded because it has to be: the API will not enumerate them, and this
     * list has been stable for as long as CTA has run colour-named lines.
     */
    private static final String ROUTES = "red,blue,brn,g,org,p,pink,y";

    /**
     * Realtime line name to static GTFS route_id.
     *
     * The two feeds disagree on case -- the API says "brn", routes.txt says
     * "Brn" -- so map explicitly rather than guess at a casing rule. Getting
     * this right is what gives each train its official line colour and the
     * "Brown Line" name out of the baked route table instead of a hash colour.
     */
    private static final Map<String, String> ROUTE_IDS = new HashMap<>();
    static {
        ROUTE_IDS.put("red", "Red");
        ROUTE_IDS.put("blue", "Blue");
        ROUTE_IDS.put("brn", "Brn");
        ROUTE_IDS.put("g", "G");
        ROUTE_IDS.put("org", "Org");
        ROUTE_IDS.put("p", "P");
        ROUTE_IDS.put("pink", "Pink");
        ROUTE_IDS.put("y", "Y");
    }

    private TtPositions() {
    }

    /** Adds the arguments lapi requires. Without rt= the call is an error, not a full dump. */
    static String decorate(String url) {
        if (url == null)
            return null;
        StringBuilder sb = new StringBuilder(url);
        if (url.indexOf("rt=") < 0)
            sb.append(url.indexOf('?') >= 0 ? '&' : '?').append("rt=").append(ROUTES);
        if (url.indexOf("outputType=") < 0)
            sb.append("&outputType=JSON");
        return sb.toString();
    }

    static GtfsRt.Result parse(byte[] body, String agencyId) {
        GtfsRt.Result out = new GtfsRt.Result();
        if (body == null || body.length == 0)
            return out;
        try {
            JSONObject ctatt = new JSONObject(new String(body, UTF8)).optJSONObject("ctatt");
            if (ctatt == null) {
                Log.w(TAG, "no ctatt envelope; feed may have fallen back to XML");
                return out;
            }
            // errCd 0 is success. Anything else is an API-level failure inside a
            // 200 response -- a bad key reports itself this way, not as HTTP 401.
            String err = ctatt.optString("errCd", "0");
            if (!"0".equals(err)) {
                Log.w(TAG, "lapi error " + err + ": " + ctatt.optString("errNm", ""));
                return out;
            }
            out.feedTimestamp = epoch(ctatt.optString("tmst", null));

            JSONArray routes = asArray(ctatt.opt("route"));
            for (int i = 0; i < routes.length(); i++) {
                JSONObject route = routes.optJSONObject(i);
                if (route == null)
                    continue;
                String rt = route.optString("@name", "");
                String routeId = ROUTE_IDS.get(rt.toLowerCase(Locale.US));
                if (routeId == null)
                    routeId = rt;
                JSONArray trains = asArray(route.opt("train"));
                for (int t = 0; t < trains.length(); t++) {
                    JSONObject train = trains.optJSONObject(t);
                    if (train == null)
                        continue;
                    Vehicle v = train(train, agencyId, routeId, out.feedTimestamp);
                    if (v.hasPosition())
                        out.vehicles.add(v);
                    else
                        out.droppedNoFix++;
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "ttpositions parse failed", e);
        }
        return out;
    }

    private static Vehicle train(JSONObject t, String agencyId, String routeId, long feedTime) {
        Vehicle v = new Vehicle();
        v.agencyId = agencyId;
        v.routeId = routeId;
        // rn is the run number: the identifier CTA itself uses for a train, and
        // the only stable per-train key the feed offers.
        v.vehicleId = nullIfEmpty(t.optString("rn", null));
        v.tripId = v.vehicleId;
        // destNm is where this train is headed, which is the one thing a rider
        // standing on a platform actually wants off a map marker.
        v.label = nullIfEmpty(t.optString("destNm", null));
        v.stopId = nullIfEmpty(t.optString("nextStaId", null));
        v.lat = dbl(t.optString("lat", null));
        v.lon = dbl(t.optString("lon", null));
        float hdg = (float) dbl(t.optString("heading", null));
        v.bearing = Float.isNaN(hdg) ? Float.NaN : hdg;
        // No per-train observation time is published; prdt is when the
        // prediction was generated, which is the closest honest answer.
        long prdt = epoch(t.optString("prdt", null));
        v.timestamp = prdt > 0 ? prdt : feedTime;
        return v;
    }

    /**
     * ctatt timestamps are naive local Chicago wall time with no offset, so they
     * must be read in that zone. Parsing them as UTC would put every train six
     * hours in the past and dim the whole system as stale.
     */
    private static long epoch(String s) {
        if (s == null || s.length() == 0)
            return 0L;
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("America/Chicago"));
        try {
            Date d = f.parse(s);
            return d == null ? 0L : d.getTime() / 1000L;
        } catch (ParseException e) {
            return 0L;
        }
    }

    /** One train on a line arrives as an object, several as an array. */
    private static JSONArray asArray(Object o) {
        if (o instanceof JSONArray)
            return (JSONArray) o;
        JSONArray a = new JSONArray();
        if (o instanceof JSONObject)
            a.put(o);
        return a;
    }

    private static double dbl(String s) {
        if (s == null || s.length() == 0)
            return Double.NaN;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private static String nullIfEmpty(String s) {
        return s == null || s.length() == 0 || "null".equals(s) ? null : s;
    }
}
