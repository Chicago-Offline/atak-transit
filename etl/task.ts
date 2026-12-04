import type { Static, TSchema } from '@sinclair/typebox';
import { Type } from '@sinclair/typebox';
import type { Event } from '@tak-ps/etl';
import ETL, {
    SchemaType,
    handler as internal,
    local,
    fetch,
    Feature,
    DataFlowType,
    InvocationType
} from '@tak-ps/etl';

const DEFAULT_REGISTRY_URL = 'https://raw.githubusercontent.com/Chicago-Offline/atak-transit/main/registry/runtime.json';

/** Routes requested from the CTA Train Tracker when no filter is given */
const CTA_ALL_ROUTES = 'red,blue,brn,g,org,p,pink,y';

/** CoT type for a civilian ground vehicle - same type the ATAK plugin emits */
const COT_TYPE = 'a-n-G-E-V-C';

const MPH_TO_MPS = 0.44704;

const COMPASS: Record<string, number> = {
    N: 0, NE: 45, E: 90, SE: 135, S: 180, SW: 225, W: 270, NW: 315
};

const AgencyInput = Type.Object({
    AgencyId: Type.String({
        description: 'Agency "id" from registry/runtime.json - ie "chicago-cta" or "us-il-cta-rail"'
    }),
    ApiKey: Type.Optional(Type.String({
        description: 'API key for agencies whose registry "auth" is not "none". Stored as a Layer secret.'
    })),
    Routes: Type.Optional(Type.String({
        description: 'Optional comma separated route_id allowlist - vehicles on other routes are dropped'
    }))
});

const InputSchema = Type.Object({
    AGENCIES: Type.Array(AgencyInput, {
        description: 'Transit agencies to poll. Each row maps to one entry in the atak-transit runtime registry.'
    }),
    REGISTRY_URL: Type.String({
        default: DEFAULT_REGISTRY_URL,
        description: 'Source of the runtime registry. Override to pin a fork or a specific commit.'
    }),
    STALE_SECONDS: Type.Integer({
        default: 300,
        minimum: 30,
        description: 'How long a vehicle marker stays on the map after its last report'
    }),
    MAX_AGE_SECONDS: Type.Integer({
        default: 900,
        minimum: 0,
        description: 'Drop vehicles whose feed timestamp is older than this. 0 disables the check.'
    }),
    DEBUG: Type.Boolean({
        default: false,
        description: 'Log per-agency fetch and decode counts'
    })
});

const OutputSchema = Type.Object({
    agency: Type.String({ description: 'Registry agency id' }),
    agency_name: Type.String({ description: 'Human readable agency name' }),
    protocol: Type.String({ description: 'Feed protocol used to decode this vehicle' }),
    vehicle: Type.Optional(Type.String({ description: 'Vehicle id reported by the feed' })),
    label: Type.Optional(Type.String({ description: 'Vehicle label - fleet number or run number' })),
    route: Type.Optional(Type.String({ description: 'Route id' })),
    trip: Type.Optional(Type.String({ description: 'Trip id' })),
    stop: Type.Optional(Type.String({ description: 'Next or current stop id' })),
    destination: Type.Optional(Type.String({ description: 'Headsign or destination' })),
    occupancy: Type.Optional(Type.Integer({ description: 'GTFS-RT OccupancyStatus enum value' })),
    reported: Type.Optional(Type.String({ description: 'Feed reported position time, ISO 8601' }))
});

type RegistryAgency = {
    id: string;
    name: string;
    city?: string;
    metro?: string;
    region?: string;
    protocol: string;
    supported?: boolean;
    vp?: string;
    auth?: string;
    param?: string;
    status?: string;
};

type Vehicle = {
    vehicleId?: string;
    label?: string;
    routeId?: string;
    tripId?: string;
    stopId?: string;
    destination?: string;
    lat: number;
    lon: number;
    bearing?: number;
    speedMps?: number;
    timestamp?: number;
    occupancy?: number;
};

/*
 * Minimal protobuf wire reader.
 *
 * GTFS-Realtime is the only protobuf this task consumes and it only needs six
 * fields out of it, so walking the wire directly avoids shipping a protobuf
 * runtime and a generated descriptor into the Lambda image. Field numbers are
 * the same ones the ATAK plugin's GtfsRt.java uses.
 */
