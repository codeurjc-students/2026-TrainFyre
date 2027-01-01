import { localInput, stripZone } from './datetime'
import { incidenceEnd, incidenceZone } from './network'
import { percentText, WHOLE_PERCENT } from './punctuality'
import { formatSeconds } from './statistics'

import type { NetworkDescription } from './network'
import type { Incidence, TransportMap } from './types'

const DAY_MS = 86_400_000
const MS_PER_SECOND = 1000

/** «92 %», rounded down so that almost everything is not said to be everything. */
function shareText(part: number, whole: number): string {
    const percent = Math.floor((part * WHOLE_PERCENT) / whole)

    return percent === 0 ? `Menos del ${percentText(1)}` : percentText(percent)
}

/** How much of its map an incidence affects: «92 %: 219 de sus 238 líneas». Nothing if the map or the lines are not known. */
export function mapShare({ map, lines }: NetworkDescription): string | undefined {
    const affected = lines.filter(({ line }) => line).length

    if (!map || affected === 0) return undefined

    const total = map.lines.length
    const count = total === 1 ? 'su única línea' : `${affected} de sus ${total} líneas`

    return `${shareText(affected, total)}: ${count}`
}

/**
 * How much of today, in the clocks of its place, an incidence takes: «36 %: 8 h 45 min de hoy». Nothing if it does not
 * touch today, if it has no duration or if nobody has said when it ends.
 */
export function dayShare(incidence: Incidence, map: TransportMap | undefined, now = new Date()): string | undefined {
    const { timestamp, duration, openEnded } = incidence.occurrence
    const end = incidenceEnd(incidence)

    if (duration === 'PT0S' || (openEnded && end > now)) return undefined

    const zone = incidenceZone(incidence, map)
    /** What its clocks show, as if it were UTC: there, a day always starts at a multiple of its length. */
    const onClock = (date: Date) => Date.parse(`${localInput(date.toISOString(), zone)}Z`)
    const midnight = Math.floor(onClock(now) / DAY_MS) * DAY_MS
    const from = Math.max(onClock(new Date(stripZone(timestamp))), midnight)
    const to = Math.min(onClock(end), midnight + DAY_MS)

    return to > from ? `${shareText(to - from, DAY_MS)}: ${formatSeconds((to - from) / MS_PER_SECOND)} de hoy` : undefined
}
