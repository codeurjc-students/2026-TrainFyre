import { durationSeconds } from './datetime'

import { causeLabels } from './labels'

import type { Cause, Severity } from './types'

export type Granularity = 'DAY' | 'WEEK' | 'MONTH' | 'YEAR'

export const granularities: readonly Granularity[] = ['DAY', 'WEEK', 'MONTH', 'YEAR']

export const granularityLabels: Record<Granularity, string> = {
    DAY: 'Día',
    WEEK: 'Semana',
    MONTH: 'Mes',
    YEAR: 'Año',
}

/** How each period size is named in the address of the pages. */
export const PERIOD_PARAMS: Readonly<Record<Granularity, string>> = { DAY: 'dia', WEEK: 'semana', MONTH: 'mes', YEAR: 'anio' }

export const HOURS_PER_DAY = 24
export const DAYS_PER_WEEK = 7

const SECONDS_PER_MINUTE = 60
const MINUTES_PER_HOUR = 60
/** A short time is rounded to tenths of an hour: six minutes. */
const SHORT_HOUR_STEP = 6
const MS_PER_DAY = 86_400_000
const MONTHS_IN_A_YEAR = 12
/** With fewer incidences than these, a part of the day that stands out is only chance. */
const ENOUGH_INCIDENCES = 5
const ISO_DATE = /^(\d{4})-(\d{2})-(\d{2})$/
const INVALID_STATISTIC = 'La API devolvió una estadística no válida.'

const MONTH_NAMES = [
    'enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio',
    'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre',
] as const

const SHORT_MONTH_NAMES = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'] as const

/** From Monday to Sunday, for the axis of a chart. */
export const WEEKDAY_AXIS = ['lun', 'mar', 'mié', 'jue', 'vie', 'sáb', 'dom'] as const

/** What the API tells of a period, with the durations already in seconds. */
export interface StatisticMetrics {
    readonly incidenceCount: number
    readonly countBySeverity: Readonly<Record<Severity, number>>
    readonly countByCause: Readonly<Record<Cause, number>>
    readonly countByStartHour: readonly number[]
    readonly countByWeekday: readonly number[]
    readonly lastingIncidenceCount: number
    readonly totalSeconds: number
    readonly longestSeconds: number
    readonly affectedSeconds: number
}

export interface Statistic {
    readonly mapId: string
    /** `null` when the statistic is of the whole map. */
    readonly lineId: number | null
    readonly granularity: Granularity
    /** First day of the period, `YYYY-MM-DD`. */
    readonly periodStart: string
    /** Last day of the period, included. */
    readonly periodEnd: string
    readonly metrics: StatisticMetrics
}

/** Which statistic is requested: a map or one of its lines, a period that contains `date`. */
export interface StatisticQuery {
    readonly mapId: string
    readonly lineId?: number
    readonly granularity: Granularity
    readonly date: string
}

/** The address of the page with the statistics of a map or a line in a period, in one of its views. */
export function statisticsAddress({ mapId, lineId, granularity, date }: StatisticQuery, view?: 'fiabilidad' | 'lineas'): string {
    return `/estadisticas?${new URLSearchParams({
        mapa: mapId,
        ...(lineId !== undefined && { linea: String(lineId) }),
        periodo: PERIOD_PARAMS[granularity],
        fecha: date,
        ...(view && { vista: view }),
    })}`
}

/** The days that a map has statistics of, both included, as `YYYY-MM-DD`. */
export interface StatisticRange {
    readonly firstDay: string
    readonly lastDay: string
}

/** The response of the API as it arrives. */
export interface StatisticResponse {
    mapId: string
    lineId: number | null
    granularity: Granularity
    periodStart: string
    periodEnd: string
    metrics: {
        incidenceCount: number
        countBySeverity: Record<Severity, number>
        countByCause: Record<Cause, number>
        countByStartHour: number[]
        countByWeekday: number[]
        lastingIncidenceCount: number
        totalDuration: string
        longestIncidence: string
        affectedTime: string
    }
}