const WIRE_VARINT = 0;
const WIRE_64BIT = 1;
const WIRE_LEN = 2;
const WIRE_32BIT = 5;

class Reader {
    private readonly buf: Uint8Array;
    private readonly view: DataView;
    private pos: number;
    private readonly end: number;

    constructor(buf: Uint8Array, start = 0, end = buf.length) {
        this.buf = buf;
        this.view = new DataView(buf.buffer, buf.byteOffset, buf.byteLength);
        this.pos = start;
        this.end = end;
    }

    get eof(): boolean {
        return this.pos >= this.end;
    }

    varint(): number {
        // Accumulate with a multiplier rather than << so 64 bit timestamps
        // survive - JS bitwise ops truncate to 32 bits.
        let value = 0;
        let scale = 1;
        for (let i = 0; i < 10; i++) {
            if (this.pos >= this.end) throw new Error('truncated varint');
            const byte = this.buf[this.pos++];
            value += (byte & 0x7f) * scale;
            if ((byte & 0x80) === 0) return value;
            scale *= 128;
        }
        throw new Error('varint too long');
    }

    float(): number {
        if (this.pos + 4 > this.end) throw new Error('truncated float');
        const value = this.view.getFloat32(this.pos, true);
        this.pos += 4;
        return value;
    }

    slice(): { start: number; end: number } {
        const len = this.varint();
        const start = this.pos;
        const end = start + len;
        if (end > this.end) throw new Error('truncated length delimited field');
        this.pos = end;
        return { start, end };
    }

    string(): string {
        const { start, end } = this.slice();
        return new TextDecoder().decode(this.buf.subarray(start, end));
    }

    sub(): Reader {
        const { start, end } = this.slice();
        return new Reader(this.buf, start, end);
    }

    skip(wire: number): void {
        if (wire === WIRE_VARINT) this.varint();
        else if (wire === WIRE_64BIT) this.pos += 8;
        else if (wire === WIRE_LEN) this.slice();
        else if (wire === WIRE_32BIT) this.pos += 4;
        else throw new Error('unknown wire type ' + String(wire));

        if (this.pos > this.end) throw new Error('truncated field');
    }

    *fields(): Generator<{ field: number; wire: number }> {
        while (!this.eof) {
            const tag = this.varint();
            yield { field: tag >>> 3, wire: tag & 0x07 };
        }
    }
}

/** GTFS-RT Position: 1=latitude 2=longitude 3=bearing 5=speed */
function readPosition(r: Reader, out: Vehicle): void {
    for (const { field, wire } of r.fields()) {
        if (wire === WIRE_32BIT && field === 1) out.lat = r.float();
        else if (wire === WIRE_32BIT && field === 2) out.lon = r.float();
        else if (wire === WIRE_32BIT && field === 3) out.bearing = r.float();
        else if (wire === WIRE_32BIT && field === 5) out.speedMps = r.float();
        else r.skip(wire);
    }
}

/** GTFS-RT TripDescriptor: 1=trip_id 5=route_id */
function readTrip(r: Reader, out: Vehicle): void {
    for (const { field, wire } of r.fields()) {
        if (wire === WIRE_LEN && field === 1) out.tripId = r.string();
        else if (wire === WIRE_LEN && field === 5) out.routeId = r.string();
        else r.skip(wire);
    }
}

/** GTFS-RT VehicleDescriptor: 1=id 2=label */
function readVehicleDescriptor(r: Reader, out: Vehicle): void {
    for (const { field, wire } of r.fields()) {
        if (wire === WIRE_LEN && field === 1) out.vehicleId = r.string();
        else if (wire === WIRE_LEN && field === 2) out.label = r.string();
        else r.skip(wire);
    }
}

/**
 * GTFS-RT VehiclePosition: 1=trip 2=position 3=current_stop_sequence 4=current_status
 * 5=timestamp 6=congestion_level 7=stop_id 8=vehicle 9=occupancy_status
 *
 * Verified against `protoc --decode_raw` on a live Cobb Linc feed - do not
 * "correct" timestamp to field 4, that field is current_status and decoding it
 * as a time yields 1970 and ages every vehicle out of the layer.
 */
