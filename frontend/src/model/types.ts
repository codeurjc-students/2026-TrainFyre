import type { causeLabels, dayLabels, severityLabels } from './labels'

export type Severity = keyof typeof severityLabels
export type Cause = keyof typeof causeLabels
export type Day = keyof typeof dayLabels
export type Role = 'USER' | 'ADMIN'

export interface IncidenceDetails {
    affectedNetwork: {
        provider: string
        mapExternalId: string
        lineExternalIds: string[]
    }
    occurrence: {
        timestamp: string
        duration: string
    }
    description: {
        name: string
        summary: string
    }
    classification: {
        severity: Severity
        cause: Cause
    }
}

export interface Created {
    id: string
}

export interface Incidence extends IncidenceDetails {
    id: string
    occurrence: IncidenceDetails['occurrence'] & {
        /** Nobody has said when it ends: the duration is a calculation of the backend that moves while it goes on. */
        openEnded?: boolean
    }
}

export interface Subscription {
    lines: number[]
    /** Local time of day, `07:00` or `07:00:00`, in the zone `zone`. */
    startTime: string
    endTime: string
    /** Time zone of the window, e.g. `Europe/Madrid`. */
    zone: string
    daysOfTheWeek: Day[]
    expiration: string
}

export interface UserDetails {
    email: string
    /** Only the accounts with a confirmed email receive alerts. If it does not arrive, the account is taken as confirmed. */
    emailConfirmed?: boolean
    /** The new email that is waiting for confirmation, if any. */
    pendingEmail?: string | null
    alertSubscriptions: Subscription[]
    // Temporary compatibility with the current backend.
    roles?: Role[]
}

export interface UpdateUser {
    email?: string
    password?: string
    /** The one the account has now: without it neither the email nor the password can be changed. */
    currentPassword?: string
    alertSubscriptionListToAdd?: Subscription[]
    alertSubscriptionListToDelete?: Subscription[]
}

export interface TokenResponse {
    accessToken: string
    tokenType: string
    expiresIn: number
}

export interface Page<T> {
    content: T[]
    page: number
    size: number
    totalElements: number
}

/** Which incidences are asked to the server: the ones of a map, the ones that are current now, or both. */
export interface IncidenceScope {
    readonly provider?: string
    readonly mapExternalId?: string
    readonly current?: true
}

export interface Filters {
    text: string
    /** The source of the map: two providers can use the same external identifier. */
    provider: string
    map: string
    /** External identifiers of the chosen lines; empty means all of them. */
    line: string[]
    severity: string
    cause: string
    from: string
    to: string
}

export const emptyFilters: Filters = {
    text: '',
    provider: '',
    map: '',
    line: [],
    severity: '',
    cause: '',
    from: '',
    to: '',
}

export type LineType = 'TRAM' | 'METRO' | 'RAIL' | 'BUS' | 'FERRY' | 'OTHER'

export interface NetworkLine {
    id: number
    externalId: string
    shortName: string
    longName: string
    type: LineType
    /** Six hexadecimal digits in uppercase, without `#`. */
    color: string
    textColor: string
    /** Whether the line has a real path in `/geometry`. */
    hasGeometry?: boolean
}

export interface TransportMapSummary {
    id: string
    provider: string
    externalId: string
    name: string
    timezone: string
    country: string
    website: string | null
    lastUpdatedAt: string
    /** The bounds that frame the map, if the provider knows them. */
    bounds?: MapBounds | null
}

export interface TransportMap extends TransportMapSummary {
    lines: NetworkLine[]
}

export interface Slice<T> {
    content: T[]
    page: number
    hasNext: boolean
}

/** The rectangle that frames a map, in degrees; each edge has its name so that the corners are not confused. */
export interface MapBounds {
    south: number
    west: number
    north: number
    east: number
}

/** A path: `[longitude, latitude]` pairs, as in GeoJSON. */
export type GeoPath = [number, number][]

export interface LineFeatureProperties {
    lineId: number
    externalId: string
    shortName: string
    longName: string
    type: LineType
    color: string
    textColor: string
}

export interface LineFeature {
    type: 'Feature'
    id: number
    properties: LineFeatureProperties
    geometry: { type: 'MultiLineString'; coordinates: GeoPath[] }
}

/** The lines of a map that have geometry, as GeoJSON. */
export interface LineFeatureCollection {
    type: 'FeatureCollection'
    features: LineFeature[]
}

export interface MapStop {
    externalId: string
    /** The station it belongs to, if it is one of its platforms. */
    stationExternalId?: string | null
    name: string
    latitude: number
    longitude: number
}

/** The stops of a line in one direction, in order. */
export interface StopSequence {
    /** What the vehicles announce, if the provider says it. */
    headsign?: string | null
    stopExternalIds: string[]
}

export interface LineStops {
    lineId: number
    externalId: string
    stopSequences: StopSequence[]
    /** Every stop of the line, also the ones where only some trips stop, which are in no sequence. */
    stopExternalIds: string[]
}

/** What a vehicle does with its current stop: goes to it from far, is about to arrive or is in it. */
export type VehicleStatus = 'IN_TRANSIT' | 'ARRIVING' | 'STOPPED'

/** A trip of a line whose vehicle is on its way now. What the provider does not say is `null`. */
export interface RunningTrip {
    tripExternalId: string
    /** All its stops, in order. */
    stopExternalIds: string[]
    /** The place in `stopExternalIds` of the stop where it is, or the one it goes to. */
    currentStop?: number | null
    status: VehicleStatus
    latitude?: number | null
    longitude?: number | null
    platform?: string | null
    /** Negative if it is early. */
    delaySeconds?: number | null
    seenAt: string
}

/** How sure a departure is: its vehicle is being seen, only the timetable says it, nobody has seen it and they should, or it is cancelled. */
export type DepartureStatus = 'EXPECTED' | 'SCHEDULED' | 'UNCONFIRMED' | 'CANCELLED'

/** When a trip leaves a stop. */
export interface Departure {
    tripExternalId: string
    /** All its stops, in order. */
    stopExternalIds: string[]
    /** The place in `stopExternalIds` of the stop that it leaves. */
    stop: number
    plannedAt: string
    /** Never before `plannedAt`. */
    expectedAt: string
    status: DepartureStatus
}

/** The stops of a map and the ones of each of its lines. */
export interface MapStops {
    stops: MapStop[]
    lines: LineStops[]
}