/** Converts the response of the API; it rejects what does not have the expected shape (24 hours, 7 days). */
export function toStatistic(response: StatisticResponse): Statistic {
    const { metrics } = response

    if (
        !response.mapId
        || !granularities.includes(response.granularity)
        || !ISO_DATE.test(response.periodStart)
        || !ISO_DATE.test(response.periodEnd)
        || metrics.countByStartHour.length !== HOURS_PER_DAY
        || metrics.countByWeekday.length !== DAYS_PER_WEEK
    ) {
        throw new Error(INVALID_STATISTIC)
    }

    return {
        mapId: response.mapId,
        lineId: response.lineId,
        granularity: response.granularity,
        periodStart: response.periodStart,
        periodEnd: response.periodEnd,
        metrics: {
            incidenceCount: metrics.incidenceCount,
            countBySeverity: metrics.countBySeverity,
            countByCause: metrics.countByCause,
            countByStartHour: metrics.countByStartHour,
            countByWeekday: metrics.countByWeekday,
            lastingIncidenceCount: metrics.lastingIncidenceCount,
            totalSeconds: durationSeconds(metrics.totalDuration),
            longestSeconds: durationSeconds(metrics.longestIncidence),
            affectedSeconds: durationSeconds(metrics.affectedTime),
        },
    }
}

function parseDate(date: string): Date {
    const match = ISO_DATE.exec(date)

    if (!match) throw new Error(`Fecha no válida: ${date}`)

    return new Date(Date.UTC(Number(match[1]), Number(match[2]) - 1, Number(match[3])))
}

function formatDate(date: Date): string {
    return date.toISOString().slice(0, 10)
}

/** First day of the period of that granularity that contains `date` (weeks start on Monday). */
export function periodStartOf(granularity: Granularity, date: string): string {
    const day = parseDate(date)

    switch (granularity) {
        case 'DAY':
            return date
        case 'WEEK':
            return formatDate(new Date(day.getTime() - ((day.getUTCDay() + DAYS_PER_WEEK - 1) % DAYS_PER_WEEK) * MS_PER_DAY))
        case 'MONTH':
            return formatDate(new Date(Date.UTC(day.getUTCFullYear(), day.getUTCMonth(), 1)))
        case 'YEAR':
            return formatDate(new Date(Date.UTC(day.getUTCFullYear(), 0, 1)))
    }
}

/** The period `steps` periods before (negative) or after (positive) the one that starts at `start`. */
export function shiftPeriod(granularity: Granularity, start: string, steps: number): string {
    const day = parseDate(start)

    switch (granularity) {
        case 'DAY':
            return formatDate(new Date(day.getTime() + steps * MS_PER_DAY))
        case 'WEEK':
            return formatDate(new Date(day.getTime() + steps * DAYS_PER_WEEK * MS_PER_DAY))
        case 'MONTH':
            return formatDate(new Date(Date.UTC(day.getUTCFullYear(), day.getUTCMonth() + steps, 1)))
        case 'YEAR':
            return formatDate(new Date(Date.UTC(day.getUTCFullYear() + steps, 0, 1)))
    }
}

/** Last day, included, of the period that starts at `start`. */
export function periodEndOf(granularity: Granularity, start: string): string {
    return formatDate(new Date(parseDate(shiftPeriod(granularity, start, 1)).getTime() - MS_PER_DAY))
}

/** The day with statistics closest to `day`; the first one if `day` is not a date. */
export function closestDay({ firstDay, lastDay }: StatisticRange, day: string): string {
    if (!ISO_DATE.test(day) || day < firstDay) return firstDay

    return day > lastDay ? lastDay : day
}

/** The most recent period that is over seen from `day`; while none with statistics is, the first one, in progress. */
export function latestPeriod(granularity: Granularity, range: StatisticRange, day: string): string {
    const current = periodStartOf(granularity, closestDay(range, day))
    const latest = isClosed(granularity, current, range.lastDay) ? current : shiftPeriod(granularity, current, -1)
    const first = periodStartOf(granularity, range.firstDay)

    return latest < first ? first : latest
}

/** The `count` periods that end in the one that starts at `start`, from the oldest to the most recent. */
export function periodsUntil(granularity: Granularity, start: string, count: number): string[] {
    return Array.from({ length: count }, (_, index) => shiftPeriod(granularity, start, index - count + 1))
}

/** Whether the period that starts at `start` is over: `lastDay` is the last one with statistics. */
export function isClosed(granularity: Granularity, start: string, lastDay: string): boolean {
    return periodEndOf(granularity, start) <= lastDay
}