function readVehiclePosition(r: Reader): Vehicle {
    const out: Vehicle = { lat: NaN, lon: NaN };

    for (const { field, wire } of r.fields()) {
        if (wire === WIRE_LEN && field === 1) readTrip(r.sub(), out);
        else if (wire === WIRE_LEN && field === 2) readPosition(r.sub(), out);
        else if (wire === WIRE_VARINT && field === 5) out.timestamp = r.varint();
        else if (wire === WIRE_LEN && field === 7) out.stopId = r.string();
        else if (wire === WIRE_LEN && field === 8) readVehicleDescriptor(r.sub(), out);
        else if (wire === WIRE_VARINT && field === 9) out.occupancy = r.varint();
        else r.skip(wire);
    }

    return out;
}

/** GTFS-RT FeedMessage: 1=header 2=entity, FeedEntity: 4=vehicle */
export function decodeGtfsRt(body: Uint8Array): Vehicle[] {
    const vehicles: Vehicle[] = [];
    const root = new Reader(body);

    for (const { field, wire } of root.fields()) {
        if (wire === WIRE_LEN && field === 2) {
            const entity = root.sub();
            for (const inner of entity.fields()) {
                if (inner.wire === WIRE_LEN && inner.field === 4) {
                    vehicles.push(readVehiclePosition(entity.sub()));
                } else {
                    entity.skip(inner.wire);
                }
            }
        } else {
            root.skip(wire);
        }
    }

    return vehicles;
}

/*
 * A vehicle without a usable fix is worse than no vehicle at all. Metro Transit
 * (MSP) publishes 0,0 for buses that have not acquired GPS - dropping Null
 * Island here keeps a pile of markers from stacking up off the coast of Ghana.
 */
export function hasPosition(v: Vehicle): boolean {
    if (!Number.isFinite(v.lat) || !Number.isFinite(v.lon)) return false;
    if (v.lat < -90 || v.lat > 90 || v.lon < -180 || v.lon > 180) return false;
    return Math.abs(v.lat) >= 1e-6 || Math.abs(v.lon) >= 1e-6;
}

function num(input: unknown): number | undefined {
    if (typeof input === 'number' && Number.isFinite(input)) return input;
    if (typeof input === 'string' && input.trim() !== '') {
        const parsed = Number(input);
        if (Number.isFinite(parsed)) return parsed;
    }
    return undefined;
}

function str(input: unknown): string | undefined {
    if (typeof input === 'string' && input.trim() !== '') return input.trim();
    if (typeof input === 'number') return String(input);
    return undefined;
}

/** CTA reports headings as degrees, Amtraker as an 8 point compass string */
function heading(input: unknown): number | undefined {
    const parsed = num(input);
    if (parsed !== undefined) return ((parsed % 360) + 360) % 360;
    if (typeof input === 'string') {
        const deg = COMPASS[input.trim().toUpperCase()];
        if (deg !== undefined) return deg;
    }
    return undefined;
}

/**
 * Offset of a zone at a given instant, in minutes east of UTC.
 *
 * CTA stamps its predictions in naive America/Chicago local time with no
 * offset, so a hardcoded -06:00 silently breaks for the ~8 months of CDT:
 * every train reads an hour old and MAX_AGE_SECONDS drops the whole layer.
 */
function zoneOffsetMinutes(instant: number, timeZone: string): number {
    const name = new Intl.DateTimeFormat('en-US', { timeZone, timeZoneName: 'longOffset' })
        .formatToParts(new Date(instant))
        .find((part) => part.type === 'timeZoneName')?.value;

    const match = /GMT([+-])(\d{2}):(\d{2})/.exec(name ?? '');
    if (!match) return 0;

    const minutes = Number(match[2]) * 60 + Number(match[3]);
    return match[1] === '-' ? -minutes : minutes;
}

