package com.atakmap.android.transit.plugin;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.atak.plugins.impl.PluginLayoutInflater;
import com.atakmap.android.maps.MapView;
import com.atakmap.coremap.log.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * The plugin pane: what is near the map centre, what is switched on, and why a
 * given agency is not drawing anything.
 */
final class TransitPane implements TransitController.StatusListener {

    private static final String TAG = "TransitPane";

    private final Context pluginContext;
    private final MapView mapView;
    private final TransitController controller;

    private final View root;
    private final TextView status;
    private final TextView empty;
    private final ListView list;
    private final AgencyAdapter adapter;

    TransitPane(Context pluginContext, MapView mapView, TransitController controller) {
        this.pluginContext = pluginContext;
        this.mapView = mapView;
        this.controller = controller;

        root = PluginLayoutInflater.inflate(pluginContext, R.layout.main_layout, null);
        status = root.findViewById(R.id.transit_status);
        empty = root.findViewById(R.id.transit_empty);
        list = root.findViewById(R.id.transit_list);
        adapter = new AgencyAdapter();
        list.setAdapter(adapter);

        final CheckBox viewportOnly = root.findViewById(R.id.transit_viewport_only);
        viewportOnly.setChecked(controller.prefs().viewportOnly());
        viewportOnly.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                controller.prefs().setViewportOnly(viewportOnly.isChecked());
                controller.pollNow();
            }
        });

        final CheckBox routeLines = root.findViewById(R.id.transit_route_lines);
        routeLines.setChecked(controller.prefs().routeLines());
        routeLines.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                controller.setRouteLines(routeLines.isChecked());
            }
        });

        Button refresh = root.findViewById(R.id.transit_refresh);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                reload();
                controller.pollNow();
                toast("Polling enabled agencies");
            }
        });

        Button clear = root.findViewById(R.id.transit_clear);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                controller.prefs().disableAll();
                controller.layer().clear();
                reload();
                toast("All agencies off, markers cleared");
            }
        });

        controller.addStatusListener(this);
        reload();
    }

    View view() {
        return root;
    }

    void dispose() {
        controller.removeStatusListener(this);
    }

    /** Recomputes the nearby list for wherever the map is looking now. */
    void reload() {
        List<Agency> near = controller.nearby();
        // Anything already switched on stays listed even if the map has panned
        // away, otherwise a user cannot find the agency they need to switch off.
        for (String id : controller.prefs().enabledAgencies()) {
            Agency a = controller.registry().byId(id);
            if (a != null && !near.contains(a))
                near.add(a);
        }
        adapter.setItems(near);
        empty.setVisibility(near.isEmpty() ? View.VISIBLE : View.GONE);
        onStatus(controller.summary());
    }

    @Override
    public void onStatus(final String summary) {
        mapView.post(new Runnable() {
            @Override
            public void run() {
                status.setText(summary);
                adapter.notifyDataSetChanged();
            }
        });
    }

    private void toast(String msg) {
        Toast.makeText(mapView.getContext(), msg, Toast.LENGTH_SHORT).show();
    }

    private void promptForKey(final Agency agency) {
        final EditText input = new EditText(mapView.getContext());
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        input.setHint(Agency.AUTH_HEADER.equals(agency.auth)
                ? "value for header " + agency.authParam
                : "value for ?" + agency.authParam + "=");
        input.setText(controller.prefs().apiKey(agency.id));

        AlertDialog.Builder b = new AlertDialog.Builder(mapView.getContext());
        b.setTitle(agency.name);
        b.setMessage("This feed requires an API key. Keys are stored on this device only.");
        b.setView(input);
        b.setPositiveButton("Save", (dialog, which) -> {
            controller.prefs().setApiKey(agency.id, input.getText().toString());
            controller.pollNow();
            reload();
        });
        if (agency.signupUrl != null && agency.signupUrl.length() > 0) {
            b.setNeutralButton("Get a key", (dialog, which) -> {
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(agency.signupUrl));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    mapView.getContext().startActivity(i);
                } catch (Exception e) {
                    Log.w(TAG, "could not open signup url", e);
                    toast("Sign up at: " + agency.signupUrl);
                }
            });
        }
        b.setNegativeButton("Cancel", null);
        b.show();
    }

    private final class AgencyAdapter extends BaseAdapter {

        private List<Agency> items = new ArrayList<>();

        void setItems(List<Agency> items) {
            this.items = items;
            notifyDataSetChanged();
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public Object getItem(int position) {
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View row = convertView;
            if (row == null) {
                LayoutInflater inflater = LayoutInflater.from(pluginContext);
                row = PluginLayoutInflater.inflate(pluginContext, R.layout.agency_row, null);
            }
            final Agency a = items.get(position);

            TextView name = row.findViewById(R.id.agency_name);
            TextView sub = row.findViewById(R.id.agency_sub);
            final CheckBox on = row.findViewById(R.id.agency_enabled);
            Button key = row.findViewById(R.id.agency_key);

            name.setText(a.name);
            name.setTextColor(IconFactory.colorFor(a.id));
            sub.setText(subtitle(a));

            on.setOnCheckedChangeListener(null);
            on.setChecked(controller.prefs().isEnabled(a.id));
            on.setEnabled(a.supported);
            on.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked && a.needsKey()
                        && controller.prefs().apiKey(a.id).length() == 0
                        && a.testKey == null) {
                    on.setChecked(false);
                    promptForKey(a);
                    return;
                }
                controller.onAgencyToggled(a.id, isChecked);
            });

            key.setVisibility(a.needsKey() ? View.VISIBLE : View.GONE);
            key.setText(controller.prefs().apiKey(a.id).length() > 0 ? "Key \u2713" : "Key");
            key.setOnClickListener(v -> promptForKey(a));

            return row;
        }

        private String subtitle(Agency a) {
            StringBuilder sb = new StringBuilder();
            sb.append(a.city == null ? a.metro : a.city);
            if (!a.supported) {
                sb.append(" \u00b7 ").append(a.protocol).append(" adapter not implemented");
                return sb.toString();
            }
            TransitController.AgencyStatus st = controller.statusFor(a.id);
            if (st != null) {
                sb.append(" \u00b7 ").append(st.text);
            } else {
                sb.append(" \u00b7 ").append(describeStatus(a));
            }
            return sb.toString();
        }

        /** Desktop probe verdict, so the user knows before switching it on. */
        private String describeStatus(Agency a) {
            if ("open".equals(a.status))
                return "open feed";
            if ("needs_key".equals(a.status))
                return "needs API key";
            if ("empty".equals(a.status))
                return "feed responded empty when probed";
            if ("unreachable".equals(a.status))
                return "unreachable when probed";
            return a.status == null ? "unknown" : a.status;
        }
    }
}