export function dayInWords(date: string, withYear = true): string {
    const day = parseDate(date)
    const text = `${day.getUTCDate()} de ${MONTH_NAMES[day.getUTCMonth()]}`

    return withYear ? `${text} de ${day.getUTCFullYear()}` : text
}

/** The first and the last day of a period: «del 21 al 27 de diciembre de 2026», «del 28 de diciembre de 2026 al 3 de enero de 2027». */
function daysInWords(granularity: Granularity, start: string): string {
    const end = periodEndOf(granularity, start)
    const [first, last] = [parseDate(start), parseDate(end)]
    const from = first.getUTCMonth() === last.getUTCMonth()
        ? first.getUTCDate()
        : dayInWords(start, first.getUTCFullYear() !== last.getUTCFullYear())

    return `del ${from} al ${dayInWords(end)}`
}

/** The weekday of a day in three letters: «lun». */
export function weekdayShortLabel(date: string): string {
    return WEEKDAY_AXIS[(parseDate(date).getUTCDay() + DAYS_PER_WEEK - 1) % DAYS_PER_WEEK]
}

/** The days of a period as a text of its own: «Del 1 al 31 de diciembre de 2026». */
export function periodRangeLabel(granularity: Granularity, start: string): string {
    return daysInWords(granularity, start).replace('del', 'Del')
}

/** Today in the clocks of the device, as `2026-03-18`. */
export function isoToday(): string {
    const now = new Date()

    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
}

/** The period in words: «18 de marzo de 2026», «semana del 16 al 22 de marzo de 2026», «marzo de 2026», «2026». */
export function periodLabel(granularity: Granularity, start: string): string {
    const first = parseDate(start)

    switch (granularity) {
        case 'DAY':
            return dayInWords(start)
        case 'WEEK':
            return `semana ${daysInWords(granularity, start)}`
        case 'MONTH':
            return `${MONTH_NAMES[first.getUTCMonth()]} de ${first.getUTCFullYear()}`
        case 'YEAR':
            return String(first.getUTCFullYear())
    }
}

/** The period as a complement of a sentence: «el 18 de marzo de 2026», «la semana del 16 al 22 de marzo de 2026», «marzo de 2026», «2026». */
export function periodReference(granularity: Granularity, start: string): string {
    const label = periodLabel(granularity, start)

    switch (granularity) {
        case 'DAY':
            return `el ${label}`
        case 'WEEK':
            return `la ${label}`
        default:
            return label
    }
}

/** What belongs to the period: «del 18 de marzo de 2026», «de la semana del 16 al 22 de marzo de 2026», «de marzo de 2026». */
export function ofPeriod(granularity: Granularity, start: string): string {
    return `de ${periodReference(granularity, start)}`.replace(/^de el /, 'del ')
}

/** The start of a sentence about the period: «El 18 de marzo de 2026», «En la semana del 16 al 22 de marzo de 2026», «En marzo de 2026», «En 2026». */
export function periodPhrase(granularity: Granularity, start: string): string {
    const label = periodLabel(granularity, start)

    switch (granularity) {
        case 'DAY':
            return `El ${label}`
        case 'WEEK':
            return `En la ${label}`
        default:
            return `En ${label}`
    }
}

/** The period in a few letters, for the axis of a chart: «18 mar», «16 mar», «mar», «2026». */
export function shortPeriodLabel(granularity: Granularity, start: string): string {
    const first = parseDate(start)
    const month = SHORT_MONTH_NAMES[first.getUTCMonth() % MONTHS_IN_A_YEAR]

    switch (granularity) {
        case 'DAY':
        case 'WEEK':
            return `${first.getUTCDate()} ${month}`
        case 'MONTH':
            return first.getUTCMonth() === 0 ? `${month} ${String(first.getUTCFullYear()).slice(2)}` : month
        case 'YEAR':
            return String(first.getUTCFullYear())
    }
}

