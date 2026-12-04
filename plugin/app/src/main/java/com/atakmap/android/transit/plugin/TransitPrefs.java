package com.atakmap.android.transit.plugin;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Plugin settings. Lives in ATAK's shared preferences so the Tool Preferences
 * screen and the plugin pane see the same values.
 */
final class TransitPrefs {

    static final String KEY_ENABLED = "transit.enabled_agencies";
    static final String KEY_REFRESH = "transit.refresh_seconds";
    static final String KEY_STALE = "transit.stale_seconds";
    static final String KEY_MAX_PER_AGENCY = "transit.max_vehicles_per_agency";
    static final String KEY_VIEWPORT_ONLY = "transit.viewport_only";
    static final String KEY_ROUTE_LINES = "transit.route_lines";
    static final String KEY_REGISTRY_URL = "transit.registry_url";
    static final String KEY_PREFIX_APIKEY = "transit.key.";
    static final String KEY_PREFIX_MODES = "transit.modes_off.";

    static final int DEFAULT_REFRESH = 30;
    static final int DEFAULT_STALE = 180;
    static final int DEFAULT_MAX = 600;

    private final SharedPreferences prefs;

    TransitPrefs(Context atakContext) {
        this.prefs = PreferenceManager.getDefaultSharedPreferences(atakContext);
    }

    SharedPreferences raw() {
        return prefs;
    }

    Set<String> enabledAgencies() {
        Set<String> s = prefs.getStringSet(KEY_ENABLED, null);
        if (s == null)
            return Collections.emptySet();
        return new HashSet<>(s);
    }

    boolean isEnabled(String agencyId) {
        return enabledAgencies().contains(agencyId);
    }

    void setEnabled(String agencyId, boolean on) {
        Set<String> s = new HashSet<>(enabledAgencies());
        if (on)
            s.add(agencyId);
        else
            s.remove(agencyId);
        // Always store a fresh Set instance: SharedPreferences does not copy the
        // set it hands back, and mutating that instance makes the write a no-op.
        prefs.edit().putStringSet(KEY_ENABLED, s).apply();
    }

    void disableAll() {
        prefs.edit().putStringSet(KEY_ENABLED, new HashSet<String>()).apply();
    }

    /** Modes the user has switched OFF for this agency; empty means show all. */
    Set<String> disabledModes(String agencyId) {
        Set<String> s = prefs.getStringSet(KEY_PREFIX_MODES + agencyId, null);
        if (s == null || s.isEmpty())
            return Collections.emptySet();
        return new HashSet<>(s);
    }

    void setModeDisabled(String agencyId, String mode, boolean disabled) {
        // Always store a fresh Set instance: SharedPreferences does not copy.
        Set<String> s = new HashSet<>(disabledModes(agencyId));
        if (disabled)
            s.add(mode);
        else
            s.remove(mode);
        prefs.edit().putStringSet(KEY_PREFIX_MODES + agencyId, s).apply();
    }

    String apiKey(String agencyId) {
        String v = prefs.getString(KEY_PREFIX_APIKEY + agencyId, "");
        return v == null ? "" : v.trim();
    }

    void setApiKey(String agencyId, String key) {
        if (key == null || key.trim().length() == 0)
            prefs.edit().remove(KEY_PREFIX_APIKEY + agencyId).apply();
        else
            prefs.edit().putString(KEY_PREFIX_APIKEY + agencyId, key.trim()).apply();
    }

    int refreshSeconds() {
        return clampInt(KEY_REFRESH, DEFAULT_REFRESH, 10, 600);
    }

    int staleSeconds() {
        return clampInt(KEY_STALE, DEFAULT_STALE, 30, 3600);
    }

    int maxVehiclesPerAgency() {
        return clampInt(KEY_MAX_PER_AGENCY, DEFAULT_MAX, 25, 5000);
    }

    boolean viewportOnly() {
        return prefs.getBoolean(KEY_VIEWPORT_ONLY, true);
    }

    void setViewportOnly(boolean v) {
        prefs.edit().putBoolean(KEY_VIEWPORT_ONLY, v).apply();
    }

    /**
     * Whether to draw route geometry under the vehicle chips.
     *
     * On by default: the lines are the difference between a readable transit
     * map and a scatter of coloured dots. They cost one download per enabled
     * agency -- tens of KB, cached for a month -- so the default is worth it
     * even on a metered connection, and anyone who disagrees has this switch.
     */
    boolean routeLines() {
        return prefs.getBoolean(KEY_ROUTE_LINES, true);
    }

    void setRouteLines(boolean v) {
        prefs.edit().putBoolean(KEY_ROUTE_LINES, v).apply();
    }

    String registryUrl() {
        String v = prefs.getString(KEY_REGISTRY_URL, "");
        return v == null ? "" : v.trim();
    }

    /**
     * ATAK preference screens store numbers as strings. Read defensively so a
     * hand-edited value cannot wedge the poller at zero.
     */
    private int clampInt(String key, int def, int min, int max) {
        int v = def;
        try {
            Object raw = prefs.getAll().get(key);
            if (raw instanceof Integer)
                v = (Integer) raw;
            else if (raw instanceof String && ((String) raw).length() > 0)
                v = Integer.parseInt((String) raw);
        } catch (Exception e) {
            v = def;
        }
        return Math.max(min, Math.min(max, v));
    }
}
