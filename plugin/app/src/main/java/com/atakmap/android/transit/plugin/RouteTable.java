package com.atakmap.android.transit.plugin;

import android.content.Context;

import com.atakmap.coremap.log.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Route metadata baked out of every agency's static GTFS routes.txt.
 *
 * A GTFS-Realtime VehiclePosition identifies its route with route_id and
 * nothing else. That id is an internal key: South Bend's 4 Lincolnway-Airport
 * bus reports route_id 7900, so a chip drawn straight from the realtime feed
 * shows a number no rider recognises, in a colour derived from a hash, with no
 * idea whether it is a bus or a train.
 *
 * routes.txt answers all three questions at once, off one lookup on the same
 * key the realtime feed already gives us, so the build bakes it into an asset
 * rather than asking the device to pull a multi-megabyte zip per agency.
 *
 * Parsing is lazy and happens on whichever poll thread asks first; the table is
 * ~5000 routes and costs a few hundred milliseconds once per process.
 */
final class RouteTable {

    private static final String TAG = "TransitRoutes";
    private static final String ASSET = "transit-routes.json";
    private static final Charset UTF8 = Charset.forName("UTF-8");

    /** What routes.txt knows about one route. Immutable; shared across markers. */
    static final class Route {
        /** route_short_name, or a short route_long_name. Null when the feed gave neither. */
        final String shortName;
        /** One of bus, rail, metro, tram, ferry, gondola, funicular. Never null. */
        final String mode;
        /** ARGB from route_color, or 0 when the agency published none. */
        final int color;

        Route(String shortName, String mode, int color) {
            this.shortName = shortName;
            this.mode = mode == null || mode.length() == 0 ? "bus" : mode;
            this.color = color;
        }
    }

    private final Context pluginContext;
    private Map<String, Map<String, Route>> byAgency = Collections.emptyMap();
    private boolean loaded;
    private String generatedAt = "unknown";

    RouteTable(Context pluginContext) {
        this.pluginContext = pluginContext;
    }

    String generatedAt() {
        return generatedAt;
    }

    int agencyCount() {
        return byAgency.size();
    }

    /**
     * Route metadata for a realtime route_id, or null when we have no table for
     * the agency or the id is not in it. Callers must cope with null: a quarter
     * of the agencies we offer publish a realtime feed we can read and a static
     * feed we cannot, and route ids drift between the two anyway.
     */
    Route lookup(String agencyId, String routeId) {
        if (agencyId == null || routeId == null || routeId.length() == 0)
            return null;
        ensureLoaded();
        Map<String, Route> table = byAgency.get(agencyId);
        if (table == null)
            return null;
        return table.get(routeId);
    }

    /**
     * The distinct modes this agency's static GTFS declares, for the pane's
     * mode filter. Empty when we have no table for the agency, in which case
     * the pane shows no filter and every vehicle is kept.
     */
    java.util.Set<String> modesFor(String agencyId) {
        if (agencyId == null)
            return Collections.emptySet();
        ensureLoaded();
        Map<String, Route> table = byAgency.get(agencyId);
        if (table == null)
            return Collections.emptySet();
        java.util.Set<String> modes = new java.util.HashSet<>();
        for (Route r : table.values())
            modes.add(r.mode);
        return modes;
    }

    private synchronized void ensureLoaded() {
        if (loaded)
            return;
        loaded = true; // one attempt per process; a missing asset must not retry per vehicle
        InputStream in = null;
        long t0 = System.currentTimeMillis();
        try {
            in = pluginContext.getAssets().open(ASSET);
            parse(new String(FeedClient.readAll(in), UTF8));
            int routes = 0;
            for (Map<String, Route> t : byAgency.values())
                routes += t.size();
            Log.d(TAG, "loaded " + routes + " routes for " + byAgency.size()
                    + " agencies in " + (System.currentTimeMillis() - t0) + "ms ("
                    + generatedAt + ")");
        } catch (Exception e) {
            Log.w(TAG, "route table unavailable; chips fall back to raw route ids", e);
            byAgency = Collections.emptyMap();
        } finally {
            Registry.quietClose(in);
        }
    }

    private void parse(String json) throws Exception {
        JSONObject root = new JSONObject(json);
        generatedAt = root.optString("generated_at", "unknown");
        JSONObject routes = root.optJSONObject("routes");
        if (routes == null)
            throw new IllegalStateException("no routes object");
        Map<String, Map<String, Route>> out = new HashMap<>();
        for (Iterator<String> ai = routes.keys(); ai.hasNext();) {
            String agencyId = ai.next();
            JSONObject table = routes.optJSONObject(agencyId);
            if (table == null)
                continue;
            Map<String, Route> parsed = new HashMap<>(table.length() * 2);
            for (Iterator<String> ri = table.keys(); ri.hasNext();) {
                String routeId = ri.next();
                JSONArray row = table.optJSONArray(routeId);
                if (row == null)
                    continue;
                // Trailing empties are trimmed by the builder, so a row is 0..3 long.
                String shortName = row.length() > 0 ? emptyToNull(row.optString(0, "")) : null;
                String mode = row.length() > 1 ? row.optString(1, "") : "";
                int color = row.length() > 2 ? parseColor(row.optString(2, "")) : 0;
                parsed.put(routeId, new Route(shortName, mode, color));
            }
            if (!parsed.isEmpty())
                out.put(agencyId, parsed);
        }
        byAgency = out;
    }

    private static String emptyToNull(String s) {
        return s == null || s.length() == 0 ? null : s;
    }

    /** GTFS route_color is six hex digits with no '#' and no alpha. */
    static int parseColor(String hex) {
        if (hex == null || hex.length() != 6)
            return 0;
        try {
            return 0xFF000000 | Integer.parseInt(hex, 16);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
