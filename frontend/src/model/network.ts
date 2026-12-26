import { dayPhrase, daysSince, displayDate, durationLabel, durationSeconds, endLabel, isKnownZone, stripZone, timeLabel, zoneNote } from './datetime'

import type {
    Incidence,
    IncidenceDetails,
    NetworkLine,
    Severity,
    Subscription,
    TransportMap,
} from './types'

const MS_PER_SECOND = 1000
/** An instant notice (duration 0) is considered current during this time. */
export const INSTANT_WINDOW_HOURS = 6
const MS_PER_HOUR = 3_600_000

/** From most to least serious. */
export const severityOrder: readonly Severity[] = ['CRITICAL', 'HIGH', 'MODERATE', 'LOW', 'INFORMATIONAL']

export function severityRank(severity: Severity): number {
    return severityOrder.length - severityOrder.indexOf(severity)
}

/** Moment when the incidence ends; instant notices use a fixed window. */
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
    /** Severity of the most serious current incidence; `undefined` if the line runs well. */
    severity?: Severity
    incidence?: Incidence
    until?: Date
    /** The other current incidences that affect it, from most to least serious. */
    others: Incidence[]
}

function affects(incidence: Incidence, map: TransportMap, line: NetworkLine): boolean {
    const { provider, mapExternalId, lineExternalIds } = incidence.affectedNetwork

    return provider === map.provider
        && mapExternalId === map.externalId
        && lineExternalIds.includes(line.externalId)
}

/** What makes two incidences the same notice: some providers give one per line, or give it twice. */
function noticeKey(incidence: Incidence): string {
    const { description: { name, summary }, classification: { severity } } = incidence

    return [severity, incidenceEnd(incidence).getTime(), displayName(name), summary].join('|')
}

/** The incidences without the repeated notices: the first one of each stays. */
function distinctNotices(incidences: Incidence[]): Incidence[] {
    const seen = new Map<string, Incidence>()

    for (const item of incidences) {
        const key = noticeKey(item)

        if (!seen.has(key)) seen.set(key, item)
    }

    return [...seen.values()]
}

/** The most serious first; with the same severity, the one that ends later and, if they end together, the most recent. */
function byImportance(a: Incidence, b: Incidence): number {
    return severityRank(b.classification.severity) - severityRank(a.classification.severity)
        || incidenceEnd(b).getTime() - incidenceEnd(a).getTime()
        || byRecent(a, b)
}

export function lineStatuses(map: TransportMap, incidences: Incidence[], now: Date): LineStatus[] {
    const active = incidences.filter(item => isActive(item, now)).sort(byImportance)

    return map.lines.map(line => {
        const [incidence, ...others] = distinctNotices(active.filter(item => affects(item, map, line)))

        return incidence
            ? { line, map, incidence, severity: incidence.classification.severity, until: incidenceEnd(incidence), others }
            : { line, map, others }
    })
}

/** Most serious first and, with the same severity, the most recent one. */
export function bySeverityThenRecent(a: Incidence, b: Incidence): number {
    const rank = severityRank(b.classification.severity) - severityRank(a.classification.severity)

    return rank === 0 ? byRecent(a, b) : rank
}

/** The most recent first. */
export function byRecent(a: Incidence, b: Incidence): number {
    return new Date(stripZone(b.occurrence.timestamp)).getTime() - new Date(stripZone(a.occurrence.timestamp)).getTime()
}

/** First the lines with incidences, from most to least serious; the rest keep their order. */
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

/** Identifiers of the lines that the user follows in some subscription. */
export function subscribedLineIds(subscriptions: Subscription[]): Set<number> {
    return new Set(subscriptions.flatMap(subscription => subscription.lines))
}

export interface NetworkDescription {
    /** The map, if the catalogue has it. */
    map?: TransportMap
    mapName: string
    lines: { externalId: string, label: string, line?: NetworkLine }[]
}

/**
 * Translates the external identifiers of an incidence to readable names with the catalogue. What the catalogue does
 * not know is shown with its identifier: a name is never made up. The lines go in the order of the map, as in the home
 * page, whatever the one of the provider is.
 */
