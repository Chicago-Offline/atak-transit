package com.atakmap.android.transit.plugin;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.Base64;

import com.atakmap.android.maps.Marker;
import com.atakmap.coremap.maps.assets.Icon;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Route-chip marker icons, drawn at runtime.
 *
 * Shipping a drawable per transit mode would be dead weight and would still not
 * tell you which route you are looking at. Instead each marker is a rounded chip
 * carrying the route short name in the agency's assigned colour, rendered once
 * per (label, colour) pair and cached as a base64 PNG that ATAK's Icon can take
 * directly.
 */
final class IconFactory {

    /** Chicago Offline palette first, then enough distinct hues for a dense metro. */
    private static final int[] PALETTE = {
            0xFF00E5FF, // Signal Cyan
            0xFFFFB300, // Beacon Amber
            0xFF39FF14, // Mesh Green
            0xFFFF4081,
            0xFFB388FF,
            0xFFFF6E40,
            0xFF64FFDA,
            0xFFFFD740
    };

    private static final int SIZE = 56;
    private static final Map<String, String> CACHE = new HashMap<>();

    private IconFactory() {
    }

    static int colorFor(String agencyId) {
        if (agencyId == null)
            return PALETTE[0];
        int h = agencyId.hashCode();
        if (h == Integer.MIN_VALUE)
            h = 0;
        return PALETTE[Math.abs(h) % PALETTE.length];
    }

    static String uriFor(String label, int color, boolean stale) {
        String key = label + "|" + Integer.toHexString(color) + "|" + stale;
        synchronized (CACHE) {
            String uri = CACHE.get(key);
            if (uri == null) {
                uri = "base64:/" + render(label, color, stale);
                CACHE.put(key, uri);
            }
            return uri;
        }
    }

    static Icon iconFor(String label, int color, boolean stale) {
        return fromUri(uriFor(label, color, stale));
    }

    private static Icon fromUri(String uri) {
        Icon.Builder b = new Icon.Builder();
        b.setImageUri(Icon.STATE_DEFAULT, uri);
        b.setAnchor(SIZE / 2, SIZE / 2);
        b.setSize(SIZE, SIZE);
        return b.build();
    }

    /**
     * Puts the chip on a marker.
     *
     * Call this only after the marker is in its MapGroup. ATAK re-resolves a
     * marker's icon from its CoT type when the item is added, so an icon set
     * before the add is discarded. The iconUri metadata is written as well as
     * the Icon itself, because the type-driven mapper consults that key and
     * leaves the marker alone when it is already populated.
     */
    static void apply(Marker m, String label, int color, boolean stale) {
        String uri = uriFor(label, color, stale);
        m.setMetaString("iconUri", uri);
        m.setIcon(fromUri(uri));
        m.setColor(color);
    }

    private static String render(String label, int color, boolean stale) {
        Bitmap bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        int fill = stale ? dim(color) : color;
        RectF chip = new RectF(3, 13, SIZE - 3, SIZE - 13);

        // Drop shadow keeps the chip readable over satellite imagery.
        p.setColor(0x66000000);
        c.drawRoundRect(new RectF(chip.left + 2, chip.top + 2, chip.right + 2, chip.bottom + 2), 9, 9, p);

        p.setColor(fill);
        c.drawRoundRect(chip, 9, 9, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f);
        p.setColor(stale ? 0xFF555555 : 0xFF101010);
        c.drawRoundRect(chip, 9, 9, p);
        p.setStyle(Paint.Style.FILL);

        String text = label == null ? "?" : label;
        p.setColor(contrast(fill));
        p.setFakeBoldText(true);
        p.setTextAlign(Paint.Align.CENTER);
        float size = text.length() <= 2 ? 22f : text.length() == 3 ? 18f : 14f;
        p.setTextSize(size);
        Paint.FontMetrics fm = p.getFontMetrics();
        float baseline = chip.centerY() - (fm.ascent + fm.descent) / 2f;
        c.drawText(text, chip.centerX(), baseline, p);

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.PNG, 100, bos);
        bmp.recycle();
        return Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP | Base64.URL_SAFE);
    }

    private static int dim(int color) {
        return Color.argb(150, Color.red(color) / 2, Color.green(color) / 2, Color.blue(color) / 2);
    }

    /** Black on a bright chip, white on a dark one. */
    private static int contrast(int color) {
        double lum = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255d;
        return lum > 0.55 ? 0xFF000000 : 0xFFFFFFFF;
    }

    static void style(Marker m, int color) {
        m.setMetaBoolean("transit", true);
        m.setColor(color);
    }
}
