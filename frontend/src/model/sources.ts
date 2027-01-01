import { ageLabel, dayPhrase, daysSince, timeLabel } from './datetime'

export type SourceKind = 'ALERTS' | 'TIMETABLE' | 'VEHICLE_POSITIONS' | 'TRIP_UPDATES'
export type SourceError = 'UNREACHABLE' | 'INVALID' | 'INCOMPLETE'

/** Something that a provider publishes, with its last correct reading and its last error. What has not happened is `null`. */
export interface SourceStatus {
    readonly provider: string
    readonly kind: SourceKind
    readonly lastReadAt: string | null
    readonly lastErrorAt: string | null
    readonly lastError: SourceError | null
    /** The last day of its timetable. */
    readonly validUntil: string | null
}

export type SourceState = 'OK' | 'REVIEW' | 'FAILING'

/** What is said of a source. */
export interface SourceRow {
    readonly kind: SourceKind
    readonly name: string
    readonly content: string
    readonly state: SourceState
    readonly age: string
    /** Why it is not up to date, or empty if it is. */
    readonly reason: string
    readonly note: string
}

type Verdict = Pick<SourceRow, 'state' | 'reason' | 'note'>

export interface SourceGroup {
    readonly provider: string
    readonly name: string
    readonly rows: readonly SourceRow[]
}

const MINUTE = 60_000
const HOUR = 60 * MINUTE

/** How long a source can go without a correct reading: after 5 minutes a train is no longer shown, and the timetables are read every 12 hours. */
const LIVE_LIMIT = 5 * MINUTE
const TIMETABLE_LIMIT = 25 * HOUR

/** The trips are stored a week ahead, so with less than that some days begin to be missing. */
const DAYS_AHEAD = 7

const SEVERITY: Record<SourceState, number> = { FAILING: 0, REVIEW: 1, OK: 2 }

const PROVIDERS: Record<string, string> = {
    renfe: 'Renfe Cercanías',
    'emt-madrid': 'EMT Madrid',
    'metro-madrid': 'Metro de Madrid',
}

const KINDS: Record<SourceKind, { readonly name: string, readonly content: string }> = {
    ALERTS: { name: 'Incidencias', content: 'Lo que avisa el proveedor' },
    TIMETABLE: { name: 'Mapas y horarios', content: 'Líneas, paradas y viajes previstos' },
    VEHICLE_POSITIONS: { name: 'Posiciones', content: 'Dónde está cada vehículo' },
    TRIP_UPDATES: { name: 'Previsiones', content: 'A qué hora llegará cada vehículo' },
}

const FAILURES: Record<SourceError, string> = {
    UNREACHABLE: 'El proveedor no responde.',
    INVALID: 'Lo que envía no se puede leer.',
    INCOMPLETE: 'Llega incompleto.',
}

const moment = (instant: string, now: Date) => `${dayPhrase(new Date(instant), now)} a las ${timeLabel(new Date(instant))}`

/** Why the last reading did not go well, or nothing if it did. */
function lastFailure({ lastReadAt, lastErrorAt, lastError }: SourceStatus): SourceError | null {
    return lastErrorAt && (!lastReadAt || new Date(lastErrorAt) > new Date(lastReadAt)) ? lastError : null
}

/** What a timetable says of its last day: it is a problem if it has passed or is less than a week away. */
function validity(validUntil: string, now: Date): Verdict {
    const lastDay = new Date(`${validUntil}T00:00:00`)
    const passed = daysSince(lastDay, now)
    const day = dayPhrase(lastDay, now)

    if (passed > 0) return { state: 'REVIEW', reason: `Caducó ${day}.`, note: 'El proveedor no ha publicado otro.' }
    if (passed > -DAYS_AHEAD) return { state: 'REVIEW', reason: `Caduca ${day}.`, note: '' }

    return { state: 'OK', reason: '', note: `Vale hasta ${day}.` }
}

function verdictOf(status: SourceStatus, failure: SourceError | null, expired: boolean, now: Date): Verdict {
    const { lastErrorAt, validUntil } = status
    const failedAt = lastErrorAt ? moment(lastErrorAt, now) : ''

    if (expired) {
        return failure
            ? { state: 'FAILING', reason: FAILURES[failure], note: `Último intento: ${failedAt}.` }
            : { state: 'FAILING', reason: 'No llegan datos nuevos.', note: '' }
    }
    if (failure === 'INCOMPLETE') return { state: 'REVIEW', reason: FAILURES.INCOMPLETE, note: 'Se usan solo los días completos.' }
    if (validUntil) return validity(validUntil, now)

    return { state: 'OK', reason: '', note: failedAt && `Último fallo: ${failedAt}.` }
}

function rowOf(status: SourceStatus, now: Date): SourceRow {
    const failure = lastFailure(status)
    /** An incomplete timetable has been read too: its complete days are used. */
    const readAt = failure === 'INCOMPLETE' ? status.lastErrorAt : status.lastReadAt
    const age = readAt ? now.getTime() - new Date(readAt).getTime() : Infinity
    const limit = status.kind === 'TIMETABLE' ? TIMETABLE_LIMIT : LIVE_LIMIT

    return {
        kind: status.kind,
        ...KINDS[status.kind],
        age: readAt ? `Leída ${ageLabel(age)}` : 'Nunca se ha leído bien',
        ...verdictOf(status, failure, age > limit, now),
    }
}

/** The sources of each provider as they were at `now`, with what needs attention first. */
export function sourceGroups(statuses: readonly SourceStatus[], now: Date): SourceGroup[] {
    const groups = [...new Set(statuses.map(status => status.provider))].map(provider => ({
        provider,
        name: PROVIDERS[provider] ?? provider,
        rows: statuses.filter(status => status.provider === provider)
            .map(status => rowOf(status, now))
            .sort((one, other) => SEVERITY[one.state] - SEVERITY[other.state]),
    }))

    return groups.sort((one, other) => SEVERITY[one.rows[0].state] - SEVERITY[other.rows[0].state])
}

/** How all of them are, in a sentence. */
export function sourcesHeadline(groups: readonly SourceGroup[]): string {
    const states = groups.flatMap(group => group.rows.map(row => row.state))
    const failing = states.filter(state => state === 'FAILING').length
    const review = states.filter(state => state === 'REVIEW').length

    if (!failing) return review ? `${review} de ${states.length} fuentes por revisar` : 'Todas las fuentes están al día'

    const failure = failing === 1 ? 'Falla 1 fuente' : `Fallan ${failing} fuentes`

    if (!review) return failure

    const others = review === 1 ? 'otra' : `otras ${review}`

    return `${failure} y hay ${others} por revisar`
}
