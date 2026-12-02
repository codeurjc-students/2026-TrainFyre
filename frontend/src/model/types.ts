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
    startTime: string
    endTime: string
    daysOfTheWeek: Day[]
    expiration: string
}

export interface UserDetails {
    username: string
    alertSubscriptions: Subscription[]
    // Compatibilidad temporal con el backend actual.
    roles?: Role[]
}

export interface UpdateUser {
    username?: string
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
}

export interface TransportMap extends TransportMapSummary {
    lines: NetworkLine[]
}

export interface Slice<T> {
    content: T[]
    page: number
    hasNext: boolean
}