function epoch(input: unknown, timeZone = 'America/Chicago'): number | undefined {
    const raw = str(input);
    if (raw === undefined) return undefined;

    if (/(Z|[+-]\d{2}:?\d{2})$/.test(raw)) {
        const parsed = Date.parse(raw);
        return Number.isFinite(parsed) ? Math.round(parsed / 1000) : undefined;
    }

    // Read the naive stamp as UTC, then back out the zone's offset at that instant
    const asUtc = Date.parse(raw + 'Z');
    if (!Number.isFinite(asUtc)) return undefined;

    const offset = zoneOffsetMinutes(asUtc, timeZone);
    return Math.round((asUtc - offset * 60_000) / 1000);
}

function isRecord(input: unknown): input is Record<string, unknown> {
    return typeof input === 'object' && input !== null;
}

/** Feeds are inconsistent about wrapping single items in an array */
function asArray(input: unknown): unknown[] {
    if (Array.isArray(input)) return input;
    if (input === undefined || input === null) return [];
    return [input];
}

/** CTA Train Tracker ttpositions.aspx - one entry per route, one train per run */
export function decodeTtPositions(body: unknown): Vehicle[] {
    const vehicles: Vehicle[] = [];
    if (!isRecord(body)) return vehicles;
    const ctatt = body.ctatt;
    if (!isRecord(ctatt)) return vehicles;

    for (const route of asArray(ctatt.route)) {
        if (!isRecord(route)) continue;
        const entry = route;
        const routeId = str(entry['@name']);

        for (const train of asArray(entry.train)) {
            if (!isRecord(train)) continue;
            const t = train;
            const lat = num(t.lat);
            const lon = num(t.lon);
            if (lat === undefined || lon === undefined) continue;

            vehicles.push({
                vehicleId: str(t.rn),
                label: str(t.rn),
                routeId,
                tripId: str(t.rn),
                stopId: str(t.nextStaId),
                destination: str(t.destNm) ?? str(t.nextStaNm),
                lat,
                lon,
                bearing: heading(t.heading),
                timestamp: epoch(t.prdt)
            });
        }
    }

    return vehicles;
}

/** Amtraker v3 - one object keyed by train number, each holding an array of trains */
export function decodeAmtraker(body: unknown, provider: string | undefined): Vehicle[] {
    const vehicles: Vehicle[] = [];
    if (!isRecord(body)) return vehicles;

    const wanted = provider?.toLowerCase();

    for (const group of Object.values(body)) {
        for (const train of asArray(group)) {
            if (!isRecord(train)) continue;
            const t = train;

            if (wanted && str(t.provider)?.toLowerCase() !== wanted) continue;
            if (str(t.trainState)?.toLowerCase() !== 'active') continue;

            const lat = num(t.lat);
            const lon = num(t.lon);
            if (lat === undefined || lon === undefined) continue;

            const mph = num(t.velocity);

            vehicles.push({
                vehicleId: str(t.trainID) ?? str(t.objectID),
                label: str(t.trainNum),
                routeId: str(t.routeName),
                tripId: str(t.trainID),
                stopId: str(t.eventCode),
                destination: str(t.destName),
                lat,
                lon,
                bearing: heading(t.heading),
                speedMps: mph === undefined ? undefined : mph * MPH_TO_MPS,
                timestamp: epoch(t.updatedAt)
            });
        }
    }

    return vehicles;
}

/** Amtraker serves every operator from one URL, so the registry id picks the provider */
function amtrakerProvider(id: string): string | undefined {
    if (id.includes('via')) return 'Via';
    if (id.includes('brightline')) return 'Brightline';
    if (id.includes('amtrak')) return 'Amtrak';
    return undefined;
}

/*
 * The registry records how each agency wants its key presented. Keeping that
 * decision in the registry is what lets the plugin and this task share one
 * source of truth - do not special case agencies here.
 */
function authorize(
    agency: RegistryAgency,
    apiKey: string | undefined
): { url: URL; headers: Record<string, string> } {
    if (agency.vp === undefined) throw new Error('agency ' + agency.id + ' has no feed url');
    const url = new URL(agency.vp);
    const headers: Record<string, string> = {};
    const auth = agency.auth ?? 'none';

    if (auth === 'none') return { url, headers };

    if (!apiKey) {
        throw new Error('agency ' + agency.id + ' requires auth "' + auth + '" but no ApiKey was configured');
    }

    if (auth === 'query_key') {
        url.searchParams.set(agency.param ?? 'key', apiKey);
    } else if (auth === 'header_key') {
        headers[agency.param ?? 'Authorization'] = apiKey;
    } else if (auth === 'bearer') {
        headers[agency.param ?? 'Authorization'] = 'Bearer ' + apiKey;
    } else {
        throw new Error('agency ' + agency.id + ' has unknown auth mode "' + auth + '"');
    }

    return { url, headers };
}