export function describeNetwork(network: IncidenceDetails['affectedNetwork'], maps: TransportMap[]): NetworkDescription {
    const map = maps.find(candidate => candidate.provider === network.provider
        && candidate.externalId === network.mapExternalId)

    const affected = new Set(network.lineExternalIds)
    const known = (map?.lines ?? []).filter(line => affected.has(line.externalId))

    for (const { externalId } of known) affected.delete(externalId)

    return {
        map,
        mapName: map?.name ?? `Mapa ${network.mapExternalId}`,
        lines: [
            ...known.map(line => ({ externalId: line.externalId, label: line.shortName, line })),
            ...[...affected].map(externalId => ({ externalId, label: externalId })),
        ],
    }
}

/** The most lines that a summary names. */
const NAMED_LINES = 8

/** The lines in one sentence: a notice can affect a whole network of buses, so only the first ones are named. */
export function linesLabel(labels: readonly string[]): string {
    const named = `${labels.length === 1 ? 'Línea' : 'Líneas'} ${labels.slice(0, NAMED_LINES).join(', ')}`

    return labels.length > NAMED_LINES ? `${named} y ${labels.length - NAMED_LINES} más` : named
}

/** Name of the route without the prefix with the code ("Línea 1: Norte - Sur" → "Norte - Sur"). */
export function routeName(longName: string): string {
    return longName.includes(':') ? longName.slice(longName.indexOf(':') + 1).trim() : longName
}

/**
 * Ends of a line from its long name, if it has the form "Línea 1: Norte - Sur" or "Norte - Sur". If not, `undefined`:
 * nothing is made up.
 */
export function terminals(longName: string): [string, string] | undefined {
    const parts = routeName(longName).split(' - ').map(part => part.trim())

    return parts.length === 2 && parts.every(Boolean) ? [parts[0], parts[1]] : undefined
}

/**
 * The title of an incidence without the count that the provider adds at the end ("Afectadas 3 líneas de EMT.",
 * "Afectada línea 105 de EMT."): what it says about the lines is told by the plates, which are what there really is.
 */
export function displayName(name: string): string {
    const at = name.toLowerCase().lastIndexOf('afectad')

    if (at < 0 || !COUNT_TAIL.test(name.slice(at).trim())) return name

    return withoutFinalStop(name.slice(0, at)) || name
}

/** What the provider adds: «Afectadas 3 líneas de EMT.» or «Afectada línea 105 de EMT.», in a single sentence. */
const COUNT_TAIL = /^afectad[ao]s? (?:todas las líneas|\d+ líneas?|líneas? \S+) de [^.]+\.?$/i

/** The text without spaces or periods at the end. */
export function withoutFinalStop(text: string): string {
    let end = text.length

    while (end > 0 && (text[end - 1] === '.' || text[end - 1].trim() === '')) end -= 1

    return text.slice(0, end)
}

/** A current incidence with every line of a map that it affects. */
export interface IncidenceGroup {
    incidence: Incidence
    severity: Severity
    until: Date
    lines: NetworkLine[]
    map: TransportMap
    /** The other current incidences that affect any of its lines, from most to least serious. */
    others: Incidence[]
}

/**
 * The current incidences that affect these lines, each one with its lines: an incidence that touches 17 lines is a
 * single notice, not seventeen. The ones that say the same are the same notice even if the API gives them separately,
 * one per line. A line with several incidences goes in the one that `lineStatuses` chose as the worst, which keeps the
 * others. First the most serious ones and, with the same severity, the ones that touch more lines and the ones that end
 * later.
 */
export function incidenceGroups(statuses: readonly LineStatus[]): IncidenceGroup[] {
    const groups = new Map<string, IncidenceGroup>()

    for (const { line, map, incidence, severity, until, others } of statuses) {
        if (!incidence || !severity || !until) continue

        const key = noticeKey(incidence)
        const group = groups.get(key)

        if (group) {
            group.lines.push(line)
            group.others = distinctNotices([...group.others, ...others].sort(byImportance))
        } else {
            groups.set(key, { incidence, severity, until, lines: [line], map, others })
        }
    }

    return [...groups.values()].sort((a, b) => severityRank(b.severity) - severityRank(a.severity) || b.lines.length - a.lines.length || b.until.getTime() - a.until.getTime())
}