/** The period as a station stamp has it: «31 DIC 2026», «21–27 DIC», «28 DIC–3 ENE», «DIC 2026» or «2026». */
export function stampPeriod(granularity: Granularity, start: string): string {
    const first = parseDate(start)
    const month = SHORT_MONTH_NAMES[first.getUTCMonth() % MONTHS_IN_A_YEAR]
    const end = shortPeriodLabel('DAY', periodEndOf('WEEK', start))
    const days = end.endsWith(month) ? `${first.getUTCDate()}–${end}` : `${first.getUTCDate()} ${month}–${end}`
    const labels: Record<Granularity, string> = {
        DAY: `${first.getUTCDate()} ${month} ${first.getUTCFullYear()}`,
        WEEK: days,
        MONTH: `${month} ${first.getUTCFullYear()}`,
        YEAR: String(first.getUTCFullYear()),
    }

    return labels[granularity].toUpperCase()
}

/** A duration in seconds as «45 min», «2 h» or «2 h 30 min»; loose seconds are rounded to the minute. */
export function formatSeconds(seconds: number): string {
    const minutes = Math.round(seconds / SECONDS_PER_MINUTE)

    if (minutes <= 0) return seconds > 0 ? 'menos de 1 min' : '0 min'

    const hours = Math.floor(minutes / MINUTES_PER_HOUR)
    const rest = minutes % MINUTES_PER_HOUR

    return [hours ? `${hours} h` : '', rest ? `${rest} min` : ''].filter(Boolean).join(' ')
}

/** A duration in seconds in a few letters, for the axis of a chart: «45 min», «2 h», «25,5 h». */
export function formatSecondsShort(seconds: number): string {
    const minutes = Math.round(seconds / SECONDS_PER_MINUTE)

    if (minutes < MINUTES_PER_HOUR) return `${minutes} min`

    return `${String(Math.round(minutes / SHORT_HOUR_STEP) / (MINUTES_PER_HOUR / SHORT_HOUR_STEP)).replace(".", ",")} h`
}

/** «1 incidencia» or «3 incidencias». */
export function incidencesText(count: number): string {
    return count === 1 ? '1 incidencia' : `${count} incidencias`
}

/** How many lines of a map were affected in a period. */
export interface AffectedLines {
    readonly affected: number
    readonly total: number
}

/** The lines that had incidences that affect the service, out of all of the map. */
export function affectedLines(lines: readonly Statistic[]): AffectedLines {
    return { affected: lines.filter(line => line.metrics.affectedSeconds > 0).length, total: lines.length }
}

/**
 * What happened in a period. A map also has the statistics of its lines: it is measured by how many were affected,
 * because the time with at least one incidence is almost always all of it and says nothing.
 */
export interface PeriodResult {
    readonly statistic: Statistic
    readonly lines?: readonly Statistic[]
}

export interface Change {
    /** How much more (positive) or less (negative) than the period it is compared with. */
    readonly incidences: number
    /** The same, in lines for a map and in seconds for a line. */
    readonly affected: number
}

function affectedOf({ statistic, lines }: PeriodResult): number {
    return lines ? affectedLines(lines).affected : statistic.metrics.affectedSeconds
}

/** The difference between a period and another one, of the same map or line, that it is compared with. */
export function compareResults(current: PeriodResult, previous: PeriodResult): Change {
    return {
        incidences: current.statistic.metrics.incidenceCount - previous.statistic.metrics.incidenceCount,
        affected: affectedOf(current) - affectedOf(previous),
    }
}

/** A change in words: «2 más», «1 h 10 min menos» or «igual». Never only a sign or a color. */
export function describeChange(delta: number, format: (amount: number) => string): string {
    if (delta === 0) return 'igual'

    return `${format(Math.abs(delta))} ${delta > 0 ? 'más' : 'menos'}`
}

/** How a period went against another one, saying what is compared: `measure` rules and, if equal, the incidences. */
export function comparisonHeadline(change: Change, measure: string): string {
    if (change.affected !== 0) return `${change.affected < 0 ? 'Menos' : 'Más'} ${measure} que`
    if (change.incidences !== 0) return change.incidences < 0 ? 'Menos incidencias que' : 'Más incidencias que'

    return 'Igual que'
}

export type RankingOrder = 'affected' | 'incidences'

