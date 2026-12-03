
package com.atakmap.android.transit.plugin;

import android.content.Context;

import com.atak.plugins.impl.PluginContextProvider;
import com.atakmap.android.maps.MapView;
import com.atakmap.coremap.log.Log;

import gov.tak.api.plugin.IPlugin;
import gov.tak.api.plugin.IServiceController;
import gov.tak.api.ui.IHostUIService;
import gov.tak.api.ui.Pane;
import gov.tak.api.ui.PaneBuilder;
import gov.tak.api.ui.ToolbarItem;
import gov.tak.api.ui.ToolbarItemAdapter;
import gov.tak.platform.marshal.MarshalManager;

public class Transit implements IPlugin {

    private static final String TAG = "TransitPlugin";

    IServiceController serviceController;
    Context pluginContext;
    IHostUIService uiService;
    ToolbarItem toolbarItem;
    Pane transitPane;

    private TransitController controller;
    private TransitPane paneView;

    public Transit(IServiceController serviceController) {
        this.serviceController = serviceController;
        final PluginContextProvider ctxProvider = serviceController
                .getService(PluginContextProvider.class);
        if (ctxProvider != null) {
            pluginContext = ctxProvider.getPluginContext();
            pluginContext.setTheme(R.style.ATAKPluginTheme);
        }

        // obtain the UI service
        uiService = serviceController.getService(IHostUIService.class);

        // initialize the toolbar button for the plugin

        // create the button and set the identifier to be well known
        // if you fail to do this, the toolbar configuration will never
        // be able to find it again after the user moves the icon.
        toolbarItem = new ToolbarItem.Builder(
                pluginContext.getString(R.string.app_name),
                MarshalManager.marshal(
                        pluginContext.getResources().getDrawable(R.drawable.ic_launcher),
                        android.graphics.drawable.Drawable.class,
                        gov.tak.api.commons.graphics.Bitmap.class))
                .setListener(new ToolbarItemAdapter() {
                    @Override
                    public void onClick(ToolbarItem item) {
                        showPane();
                    }
                }).setIdentifier(pluginContext.getPackageName())
                .build();
    }

    @Override
    public void onStart() {
        if (uiService == null)
            return;

        uiService.addToolbarItem(toolbarItem);

        MapView mapView = MapView.getMapView();
        if (mapView == null) {
            Log.w(TAG, "no MapView at start; transit polling will begin when the pane opens");
            return;
        }
        startController(mapView);
    }

    @Override
    public void onStop() {
        if (uiService != null)
            uiService.removeToolbarItem(toolbarItem);
        if (paneView != null) {
            paneView.dispose();
            paneView = null;
        }
        if (controller != null) {
            controller.stop();
            controller = null;
        }
        transitPane = null;
    }

    private synchronized TransitController startController(MapView mapView) {
        if (controller == null) {
            controller = new TransitController(mapView, pluginContext);
            controller.start();
        }
        return controller;
    }

    private void showPane() {
        MapView mapView = MapView.getMapView();
        if (mapView == null) {
            Log.e(TAG, "cannot show pane without a MapView");
            return;
        }
        TransitController c = startController(mapView);

        if (transitPane == null) {
            paneView = new TransitPane(pluginContext, mapView, c);
            transitPane = new PaneBuilder(paneView.view())
                    .setMetaValue(Pane.RELATIVE_LOCATION, Pane.Location.Default)
                    .setMetaValue(Pane.PREFERRED_WIDTH_RATIO, 0.5D)
                    .setMetaValue(Pane.PREFERRED_HEIGHT_RATIO, 0.5D)
                    .build();
        } else if (paneView != null) {
            // Nearby agencies depend on where the map is looking, so recompute
            // every time the pane is raised rather than only on first inflate.
            paneView.reload();
        }

        if (!uiService.isPaneVisible(transitPane))
            uiService.showPane(transitPane, null);
    }
}
