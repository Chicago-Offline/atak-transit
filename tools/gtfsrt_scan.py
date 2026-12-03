"""Dependency-free GTFS-Realtime protobuf wire scanner.

We do not need full deserialization and we refuse to add a protobuf runtime to a
registry build step. GTFS-RT's wire layout is stable enough to walk directly:

  FeedMessage  1=header(msg)  2=entity(msg, repeated)
  FeedEntity   1=id(str) 3=trip_update(msg) 4=vehicle(msg) 5=alert(msg)
  VehiclePos   2=position(msg) 5=timestamp(varint)
  Position     1=latitude(f32) 2=longitude(f32)

What we extract is exactly what validates a registry row: how many entities the
feed carries, which entity kinds, and the lat/lon of the first vehicle (so a feed
claiming to be Denver can be caught serving Atlanta).
"""

import struct

WIRE_VARINT, WIRE_64, WIRE_LEN, WIRE_32 = 0, 1, 2, 5


class WireError(ValueError):
    pass


def _varint(buf, i):
    val = shift = 0
    while True:
        if i >= len(buf):
            raise WireError("truncated varint")
        b = buf[i]
        i += 1
        val |= (b & 0x7F) << shift
        if not b & 0x80:
            return val, i
        shift += 7
        if shift > 63:
            raise WireError("varint too long")


def fields(buf, start=0, end=None):
    """Yield (field_number, wire_type, value) for one message body."""
    i, end = start, len(buf) if end is None else end
    while i < end:
        key, i = _varint(buf, i)
        fnum, wtype = key >> 3, key & 7
        if wtype == WIRE_VARINT:
            val, i = _varint(buf, i)
        elif wtype == WIRE_64:
            val, i = buf[i:i + 8], i + 8
        elif wtype == WIRE_LEN:
            ln, i = _varint(buf, i)
            if i + ln > end:
                raise WireError("truncated length-delimited field")
            val, i = buf[i:i + ln], i + ln
        elif wtype == WIRE_32:
            val, i = buf[i:i + 4], i + 4
        else:
            raise WireError(f"bad wire type {wtype}")
        yield fnum, wtype, val


def _f32(raw):
    return struct.unpack("<f", raw)[0] if len(raw) == 4 else None


def scan(body):
    """Return a summary dict for a GTFS-RT FeedMessage body."""
    out = {
        "entities": 0,
        "vehicle_positions": 0,
        "trip_updates": 0,
        "alerts": 0,
        "first_vehicle": None,
        "feed_timestamp": None,
    }
    for fnum, wtype, val in fields(body):
        if fnum == 1 and wtype == WIRE_LEN:          # FeedHeader
            for hf, hw, hv in fields(val):
                if hf == 3 and hw == WIRE_VARINT:    # header.timestamp
                    out["feed_timestamp"] = hv
        elif fnum == 2 and wtype == WIRE_LEN:        # FeedEntity
            out["entities"] += 1
            for ef, ew, ev in fields(val):
                if ew != WIRE_LEN:
                    continue
                if ef == 3:
                    out["trip_updates"] += 1
                elif ef == 5:
                    out["alerts"] += 1
                elif ef == 4:
                    out["vehicle_positions"] += 1
                    if out["first_vehicle"] is None:
                        # may return None for a Null Island vehicle; keep looking
                        out["first_vehicle"] = _position(ev)
    return out


def _position(vehicle_body):
    """First usable position in a VehiclePosition, skipping Null Island."""
    for vf, vw, vv in fields(vehicle_body):
        if vf == 2 and vw == WIRE_LEN:               # VehiclePosition.position
            lat = lon = None
            for pf, pw, pv in fields(vv):
                if pw != WIRE_32:
                    continue
                if pf == 1:
                    lat = _f32(pv)
                elif pf == 2:
                    lon = _f32(pv)
            if lat is None or lon is None:
                continue
            # Null Island is a sentinel, not a location. Metro Transit MSP
            # publishes vehicles at exactly 0,0; treating one as the feed's
            # first position made a healthy 326-vehicle feed look like it was
            # reporting from the Gulf of Guinea.
            if lat == 0.0 and lon == 0.0:
                continue
            return {"lat": round(lat, 5), "lon": round(lon, 5)}
    return None


def looks_like_gtfs_rt(body):
    """Cheap gate: a real feed starts with a FeedHeader and decodes cleanly."""
    if len(body) < 8:
        return False
    try:
        seen_header = False
        for fnum, wtype, val in fields(body):
            if fnum == 1 and wtype == WIRE_LEN:
                seen_header = True
            elif fnum not in (1, 2):
                return False
        return seen_header
    except WireError:
        return False
