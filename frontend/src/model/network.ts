import { dayPhrase, durationSeconds, endLabel, stripZone, timeLabel } from './datetime'

import type {
    Incidence,
    IncidenceDetails,
    NetworkLine,
    Severity,
    Subscription,
    TransportMap,
} from './types'

const MS_PER_SECOND = 1000
/** Un aviso instantáneo (duración 0) se considera vigente durante este tiempo. */
export const INSTANT_WINDOW_HOURS = 6
const MS_PER_HOUR = 3_600_000

/** De más a menos grave. */
export const severityOrder: readonly Severity[] = ['CRITICAL', 'HIGH', 'MODERATE', 'LOW', 'INFORMATIONAL']

export function severityRank(severity: Severity): number {
    return severityOrder.length - severityOrder.indexOf(severity)
}

/** Momento en que termina la incidencia; los avisos instantáneos usan una ventana fija. */
export function incidenceEnd(incidence: Incidence): Date {
    const start = new Date(stripZone(incidence.occurrence.timestamp)).getTime()
    const seconds = durationSeconds(incidence.occurrence.duration)
    const length = seconds === 0 ? INSTANT_WINDOW_HOURS * MS_PER_HOUR : seconds * MS_PER_SECOND

    return new Date(start + length)
}

export function isActive(incidence: Incidence, now: Date): boolean {
    const start = new Date(stripZone(incidence.occurrence.timestamp))

    return start <= now && now < incidenceEnd(incidence)
}

export interface LineStatus {
    line: NetworkLine
    map: TransportMap
    /** Gravedad de la incidencia vigente más grave; `undefined` si la línea va bien. */
    severity?: Severity
    incidence?: Incidence
    until?: Date
}

function affects(incidence: Incidence, map: TransportMap, line: NetworkLine): boolean {
    const { provider, mapExternalId, lineExternalIds } = incidence.affectedNetwork

    return provider === map.provider
        && mapExternalId === map.externalId
        && lineExternalIds.includes(line.externalId)
}

/** Elige la incidencia más grave y, a igual gravedad, la que termina más tarde. */
function worst(candidates: Incidence[]): Incidence | undefined {
    return candidates.reduce<Incidence | undefined>((best, current) => {
        if (!best) return current

        const byRank = severityRank(current.classification.severity) - severityRank(best.classification.severity)

        if (byRank !== 0) return byRank > 0 ? current : best

        return incidenceEnd(current) > incidenceEnd(best) ? current : best
    }, undefined)
}

export function lineStatuses(map: TransportMap, incidences: Incidence[], now: Date): LineStatus[] {
    const active = incidences.filter(item => isActive(item, now))

    return map.lines.map(line => {
        const incidence = worst(active.filter(item => affects(item, map, line)))

        return incidence
            ? { line, map, incidence, severity: incidence.classification.severity, until: incidenceEnd(incidence) }
            : { line, map }
    })
}

/** Más grave primero y, a igual gravedad, la más reciente. */
export function bySeverityThenRecent(a: Incidence, b: Incidence): number {
    const rank = severityRank(b.classification.severity) - severityRank(a.classification.severity)

    return rank === 0 ? byRecent(a, b) : rank
}

/** La más reciente primero. */
export function byRecent(a: Incidence, b: Incidence): number {
    return new Date(stripZone(b.occurrence.timestamp)).getTime() - new Date(stripZone(a.occurrence.timestamp)).getTime()
}

/** Primero las líneas con incidencia, de más a menos graves; el resto conserva su orden. */
export function bySeverity(statuses: LineStatus[]): LineStatus[] {
    return statuses
        .map((status, index) => ({ status, index }))
        .sort((a, b) => {
            const rank = (a.status.severity ? severityRank(a.status.severity) : 0)
                - (b.status.severity ? severityRank(b.status.severity) : 0)

            return rank === 0 ? a.index - b.index : -rank
        })
        .map(entry => entry.status)
}

/** Identificadores de las líneas que el usuario sigue en alguna suscripción. */
export function subscribedLineIds(subscriptions: Subscription[]): Set<number> {
    return new Set(subscriptions.flatMap(subscription => subscription.lines))
}

export interface NetworkDescription {
    mapName: string
    lines: { externalId: string, label: string, line?: NetworkLine }[]
}

/**
 * Traduce los identificadores externos de una incidencia a nombres legibles con el catálogo.
 * Lo que el catálogo no conoce se muestra con su identificador: nunca se inventa un nombre.
 */
