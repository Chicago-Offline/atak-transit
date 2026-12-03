package com.atakmap.android.transit.plugin;

import java.util.ArrayList;
import java.util.List;

/**
 * GTFS-Realtime FeedMessage decoder, vehicle positions only.
 *
 * Field numbers come straight from gtfs-realtime.proto:
 *   FeedMessage  1=header 2=entity
 *   FeedEntity   1=id 3=trip_update 4=vehicle 5=alert
 *   VehiclePosition 1=trip 2=position 4=timestamp 6=stop_id 8=vehicle 9=occupancy
 *   Position     1=lat(float) 2=lon(float) 3=bearing(float) 5=speed(float)
 *   TripDescriptor 1=trip_id 5=route_id
 *   VehicleDescriptor 1=id 2=label
 */
final class GtfsRt {

    static final class Result {
        final List<Vehicle> vehicles = new ArrayList<>();
        /** Entities present in the feed that carried no VehiclePosition. */
        int skippedEntities;
        /** Vehicles decoded but dropped for a missing or bogus fix. */
        int droppedNoFix;
        long feedTimestamp;
    }

    private GtfsRt() {
    }

    static Result parse(byte[] data, String agencyId) {
        Result out = new Result();
        if (data == null || data.length == 0)
            return out;
        Pb r = new Pb(data);
        while (r.hasNext()) {
            int tag = r.tag();
            if (tag == 0)
                break;
            int field = Pb.fieldOf(tag);
            int wire = Pb.wireOf(tag);
            if (field == 1 && wire == Pb.WIRE_LEN) {
                out.feedTimestamp = header(r.sub());
            } else if (field == 2 && wire == Pb.WIRE_LEN) {
                Vehicle v = entity(r.sub(), agencyId, out);
                if (v != null) {
                    if (v.hasPosition())
                        out.vehicles.add(v);
                    else
                        out.droppedNoFix++;
                }
            } else {
                r.skip(wire);
            }
        }
        return out;
    }

    /** FeedHeader: 1=gtfs_realtime_version 2=incrementality 3=timestamp */
    private static long header(Pb r) {
        long ts = 0;
        while (r.hasNext()) {
            int tag = r.tag();
            if (tag == 0)
                break;
            int field = Pb.fieldOf(tag);
            int wire = Pb.wireOf(tag);
            if (field == 3 && wire == Pb.WIRE_VARINT)
                ts = r.varint();
            else
                r.skip(wire);
        }
        return ts;
    }

    private static Vehicle entity(Pb r, String agencyId, Result out) {
        Vehicle v = null;
        while (r.hasNext()) {
            int tag = r.tag();
            if (tag == 0)
                break;
            int field = Pb.fieldOf(tag);
            int wire = Pb.wireOf(tag);
            if (field == 4 && wire == Pb.WIRE_LEN) {
                v = vehiclePosition(r.sub(), agencyId);
            } else {
                r.skip(wire);
            }
        }
        if (v == null)
            out.skippedEntities++;
        return v;
    }

    private static Vehicle vehiclePosition(Pb r, String agencyId) {
        Vehicle v = new Vehicle();
        v.agencyId = agencyId;
        while (r.hasNext()) {
            int tag = r.tag();
            if (tag == 0)
                break;
            int field = Pb.fieldOf(tag);
            int wire = Pb.wireOf(tag);
            switch (field) {
                case 1:
                    if (wire == Pb.WIRE_LEN)
                        trip(r.sub(), v);
                    else
                        r.skip(wire);
                    break;
                case 2:
                    if (wire == Pb.WIRE_LEN)
                        position(r.sub(), v);
                    else
                        r.skip(wire);
                    break;
                case 4:
                    if (wire == Pb.WIRE_VARINT)
                        v.timestamp = r.varint();
                    else
                        r.skip(wire);
                    break;
                case 6:
                    if (wire == Pb.WIRE_LEN)
                        v.stopId = r.str();
                    else
                        r.skip(wire);
                    break;
                case 8:
                    if (wire == Pb.WIRE_LEN)
                        descriptor(r.sub(), v);
                    else
                        r.skip(wire);
                    break;
                case 9:
                    if (wire == Pb.WIRE_VARINT)
                        v.occupancy = (int) r.varint();
                    else
                        r.skip(wire);
                    break;
                default:
                    r.skip(wire);
                    break;
            }
        }
        return v;
    }

    private static void position(Pb r, Vehicle v) {
        while (r.hasNext()) {
            int tag = r.tag();
            if (tag == 0)
                break;
            int field = Pb.fieldOf(tag);
            int wire = Pb.wireOf(tag);
            if (field == 1 && wire == Pb.WIRE_32BIT)
                v.lat = r.floatVal();
            else if (field == 2 && wire == Pb.WIRE_32BIT)
                v.lon = r.floatVal();
            else if (field == 3 && wire == Pb.WIRE_32BIT)
                v.bearing = r.floatVal();
            else if (field == 5 && wire == Pb.WIRE_32BIT)
                v.speedMps = r.floatVal();
            else
                r.skip(wire);
        }
    }

    private static void trip(Pb r, Vehicle v) {
        while (r.hasNext()) {
            int tag = r.tag();
            if (tag == 0)
                break;
            int field = Pb.fieldOf(tag);
            int wire = Pb.wireOf(tag);
            if (field == 1 && wire == Pb.WIRE_LEN)
                v.tripId = r.str();
            else if (field == 5 && wire == Pb.WIRE_LEN)
                v.routeId = r.str();
            else
                r.skip(wire);
        }
    }

    private static void descriptor(Pb r, Vehicle v) {
        while (r.hasNext()) {
            int tag = r.tag();
            if (tag == 0)
                break;
            int field = Pb.fieldOf(tag);
            int wire = Pb.wireOf(tag);
            if (field == 1 && wire == Pb.WIRE_LEN)
                v.vehicleId = r.str();
            else if (field == 2 && wire == Pb.WIRE_LEN)
                v.label = r.str();
            else
                r.skip(wire);
        }
    }
}