/** The statistics of the lines, from most to least problems by the criterion; if equal, the one with more of the other. */
export function rankLines(statistics: readonly Statistic[], order: RankingOrder): Statistic[] {
    const key = (statistic: Statistic) => order === 'affected'
        ? [statistic.metrics.affectedSeconds, statistic.metrics.incidenceCount]
        : [statistic.metrics.incidenceCount, statistic.metrics.affectedSeconds]

    return [...statistics].sort((first, second) => {
        const [firstMain, firstTie] = key(first)
        const [secondMain, secondTie] = key(second)

        return (secondMain - firstMain) || (secondTie - firstTie) || ((first.lineId ?? 0) - (second.lineId ?? 0))
    })
}

/** The quarters of the day. */
export const DAYPARTS = [
    { name: 'la madrugada', title: 'Madrugada', hours: 'de 0 a 6 h', range: '0–6 h', from: 0, to: 6 },
    { name: 'la mañana', title: 'Mañana', hours: 'de 6 a 12 h', range: '6–12 h', from: 6, to: 12 },
    { name: 'la tarde', title: 'Tarde', hours: 'de 12 a 18 h', range: '12–18 h', from: 12, to: 18 },
    { name: 'la noche', title: 'Noche', hours: 'de 18 a 24 h', range: '18–24 h', from: 18, to: 24 },
] as const

export interface Daypart {
    /** With the article, for a sentence: «la mañana». */
    readonly name: string
    /** Only the name, for a label: «Mañana». */
    readonly title: string
    /** In a sentence: «de 6 a 12 h». */
    readonly hours: string
    /** In a label: «6–12 h». */
    readonly range: string
    readonly count: number
}

function sumOf(counts: readonly number[]): number {
    return counts.reduce((sum, count) => sum + count, 0)
}

/** How many incidences start in each part of the day: early morning, morning, afternoon and night. */
export function daypartCounts(countByStartHour: readonly number[]): Daypart[] {
    return DAYPARTS.map(({ name, title, hours, range, from, to }) => ({
        name,
        title,
        hours,
        range,
        count: sumOf(countByStartHour.slice(from, to)),
    }))
}

export interface TopCause {
    readonly cause: Cause
    readonly count: number
    readonly total: number
}

/** The cause with most incidences and how many there were in total; the first one if tied; nothing if there were none. */
export function topCause(countByCause: Record<Cause, number>): TopCause | undefined {
    const entries = Object.entries(countByCause) as [Cause, number][]
    const total = entries.reduce((sum, [, count]) => sum + count, 0)
    const top = entries.reduce<{ cause?: Cause, count: number }>(
        (best, [cause, count]) => (count > best.count ? { cause, count } : best),
        { count: 0 },
    )

    return top.cause ? { cause: top.cause, count: top.count, total } : undefined
}

/** The essence of «when they start», in one line: a part of the day only if it stands out among enough incidences. */
export function whenSummary({ countByStartHour }: StatisticMetrics): string {
    const total = sumOf(countByStartHour)
    const peak = peakDaypart(countByStartHour)

    if (total === 0) return 'Ninguna empezó en este periodo'
    if (total === 1) return 'Solo empezó 1: no basta para ver un patrón'
    if (total < ENOUGH_INCIDENCES) return `Empezaron ${total}: muy pocas para ver un patrón`

    return peak ? `Sobre todo por ${peak.name}: ${peak.count} de ${total}` : 'Repartidas a lo largo del día'
}

/** The essence of «why they happen», in one line to read it with the section closed. */
export function whySummary(metrics: StatisticMetrics): string {
    const top = topCause(metrics.countByCause)

    return top ? `${causeLabels[top.cause]}: ${top.count} de ${top.total}` : 'No hubo incidencias'
}

/** The part of the day when more than half of the incidences start; nothing if there are too few or none stands out. */
export function peakDaypart(countByStartHour: readonly number[]): Daypart | undefined {
    const total = sumOf(countByStartHour)

    return total < ENOUGH_INCIDENCES ? undefined : daypartCounts(countByStartHour).find(part => part.count * 2 > total)
}

/** The average of the values that exist, or nothing if there are none. */
export function averageOf(values: readonly (number | null)[]): number | undefined {
    const present = values.filter((value): value is number => value !== null)

    return present.length === 0 ? undefined : present.reduce((sum, value) => sum + value, 0) / present.length
}

/** An hour as «08:00». */
export function hourLabel(hour: number): string {
    return `${String(hour).padStart(2, '0')}:00`
}