export function describeNetwork(network: IncidenceDetails['affectedNetwork'], maps: TransportMap[]): NetworkDescription {
    const map = maps.find(candidate => candidate.provider === network.provider
        && candidate.externalId === network.mapExternalId)

    return {
        mapName: map?.name ?? `Mapa ${network.mapExternalId}`,
        lines: network.lineExternalIds.map(externalId => {
            const line = map?.lines.find(candidate => candidate.externalId === externalId)

            return { externalId, label: line?.shortName ?? externalId, line }
        }),
    }
}

/** Nombre de la ruta sin el prefijo con el código ("Línea 1: Norte - Sur" → "Norte - Sur"). */
export function routeName(longName: string): string {
    return longName.includes(':') ? longName.slice(longName.indexOf(':') + 1).trim() : longName
}

/**
 * Extremos de una línea a partir de su nombre largo, si tiene la forma
 * "Línea 1: Norte - Sur" o "Norte - Sur". Si no, `undefined`: no se inventa nada.
 */
export function terminals(longName: string): [string, string] | undefined {
    const parts = routeName(longName).split(' - ').map(part => part.trim())

    return parts.length === 2 && parts.every(Boolean) ? [parts[0], parts[1]] : undefined
}

/**
 * El título de una incidencia sin el recuento que el proveedor le pega al final ("Afectadas 3 líneas de EMT.",
 * "Afectada línea 105 de EMT."): lo que dice sobre las líneas lo cuentan las placas, que son lo que de verdad hay.
 */
export function displayName(name: string): string {
    const at = name.toLowerCase().lastIndexOf('afectad')

    if (at < 0 || !COUNT_TAIL.test(name.slice(at).trim())) return name

    return withoutFinalStop(name.slice(0, at)) || name
}

/** Lo que el proveedor añade: «Afectadas 3 líneas de EMT.» o «Afectada línea 105 de EMT.», en una sola frase. */
const COUNT_TAIL = /^afectad[ao]s? (?:\d+ líneas?|líneas? \S+) de [^.]+\.?$/i

/** El texto sin espacios ni puntos al final. */
export function withoutFinalStop(text: string): string {
    let end = text.length

    while (end > 0 && (text[end - 1] === '.' || text[end - 1].trim() === '')) end -= 1

    return text.slice(0, end)
}

/** Una incidencia vigente con todas las líneas de un mapa a las que afecta. */
export interface IncidenceGroup {
    incidence: Incidence
    severity: Severity
    until: Date
    lines: NetworkLine[]
}

/**
 * Las incidencias vigentes que afectan a estas líneas, cada una con sus líneas: una incidencia que toca a 17 líneas
 * es un solo aviso, no diecisiete. Las que comparten título, gravedad y fin son el mismo aviso aunque la API las dé
 * por separado, una por línea. Una línea con varias incidencias va en la que `lineStatuses` eligió como peor.
 * Primero las más graves y, a igual gravedad, las que tocan a más líneas y las que terminan más tarde.
 */
export function incidenceGroups(statuses: readonly LineStatus[]): IncidenceGroup[] {
    const groups = new Map<string, IncidenceGroup>()

    for (const { line, incidence, severity, until } of statuses) {
        if (!incidence || !severity || !until) continue

        // Un mismo aviso puede llegar como una incidencia por línea (EMT lo hace): lleva el mismo título, gravedad y fin.
        const key = `${severity}|${displayName(incidence.description.name)}|${until.getTime()}`
        const group = groups.get(key)

        if (group) group.lines.push(line)
        else groups.set(key, { incidence, severity, until, lines: [line] })
    }

    return [...groups.values()].sort((a, b) => severityRank(b.severity) - severityRank(a.severity) || b.lines.length - a.lines.length || b.until.getTime() - a.until.getTime())
}

/** Las incidencias de una misma gravedad, para presentarlas en bloques que se pueden plegar. */
export interface SeveritySection {
    severity: Severity
    groups: IncidenceGroup[]
}

/** Las incidencias en bloques por gravedad, de la más grave a la menos; los bloques vacíos no existen. */
export function severitySections(groups: readonly IncidenceGroup[]): SeveritySection[] {
    return severityOrder
        .map(severity => ({ severity, groups: groups.filter(group => group.severity === severity) }))
        .filter(section => section.groups.length > 0)
}

/** Cuándo pasa una incidencia respecto a ahora: si aún no ha empezado, hasta cuándo dura o cuándo terminó. */
export function timingLabel(incidence: Incidence, now = new Date()): string {
    const start = new Date(stripZone(incidence.occurrence.timestamp))
    const end = incidenceEnd(incidence)

    if (start > now) return `Empieza ${dayPhrase(start, now)} a las ${timeLabel(start)}`
    if (end <= now) return `Terminó ${dayPhrase(end, now)} a las ${timeLabel(end)}`

    return endLabel(end, now)
}
