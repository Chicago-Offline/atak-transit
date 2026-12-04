package com.atakmap.android.transit.plugin;

import com.atakmap.coremap.log.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.Charset;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/**
 * Amtraker v3 intercity rail positions.
 *
 * Amtrak publishes no GTFS-Realtime. Its own Track-A-Train service returns an
 * AES blob whose key must be scraped from the map page's JavaScript, which
 * breaks silently whenever they rotate it. Amtraker re-publishes the same data
 * as plain keyless JSON, so that is what we decode; the adapter boundary means
 * swapping in a first-party decoder later touches only this file.
 *
 * The document is an object of arrays keyed by train number, not a list:
 * { "2": [ {train}, ... ], "7": [ ... ] }. A number can carry more than one
 * train when consecutive days of the same run are both moving.
 */
final class Amtraker {

    private static final String TAG = "Amtraker";
    private static final Charset UTF8 = Charset.forName("UTF-8");

    static final String PROTOCOL = "amtraker";

    /** mph -> m/s. The feed reports ground speed in miles per hour. */
    private static final double MPH_TO_MPS = 0.44704d;

    /**
     * How far ahead of the device clock a reported observation may sit before
     * we stop believing it.
     *
     * Verified 2026-12-04: train 541 reported lastValTS 2026-12-04T16:14:40-08:00,
     * an Eastern wall-clock reading with a Pacific offset pasted onto it, which
     * places the observation three hours in the future. Since feedTimestamp is a
     * maximum, one such row would otherwise make the whole agency look like it
     * was last heard from after the poll that fetched it. Allow a few minutes
     * for honest clock skew between the device and the railroad, reject beyond.
     */
    private static final long FUTURE_SLACK_SEC = 300L;

    /**
     * One feed, three railroads. Amtraker carries Via Rail and Brightline in
     * the same document, so each registry row claims its own slice by id and
     * the rest are skipped rather than drawn under the wrong agency name.
     */
    private static final Map<String, String> PROVIDERS = new HashMap<>();

    /**
     * The feed gives a compass letter, not degrees, so a marker can only ever
     * point one of eight ways. That is still better than no heading at all:
     * it tells a reader which direction the train is working.
     */
    private static final Map<String, Float> HEADINGS = new HashMap<>();

    static {
        PROVIDERS.put("us-amtrak", "Amtrak");
        PROVIDERS.put("ca-via-rail", "Via");
        PROVIDERS.put("us-brightline", "Brightline");

        HEADINGS.put("N", 0f);
        HEADINGS.put("NE", 45f);
        HEADINGS.put("E", 90f);
        HEADINGS.put("SE", 135f);
        HEADINGS.put("S", 180f);
        HEADINGS.put("SW", 225f);
        HEADINGS.put("W", 270f);
        HEADINGS.put("NW", 315f);
    }

    private Amtraker() {
    }

    static GtfsRt.Result parse(byte[] body, String agencyId) {
        GtfsRt.Result out = new GtfsRt.Result();
        if (body == null || body.length == 0)
            return out;
        String wanted = PROVIDERS.get(agencyId);
        try {
            JSONObject root = new JSONObject(new String(body, UTF8));
            long newest = 0L;
            for (Iterator<String> it = root.keys(); it.hasNext();) {
                JSONArray runs = root.optJSONArray(it.next());
                if (runs == null)
                    continue;
                for (int i = 0; i < runs.length(); i++) {
                    JSONObject t = runs.optJSONObject(i);
                    if (t == null)
                        continue;
                    if (wanted != null && !wanted.equals(t.optString("provider", null))) {
                        out.skippedEntities++;
                        continue;
                    }
                    // Predeparture trains sit on their origin platform and
                    // Completed ones have already tied up; both still carry a
                    // stale fix that would litter the map with trains that are
                    // not running.
                    if (!"Active".equals(t.optString("trainState", null))) {
                        out.skippedEntities++;
                        continue;
                    }
                    Vehicle v = train(t, agencyId);
                    if (v.timestamp > 0 && v.timestamp > nowSec() + FUTURE_SLACK_SEC) {
                        // Unusable rather than wrong: the position is still
                        // good, we just cannot say when it was taken.
                        v.timestamp = 0L;
                    }
                    if (v.timestamp > newest)
                        newest = v.timestamp;
                    if (v.hasPosition())
                        out.vehicles.add(v);
                    else
                        out.droppedNoFix++;
                }
            }
            // No feed-level timestamp is published, so the freshest train
            // observation stands in for one.
            out.feedTimestamp = newest;
        } catch (Exception e) {
            Log.w(TAG, "amtraker parse failed", e);
        }
        return out;
    }