/** How many different notices there are, with the ones that go folded inside others. */
export function noticeCount(groups: readonly IncidenceGroup[]): number {
    return distinctNotices(groups.flatMap(group => [group.incidence, ...group.others])).length
}

/** The incidences of the same severity, to present them in blocks that can be folded. */
export interface SeveritySection {
    severity: Severity
    groups: IncidenceGroup[]
}

/** The incidences in blocks by severity, from the most to the least serious; empty blocks do not exist. */
export function severitySections(groups: readonly IncidenceGroup[]): SeveritySection[] {
    return severityOrder
        .map(severity => ({ severity, groups: groups.filter(group => group.severity === severity) }))
        .filter(section => section.groups.length > 0)
}

/** The same words as the alert emails. */
const UNKNOWN_END = 'Sin fecha de fin prevista'

/** The offset at the end of a date, `+01:00`. */
const OFFSET = /[+-]\d{2}:\d{2}$/

/**
 * The zone whose clocks tell the times of an incidence: the one of its map. Without the map, the offset with which its
 * start was stored; `undefined` if it does not say it either.
 */
export function incidenceZone(incidence: Incidence, map: Pick<TransportMap, 'timezone'> | undefined): string | undefined {
    return [map?.timezone, OFFSET.exec(stripZone(incidence.occurrence.timestamp))?.[0]].find(zone => isKnownZone(zone))
}

/** The day and the hour an incidence starts, in the clocks of its place, saying so if the ones of the device differ. */
export function startLabel(incidence: Incidence, map: TransportMap | undefined): string {
    const { timestamp } = incidence.occurrence
    const zone = incidenceZone(incidence, map)

    return displayDate(timestamp, zone) + zoneNote(new Date(stripZone(timestamp)), zone)
}

/** The day and the hour an incidence ends, with the same clocks, or that nobody has said it. */
export function untilLabel(incidence: Incidence, map: TransportMap | undefined, now = new Date()): string {
    const { duration, openEnded } = incidence.occurrence
    const end = incidenceEnd(incidence)

    if (duration === 'PT0S' || (openEnded && end > now)) return UNKNOWN_END

    const zone = incidenceZone(incidence, map)

    return displayDate(end.toISOString(), zone) + zoneNote(end, zone)
}

/**
 * When an incidence happens relative to now: whether it has not started yet, until when it lasts, if someone has said
 * it, or when it ended. The times are the ones of its place, saying so if the clocks of the device differ.
 */
export function timingLabel(incidence: Incidence, map: TransportMap | undefined, now = new Date()): string {
    const zone = incidenceZone(incidence, map)
    const start = new Date(stripZone(incidence.occurrence.timestamp))
    const end = incidenceEnd(incidence)
    const at = (date: Date) => `${dayPhrase(date, now, zone)} a las ${timeLabel(date, zone)}${zoneNote(date, zone)}`

    if (start > now) return `Empieza ${at(start)}`
    if (end <= now) return `Terminó ${at(end)}`

    return incidence.occurrence.openEnded ? UNKNOWN_END : endLabel(end, now, zone) + zoneNote(end, zone)
}

/**
 * How long an incidence lasts. While nobody has announced the end of one that is not over, the calculated duration is
 * not shown: it is said how long it has been going on, which is what is known.
 */
export function elapsedLabel(incidence: Incidence, map: TransportMap | undefined, now = new Date()): string {
    const { timestamp, duration, openEnded } = incidence.occurrence
    const start = new Date(stripZone(timestamp))

    if (!openEnded || incidenceEnd(incidence) <= now) return durationLabel(duration)
    if (start > now) return UNKNOWN_END

    const days = daysSince(start, now, incidenceZone(incidence, map))

    if (days === 0) return 'En curso desde hoy'

    return days === 1 ? 'En curso desde ayer' : `En curso desde hace ${days} días`
}