function callsign(agency: RegistryAgency, v: Vehicle): string {
    const route = v.routeId ?? '';
    const unit = v.label && v.label !== v.routeId ? v.label : v.vehicleId ?? '';
    const name = [route, unit].filter(Boolean).join(' ').trim();
    const shortName = agency.city ?? agency.name;

    if (!name) return shortName + ' vehicle';
    return name + ' (' + shortName + ')';
}

export default class Task extends ETL {
    static name = 'etl-atak-transit';
    static flow = [DataFlowType.Incoming];
    static invocation = [InvocationType.Schedule];

    async schema(
        type: SchemaType = SchemaType.Input,
        flow: DataFlowType = DataFlowType.Incoming
    ): Promise<TSchema> {
        if (flow !== DataFlowType.Incoming) return Type.Object({});
        return type === SchemaType.Input ? InputSchema : OutputSchema;
    }

    async control(): Promise<void> {
        const env = await this.env(InputSchema);

        if (env.AGENCIES.length === 0) {
            throw new Error('No AGENCIES configured - add at least one registry agency id');
        }

        const registry = await this.registry(env.REGISTRY_URL || DEFAULT_REGISTRY_URL);
        const features: Static<typeof Feature.InputFeature>[] = [];
        const errors: string[] = [];

        for (const request of env.AGENCIES) {
            const id = request.AgencyId.trim();
            const agency = registry.get(id);

            if (agency === undefined) {
                errors.push(id + ': not found in registry');
                continue;
            } else if (agency.vp === undefined) {
                errors.push(id + ': registry has no vehicle position feed');
                continue;
            } else if (!agency.supported) {
                errors.push(id + ': marked unsupported in registry');
                continue;
            }

            try {
                const vehicles = await this.poll(agency, request.ApiKey);
                const allow = (request.Routes ?? '')
                    .split(',')
                    .map((route) => route.trim())
                    .filter(Boolean);

                let kept = 0;
                const now = Math.floor(Date.now() / 1000);

                for (const vehicle of vehicles) {
                    if (!hasPosition(vehicle)) continue;
                    if (allow.length > 0 && (vehicle.routeId === undefined || !allow.includes(vehicle.routeId))) continue;

                    // Feeds routinely run a few seconds into the future - only age out the past
                    const aged = env.MAX_AGE_SECONDS > 0
                        && vehicle.timestamp !== undefined
                        && now - vehicle.timestamp > env.MAX_AGE_SECONDS;
                    if (aged) continue;

                    features.push(this.feature(agency, vehicle, env.STALE_SECONDS));
                    kept++;
                }

                if (env.DEBUG) {
                    console.log('ok - ' + agency.id + ': ' + String(vehicles.length) + ' decoded, ' + String(kept) + ' published');
                }
            } catch (err) {
                errors.push(id + ': ' + (err instanceof Error ? err.message : String(err)));
            }
        }

        for (const error of errors) console.error('not ok - ' + error);

        if (features.length === 0 && errors.length > 0) {
            throw new Error('No agency feed succeeded: ' + errors.join('; '));
        }

        console.log('ok - submitting ' + String(features.length) + ' vehicles from ' + String(env.AGENCIES.length) + ' agencies');

        await this.submit({
            type: 'FeatureCollection',
            features
        });
    }

