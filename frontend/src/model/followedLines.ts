import { isScored, percentText } from './punctuality'
import { vehicleCount, vehicleWord } from './runningTrains'
import { formatSeconds, incidencesText } from './statistics'

import type { Punctuality, PunctualityFigures } from './punctuality'
import type { Statistic } from './statistics'
import type { LineType, NetworkLine, TransportMap } from './types'

/** How a line of the alerts of an account was in a period. */
export interface FollowedLine {
    readonly line: NetworkLine
    readonly map: Pick<TransportMap, 'id' | 'name'>
    readonly figures: PunctualityFigures | undefined
    /** How many incidences it had; nothing if there is no statistic. */
    readonly incidences: number | undefined
}

/** The lines of a map that are among `ids`, each one with what is known of it. */
export function followedLines(map: TransportMap, ids: readonly number[], punctuality: readonly Punctuality[], statistics: readonly Statistic[]): FollowedLine[] {
    return map.lines.filter(({ id }) => ids.includes(id)).map(line => ({
        line,
        map,
        figures: punctuality.find(({ lineId }) => lineId === line.id)?.whole,
        incidences: statistics.find(({ lineId }) => lineId === line.id)?.metrics.incidenceCount,
    }))
}

/** From the lowest score to the highest; the ones without a score go last. */
export function leastReliableFirst(lines: readonly FollowedLine[]): FollowedLine[] {
    const score = ({ figures }: FollowedLine) => figures?.reliability ?? Infinity

    return [...lines].sort((first, second) => (score(first) === score(second) ? 0 : score(first) - score(second)))
}

/** Why it has its score, or why it has none. */
function scoreReasons(figures: PunctualityFigures | undefined, type: LineType): string[] {
    if (!figures?.known) return [`Sin nota: no se sabe cómo llegan sus ${vehicleWord(0, type)}`]
    if (!isScored(figures)) return [`Sin nota: solo se sabe cómo llegaron ${figures.known} de ${vehicleCount(figures.trips, type)}`]

    return [
        `${percentText(figures.onTimePercentage)} a tiempo`,
        ...(figures.meanLatenessSeconds === null ? [] : [`${formatSeconds(figures.meanLatenessSeconds)} de retraso medio`]),
        ...(figures.cancelled ? [`${figures.cancelled} ${figures.cancelled === 1 ? 'cancelado' : 'cancelados'}`] : []),
    ]
}

/** «54 % a tiempo · 10 min de retraso medio · 2 cancelados · 3 incidencias». */
export function weekText({ line, figures, incidences }: FollowedLine): string {
    return [...scoreReasons(figures, line.type), ...(incidences === undefined ? [] : [incidencesText(incidences)])].join(' · ')
}
