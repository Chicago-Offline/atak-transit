package com.atakmap.android.transit.plugin;

import java.nio.charset.Charset;

/**
 * Minimal protobuf wire-format reader.
 *
 * We decode GTFS-Realtime without the protobuf runtime on purpose: the generated
 * bindings plus protobuf-javalite add roughly a megabyte to a plugin whose entire
 * job is to pull six fields out of a VehiclePosition. The wire format is stable
 * and self-describing enough to walk directly, exactly like tools/gtfsrt_scan.py
 * does on the desktop side.
 */
final class Pb {

    static final int WIRE_VARINT = 0;
    static final int WIRE_64BIT = 1;
    static final int WIRE_LEN = 2;
    static final int WIRE_32BIT = 5;

    private static final Charset UTF8 = Charset.forName("UTF-8");

    private final byte[] buf;
    private int pos;
    private final int end;

    Pb(byte[] buf) {
        this(buf, 0, buf.length);
    }

    Pb(byte[] buf, int off, int len) {
        this.buf = buf;
        this.pos = off;
        this.end = Math.min(buf.length, off + len);
    }

    boolean hasNext() {
        return pos < end;
    }

    /** Reads a varint. Truncated input yields what was read so far rather than throwing. */
    long varint() {
        long result = 0;
        int shift = 0;
        while (pos < end) {
            int b = buf[pos++] & 0xFF;
            result |= ((long) (b & 0x7F)) << shift;
            if ((b & 0x80) == 0)
                return result;
            shift += 7;
            if (shift > 63)
                return result;
        }
        return result;
    }

    int tag() {
        return (int) varint();
    }

    static int fieldOf(int tag) {
        return tag >>> 3;
    }

    static int wireOf(int tag) {
        return tag & 7;
    }

    int fixed32() {
        if (pos + 4 > end) {
            pos = end;
            return 0;
        }
        int v = (buf[pos] & 0xFF)
                | ((buf[pos + 1] & 0xFF) << 8)
                | ((buf[pos + 2] & 0xFF) << 16)
                | ((buf[pos + 3] & 0xFF) << 24);
        pos += 4;
        return v;
    }

    long fixed64() {
        long lo = fixed32() & 0xFFFFFFFFL;
        long hi = fixed32() & 0xFFFFFFFFL;
        return lo | (hi << 32);
    }

    float floatVal() {
        return Float.intBitsToFloat(fixed32());
    }

    double doubleVal() {
        return Double.longBitsToDouble(fixed64());
    }

    /** Length-delimited payload as a nested reader. Advances past the payload. */
    Pb sub() {
        int n = clampLen((int) varint());
        Pb child = new Pb(buf, pos, n);
        pos += n;
        return child;
    }

    String str() {
        int n = clampLen((int) varint());
        String s = new String(buf, pos, n, UTF8);
        pos += n;
        return s;
    }

    /** Skips the value for a tag whose field we do not care about. */
    void skip(int wire) {
        switch (wire) {
            case WIRE_VARINT:
                varint();
                break;
            case WIRE_64BIT:
                pos = Math.min(end, pos + 8);
                break;
            case WIRE_LEN: {
                // Must be two statements. "pos + clampLen(varint())" evaluates the
                // left operand before the call that advances pos, so the length
                // prefix never gets consumed and every nested message silently
                // decodes as empty.
                int n = clampLen((int) varint());
                pos = Math.min(end, pos + n);
                break;
            }
            case WIRE_32BIT:
                pos = Math.min(end, pos + 4);
                break;
            default:
                // Groups (3/4) are not used anywhere in gtfs-realtime.proto. Bail out
                // instead of looping forever on a corrupt stream.
                pos = end;
                break;
        }
    }

    private int clampLen(int n) {
        if (n < 0)
            return 0;
        return Math.min(n, end - pos);
    }
}
