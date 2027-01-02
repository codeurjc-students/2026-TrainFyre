import { dayInWords, periodEndOf, shiftPeriod, topCause } from './statistics'

import type { Granularity, Statistic, TopCause } from './statistics'
import type { Cause } from './types'

/** How a day went. A day without a statistic is `unknown`, which is not the same as a day without incidences. */
export interface DayMark {
    readonly date: string
    readonly state: 'incidences' | 'quiet' | 'unknown'
}

/** What happened in a period, seen day by day. */
export interface PeriodDays {
    readonly marks: readonly DayMark[]
    /** How many days had some incidence, which could have started before. */
    readonly affected: number
    /** How many days have a statistic. */
    readonly known: number
    readonly incidences: number
    readonly affectedSeconds: number
    readonly cause?: TopCause
    /** Which days there is data of, in a sentence, if some are missing. */
    readonly missing?: string
}

function datesOf(granularity: Granularity, start: string): string[] {
    const end = periodEndOf(granularity, start)
    const dates: string[] = []

    for (let date = start; date <= end; date = shiftPeriod('DAY', date, 1)) dates.push(date)

    return dates
}

function missingText(dates: readonly string[], known: readonly string[]): string | undefined {
    const [first, last] = [known[0], known.at(-1)]

    if (!first || !last || known.length === dates.length) return undefined

    const [from, to] = [first, last].map(date => dayInWords(date, false))
    const [late, early] = [first !== dates[0], last !== dates.at(-1)]

    if (late && early) return first === last ? `Solo hay datos del ${from}.` : `Solo hay datos del ${from} al ${to}.`
    if (late) return `Solo hay datos desde el ${from}.`
    if (early) return `Solo hay datos hasta el ${to}.`

    const count = dates.length - known.length

    return count === 1 ? 'Faltan los datos de 1 día.' : `Faltan los datos de ${count} días.`
}

function addCauses(statistics: readonly Statistic[]): Record<Cause, number> {
    const sum = {} as Record<Cause, number>

    for (const { metrics } of statistics) {
        for (const [cause, count] of Object.entries(metrics.countByCause) as [Cause, number][]) sum[cause] = (sum[cause] ?? 0) + count
    }

    return sum
}

/** Puts together the statistics of the days of a period. They are added up as the system does for a month. */
export function periodDays(granularity: Granularity, start: string, statistics: readonly Statistic[]): PeriodDays {
    const byDate = new Map(statistics.map(statistic => [statistic.periodStart, statistic.metrics]))
    const dates = datesOf(granularity, start)
    const marks = dates.map((date): DayMark => {
        const metrics = byDate.get(date)

        if (!metrics) return { date, state: 'unknown' }

        return { date, state: metrics.incidenceCount > 0 ? 'incidences' : 'quiet' }
    })

    return {
        marks,
        affected: marks.filter(({ state }) => state === 'incidences').length,
        known: byDate.size,
        incidences: statistics.reduce((sum, { metrics }) => sum + metrics.incidenceCount, 0),
        affectedSeconds: statistics.reduce((sum, { metrics }) => sum + metrics.affectedSeconds, 0),
        cause: topCause(addCauses(statistics)),
        missing: missingText(dates, dates.filter(date => byDate.has(date))),
    }
}

/** «7 de 31 días con incidencias». */
export function periodDaysLabel({ affected, known }: Pick<PeriodDays, 'affected' | 'known'>): string {
    if (affected === 0) return 'Ningún día con incidencias'

    return `${affected} de ${known} ${known === 1 ? 'día' : 'días'} con incidencias`
}
