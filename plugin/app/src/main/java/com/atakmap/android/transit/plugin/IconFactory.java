package com.atakmap.android.transit.plugin;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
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
 * carrying the route short name, topped by a silhouette of the mode, rendered
 * once per (label, mode, colour, stale) pair and cached as a base64 PNG that
 * ATAK's Icon can take directly.
 *
 * Colour comes from the route's own GTFS route_color where the agency published
 * one. That matters more than it sounds: colouring by agency meant all 22 South
 * Bend buses were the same red, which tells a reader nothing. The agency-hash
 * palette survives only as the fallback for the ~18% of routes with no colour
 * and the agencies whose static feed we cannot fetch at all.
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

    private static final int SIZE = 72;
    /** The label chip. Its centre is the marker's anchor, so the chip sits on the fix. */
    private static final RectF CHIP = new RectF(10, 34, 62, 62);
    /** Mode silhouette, in the band above the chip. */
    private static final RectF GLYPH = new RectF(26, 2, 46, 22);
    private static final int ANCHOR_X = (int) CHIP.centerX();
    private static final int ANCHOR_Y = (int) CHIP.centerY();

    /** How far the direction pointer sticks out past the chip edge. */
    private static final float TAIL = 8f;
    private static final float HALF_BASE = 6.5f;

    /**
     * Course is quantised to sixteen compass points before it reaches the icon
     * cache. A marker redrawn on every one-degree change would blow the cache
     * out to 360 entries per chip and re-encode a PNG on most polls, to show a
     * difference nobody can see on a 52-pixel chip.
     */
    static final int COURSE_UNKNOWN = -1;
    private static final int COURSE_POINTS = 16;

    /** Quantises a heading in degrees to a compass point, or COURSE_UNKNOWN. */
    static int bucket(float courseDeg) {
        if (Float.isNaN(courseDeg))
            return COURSE_UNKNOWN;
        float d = courseDeg % 360f;
        if (d < 0)
            d += 360f;
        return Math.round(d / (360f / COURSE_POINTS)) % COURSE_POINTS;
    }

    private static final Map<String, String> CACHE = new HashMap<>();

    private IconFactory() {
    }

    /** Fallback colour for routes whose agency never published route_color. */
    static int colorFor(String agencyId) {
        if (agencyId == null)
            return PALETTE[0];
        int h = agencyId.hashCode();
        if (h == Integer.MIN_VALUE)
            h = 0;
        return PALETTE[Math.abs(h) % PALETTE.length];
    }

    static String uriFor(String label, String mode, int color, boolean stale, int course) {
        String key = label + "|" + mode + "|" + Integer.toHexString(color) + "|" + stale
                + "|" + course;
        synchronized (CACHE) {
            String uri = CACHE.get(key);
            if (uri == null) {
                uri = "base64:/" + render(label, mode, color, stale, course);
                CACHE.put(key, uri);
            }
            return uri;
        }
    }

    static Icon iconFor(String label, String mode, int color, boolean stale, int course) {
        return fromUri(uriFor(label, mode, color, stale, course));
    }

    private static Icon fromUri(String uri) {
        Icon.Builder b = new Icon.Builder();
        b.setImageUri(Icon.STATE_DEFAULT, uri);
        b.setAnchor(ANCHOR_X, ANCHOR_Y);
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
    static void apply(Marker m, String label, String mode, int color, boolean stale,
            int course) {
        String uri = uriFor(label, mode, color, stale, course);
        m.setMetaString("iconUri", uri);
        m.setIcon(fromUri(uri));
        m.setColor(color);
    }

    private static String render(String label, String mode, int color, boolean stale,
            int course) {
        Bitmap bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        int fill = stale ? dim(color) : color;
        int outline = stale ? 0xFF555555 : 0xFF101010;

        drawGlyph(c, mode, fill, outline);
        // Before the chip, so the pointer's base is covered by it and reads as
        // one shape rather than a triangle stuck on the side.
        drawCourse(c, course, fill, outline);

        // Drop shadow keeps the chip readable over satellite imagery.
        p.setColor(0x66000000);
        c.drawRoundRect(new RectF(CHIP.left + 2, CHIP.top + 2, CHIP.right + 2, CHIP.bottom + 2),
                9, 9, p);

        p.setColor(fill);
        c.drawRoundRect(CHIP, 9, 9, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f);
        p.setColor(outline);
        c.drawRoundRect(CHIP, 9, 9, p);
        p.setStyle(Paint.Style.FILL);

        String text = label == null || label.length() == 0 ? "?" : label;
        p.setColor(contrast(fill));
        p.setFakeBoldText(true);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(textSize(text));
        Paint.FontMetrics fm = p.getFontMetrics();
        float baseline = CHIP.centerY() - (fm.ascent + fm.descent) / 2f;
        c.drawText(text, CHIP.centerX(), baseline, p);

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.PNG, 100, bos);
        bmp.recycle();
        return Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP | Base64.URL_SAFE);
    }

    private static float textSize(String text) {
        switch (text.length()) {
            case 1:
            case 2:
                return 22f;
            case 3:
                return 19f;
            case 4:
                return 16f;
            default:
                return 13f;
        }
    }

    /**
     * Pointer on the chip's edge showing which way the vehicle is travelling.
     *
     * Answers "which side of the route is this one on" at a glance, which the
     * route colour alone cannot: both directions of a line share one colour, so
     * without this an inbound and an outbound train are indistinguishable.
     *
     * The pointer sits on the chip boundary rather than orbiting at a fixed
     * radius, so it stays inside the bitmap at every angle and always touches
     * the shape it belongs to.
     */
    private static void drawCourse(Canvas c, int course, int fill, int outline) {
        if (course == COURSE_UNKNOWN)
            return;
        double th = Math.toRadians(course * (360.0 / COURSE_POINTS));
        // Screen y grows downward, so north is -y.
        float dx = (float) Math.sin(th);
        float dy = (float) -Math.cos(th);
        float cx = CHIP.centerX();
        float cy = CHIP.centerY();
        // Walk the ray out to whichever chip edge it meets first.
        float tx = Math.abs(dx) < 1e-6f ? Float.MAX_VALUE : (CHIP.width() / 2f) / Math.abs(dx);
        float ty = Math.abs(dy) < 1e-6f ? Float.MAX_VALUE : (CHIP.height() / 2f) / Math.abs(dy);
        float t = Math.min(tx, ty);
        float bx = cx + dx * t;
        float by = cy + dy * t;
        float px = -dy;
        float py = dx;

        Path a = new Path();
        a.moveTo(bx + dx * TAIL, by + dy * TAIL);
        a.lineTo(bx + px * HALF_BASE, by + py * HALF_BASE);
        a.lineTo(bx - px * HALF_BASE, by - py * HALF_BASE);
        a.close();

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        shadow(c, p, a);
        paint(c, p, a, fill, outline);
    }

    // ---- mode silhouettes -------------------------------------------------
    //
    // Drawn with Path rather than shipped as drawables so the glyph picks up the
    // route colour and the stale dim for free. Shapes are authored in a 0..1 box
    // and scaled into GLYPH, so the layout survives a change to SIZE.

    private static void drawGlyph(Canvas c, String mode, int fill, int outline) {
        if (mode == null)
            mode = "bus";
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int detail = contrast(fill);

        if ("ferry".equals(mode)) {
            Path hull = new Path();
            hull.moveTo(gx(0.02f), gy(0.56f));
            hull.lineTo(gx(0.98f), gy(0.56f));
            hull.lineTo(gx(0.80f), gy(0.92f));
            hull.lineTo(gx(0.20f), gy(0.92f));
            hull.close();
            shadow(c, p, hull);
            paint(c, p, hull, fill, outline);
            RectF cabin = gr(0.28f, 0.16f, 0.72f, 0.56f);
            Path cab = new Path();
            cab.addRoundRect(cabin, 2f, 2f, Path.Direction.CW);
            paint(c, p, cab, fill, outline);
            p.setStyle(Paint.Style.FILL);
            p.setColor(detail);
            c.drawRect(gr(0.36f, 0.24f, 0.64f, 0.38f), p);
            return;
        }

        if ("gondola".equals(mode) || "funicular".equals(mode)) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f);
            p.setColor(outline);
            c.drawLine(gx(0f), gy(0.08f), gx(1f), gy(0.08f), p);
            c.drawLine(gx(0.5f), gy(0.08f), gx(0.5f), gy(0.30f), p);
            p.setStyle(Paint.Style.FILL);
            Path cabin = new Path();
            cabin.addRoundRect(gr(0.20f, 0.30f, 0.80f, 0.90f), 3f, 3f, Path.Direction.CW);
            shadow(c, p, cabin);
            paint(c, p, cabin, fill, outline);
            p.setStyle(Paint.Style.FILL);
            p.setColor(detail);
            c.drawRect(gr(0.30f, 0.40f, 0.70f, 0.60f), p);
            return;
        }

        if ("bus".equals(mode)) {
            Path body = new Path();
            body.addRoundRect(gr(0.06f, 0.10f, 0.94f, 0.78f), 4f, 4f, Path.Direction.CW);
            shadow(c, p, body);
            paint(c, p, body, fill, outline);
            p.setStyle(Paint.Style.FILL);
            p.setColor(detail);
            c.drawRect(gr(0.16f, 0.22f, 0.84f, 0.44f), p);
            p.setColor(outline);
            c.drawCircle(gx(0.28f), gy(0.82f), GLYPH.width() * 0.13f, p);
            c.drawCircle(gx(0.72f), gy(0.82f), GLYPH.width() * 0.13f, p);
            return;
        }

        // rail, metro, tram and anything unrecognised share a railcar body.
        if ("tram".equals(mode)) {
            // Overhead wire and pantograph: the one thing that reads as a streetcar.
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f);
            p.setColor(outline);
            c.drawLine(gx(0f), gy(0.04f), gx(1f), gy(0.04f), p);
            c.drawLine(gx(0.50f), gy(0.22f), gx(0.34f), gy(0.04f), p);
            p.setStyle(Paint.Style.FILL);
        } else if ("metro".equals(mode)) {
            // Tunnel arch over the car.
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f);
            p.setColor(outline);
            Path arch = new Path();
            arch.addArc(gr(0.0f, 0.04f, 1.0f, 1.10f), 180f, 180f);
            c.drawPath(arch, p);
            p.setStyle(Paint.Style.FILL);
        }

        float top = "rail".equals(mode) ? 0.06f : 0.22f;
        Path car = new Path();
        car.addRoundRect(gr(0.18f, top, 0.82f, 0.78f), 5f, 5f, Path.Direction.CW);
        shadow(c, p, car);
        paint(c, p, car, fill, outline);
        p.setStyle(Paint.Style.FILL);
        p.setColor(detail);
        c.drawRect(gr(0.27f, top + 0.12f, 0.73f, top + 0.30f), p);
        p.setColor(outline);
        c.drawRect(gr(0.26f, 0.78f, 0.40f, 0.88f), p);
        c.drawRect(gr(0.60f, 0.78f, 0.74f, 0.88f), p);
        if ("rail".equals(mode)) {
            p.setStrokeWidth(2f);
            p.setStyle(Paint.Style.STROKE);
            c.drawLine(gx(0f), gy(0.95f), gx(1f), gy(0.95f), p);
            p.setStyle(Paint.Style.FILL);
        }
    }

    private static void shadow(Canvas c, Paint p, Path path) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x55000000);
        c.save();
        c.translate(1.5f, 1.5f);
        c.drawPath(path, p);
        c.restore();
    }

    private static void paint(Canvas c, Paint p, Path path, int fill, int outline) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(fill);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.8f);
        p.setColor(outline);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
    }

    private static float gx(float v) {
        return GLYPH.left + v * GLYPH.width();
    }

    private static float gy(float v) {
        return GLYPH.top + v * GLYPH.height();
    }

    private static RectF gr(float l, float t, float r, float b) {
        return new RectF(gx(l), gy(t), gx(r), gy(b));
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