    private static Vehicle train(JSONObject t, String agencyId) {
        Vehicle v = new Vehicle();
        v.agencyId = agencyId;
        // trainID is "<number>-<day>", unique across the consecutive runs that
        // share a train number. trainNum alone would collide and make two
        // trains fight over one marker.
        v.vehicleId = nullIfEmpty(t.optString("trainID", null));
        v.tripId = v.vehicleId;
        v.routeId = nullIfEmpty(t.optString("routeName", null));
        // Where it is headed, which is what a reader wants off a rail marker.
        v.label = nullIfEmpty(t.optString("destName", null));
        // eventCode is the next station's code, the closest thing the feed has
        // to GTFS-RT's stop_id.
        v.stopId = nullIfEmpty(t.optString("eventCode", null));
        v.lat = t.optDouble("lat", Double.NaN);
        v.lon = t.optDouble("lon", Double.NaN);

        Float hdg = HEADINGS.get(t.optString("heading", "").trim().toUpperCase(Locale.US));
        v.bearing = hdg == null ? Float.NaN : hdg;

        double mph = t.optDouble("velocity", Double.NaN);
        v.speedMps = Double.isNaN(mph) ? Float.NaN : (float) (mph * MPH_TO_MPS);

        // lastValTS is when the railroad last validated this position.
        // updatedAt is only when Amtraker rebuilt its cache, so it is a
        // fallback, not a first choice.
        long ts = iso(t.optString("lastValTS", null));
        if (ts <= 0)
            ts = iso(t.optString("updatedAt", null));
        v.timestamp = ts;
        return v;
    }

    private static long nowSec() {
        return System.currentTimeMillis() / 1000L;
    }

    /**
     * ISO-8601, in the three shapes this one feed actually emits (counted
     * 2026-12-04): numeric offset 2026-12-04T15:05:39-06:00 from Amtrak,
     * bare UTC 2026-12-04T21:14:30Z from Via, and fractional UTC
     * 2026-12-04T21:15:31.409Z from Brightline and half of Via.
     *
     * SimpleDateFormat's Z token predates RFC 3339 and rejects the colon in the
     * offset; the colon-aware X token is API 24 and this plugin ships lower.
     * Stripping the colon is the portable reading. Fractional seconds have to
     * go too — leaving them makes the ss token stop early and the parse throw,
     * which silently zeroed every Brightline and 26 of 50 Via timestamps before
     * this was handled.
     */
    private static long iso(String s) {
        if (s == null || s.length() < 19)
            return 0L;
        String v = s.trim();
        int dot = v.indexOf('.');
        if (dot > 0) {
            int end = dot + 1;
            while (end < v.length() && Character.isDigit(v.charAt(end)))
                end++;
            v = v.substring(0, dot) + v.substring(end);
        }
        if (v.endsWith("Z"))
            v = v.substring(0, v.length() - 1) + "+0000";
        else if (v.length() > 6 && v.charAt(v.length() - 3) == ':') {
            char sign = v.charAt(v.length() - 6);
            if (sign == '+' || sign == '-')
                v = v.substring(0, v.length() - 3) + v.substring(v.length() - 2);
        }
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US);
        try {
            Date d = f.parse(v);
            return d == null ? 0L : d.getTime() / 1000L;
        } catch (ParseException e) {
            return 0L;
        }
    }

    private static String nullIfEmpty(String s) {
        if (s == null)
            return null;
        String v = s.trim();
        return v.length() == 0 || "null".equals(v) ? null : v;
    }
}
