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
}

export interface Subscription {
    lines: number[]
    /** Hora local del día, `07:00` o `07:00:00`, en la zona `zone`. */
    startTime: string
    endTime: string
    /** Zona horaria de la franja, p. ej. `Europe/Madrid`. */
    zone: string
    daysOfTheWeek: Day[]
    expiration: string
}

export interface UserDetails {
    email: string
    /** Solo las cuentas con el correo confirmado reciben avisos. Si no llega, la cuenta se da por confirmada. */
    emailConfirmed?: boolean
    /** El correo nuevo que espera confirmación, si lo hay. */
    pendingEmail?: string | null
    alertSubscriptions: Subscription[]
    // Compatibilidad temporal con el backend actual.
    roles?: Role[]
}

export interface UpdateUser {
    email?: string
    password?: string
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

export interface Filters {
    text: string
    map: string
    /** Identificadores externos de las líneas elegidas; vacío significa todas. */
    line: string[]
    severity: string
    cause: string
    from: string
    to: string
}

export const emptyFilters: Filters = {
    text: '',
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
    /** Seis dígitos hexadecimales en mayúsculas, sin `#`. */
    color: string
    textColor: string
    /** Si la línea tiene trazado real en `/geometry`. */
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
    /** Los límites que enmarcan el mapa, si el proveedor los conoce. */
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

/** El rectángulo que enmarca un mapa, en grados; cada borde lleva su nombre para no confundir las esquinas. */
export interface MapBounds {
    south: number
    west: number
    north: number
    east: number
}

/** Un trazado: pares `[longitud, latitud]`, como en GeoJSON. */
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

/** Las líneas de un mapa que tienen trazado, como GeoJSON. */
export interface LineFeatureCollection {
    type: 'FeatureCollection'
    features: LineFeature[]
}