    async registry(url: string): Promise<Map<string, RegistryAgency>> {
        const res = await fetch(new URL(url));

        if (!res.ok) {
            throw new Error('Registry fetch failed: ' + String(res.status) + ' ' + res.statusText);
        }

        const body = await res.typed(Type.Object({
            agencies: Type.Array(Type.Unknown())
        }));

        const map = new Map<string, RegistryAgency>();
        for (const entry of body.agencies) {
            if (!isRecord(entry)) continue;
            if (typeof entry.id !== 'string' || typeof entry.protocol !== 'string') continue;

            map.set(entry.id, {
                id: entry.id,
                name: str(entry.name) ?? entry.id,
                city: str(entry.city),
                metro: str(entry.metro),
                region: str(entry.region),
                protocol: entry.protocol,
                supported: entry.supported === true,
                vp: str(entry.vp),
                auth: str(entry.auth),
                param: str(entry.param),
                status: str(entry.status)
            });
        }

        return map;
    }

    async poll(agency: RegistryAgency, apiKey?: string): Promise<Vehicle[]> {
        const { url, headers } = authorize(agency, apiKey);

        if (agency.protocol === 'ttpositions' && !url.searchParams.has('rt')) {
            url.searchParams.set('rt', CTA_ALL_ROUTES);
            url.searchParams.set('outputType', 'JSON');
        }

        const res = await fetch(url, {
            headers: {
                Accept: agency.protocol === 'gtfs-rt' ? 'application/x-protobuf' : 'application/json',
                ...headers
            }
        });

        if (!res.ok) {
            throw new Error('feed returned ' + String(res.status) + ' ' + res.statusText);
        }

        if (agency.protocol === 'gtfs-rt') return decodeGtfsRt(new Uint8Array(await res.arrayBuffer()));
        if (agency.protocol === 'ttpositions') return decodeTtPositions(await res.json());
        if (agency.protocol === 'amtraker') return decodeAmtraker(await res.json(), amtrakerProvider(agency.id));
        throw new Error('protocol "' + agency.protocol + '" is not implemented by this ETL');
    }

    feature(
        agency: RegistryAgency,
        vehicle: Vehicle,
        staleSeconds: number
    ): Static<typeof Feature.InputFeature> {
        const reported = vehicle.timestamp === undefined ? new Date() : new Date(vehicle.timestamp * 1000);

        // Stale is measured from the fix, not from now - an old fix should not
        // get a full stale window just because this run happened to pick it up.
        const stale = new Date(reported.getTime() + staleSeconds * 1000);
        const uid = 'transit.' + agency.id + '.' + (
            vehicle.vehicleId
            ?? vehicle.label
            ?? vehicle.tripId
            ?? (vehicle.routeId ?? 'veh') + '@' + String(vehicle.lat) + ',' + String(vehicle.lon)
        );

        const remarks = [
            agency.name,
            vehicle.routeId ? 'Route: ' + vehicle.routeId : undefined,
            vehicle.destination ? 'To: ' + vehicle.destination : undefined,
            vehicle.tripId ? 'Trip: ' + vehicle.tripId : undefined,
            vehicle.stopId ? 'Stop: ' + vehicle.stopId : undefined,
            vehicle.speedMps !== undefined ? 'Speed: ' + (vehicle.speedMps / MPH_TO_MPS).toFixed(1) + ' mph' : undefined,
            'Reported: ' + reported.toISOString()
        ].filter(Boolean).join('\n');

        return {
            id: uid,
            type: 'Feature',
            properties: {
                callsign: callsign(agency, vehicle),
                type: COT_TYPE,
                how: 'm-g',
                time: reported.toISOString(),
                start: reported.toISOString(),
                stale: stale.toISOString(),
                course: vehicle.bearing,
                speed: vehicle.speedMps,
                remarks,
                metadata: {
                    agency: agency.id,
                    agency_name: agency.name,
                    protocol: agency.protocol,
                    vehicle: vehicle.vehicleId,
                    label: vehicle.label,
                    route: vehicle.routeId,
                    trip: vehicle.tripId,
                    stop: vehicle.stopId,
                    destination: vehicle.destination,
                    occupancy: vehicle.occupancy,
                    reported: reported.toISOString()
                }
            },
            geometry: {
                type: 'Point',
                coordinates: [vehicle.lon, vehicle.lat]
            }
        };
    }
}

await local(await Task.init(import.meta.url), import.meta.url);
export async function handler(event: Event = {}): Promise<void> {
    await internal(new Task(import.meta.url), event);
}
