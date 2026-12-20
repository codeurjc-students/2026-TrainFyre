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

export const HOURS_PER_DAY = 24
export const DAYS_PER_WEEK = 7

const SECONDS_PER_MINUTE = 60
const MINUTES_PER_HOUR = 60
/** Una hora corta se redondea a décimas: seis minutos. */
const SHORT_HOUR_STEP = 6
const MS_PER_DAY = 86_400_000
const DAYS_IN_A_WEEK = 7
const MONTHS_IN_A_YEAR = 12
const ISO_DATE = /^(\d{4})-(\d{2})-(\d{2})$/
const INVALID_STATISTIC = 'La API devolvió una estadística no válida.'

const MONTH_NAMES = [
    'enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio',
    'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre',
] as const

const SHORT_MONTH_NAMES = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'] as const

/** Lo que la API cuenta de un periodo, con las duraciones ya en segundos. */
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
    /** `null` cuando la estadística es de todo el mapa. */
    readonly lineId: number | null
    readonly granularity: Granularity
    /** Primer día del periodo, `AAAA-MM-DD`. */
    readonly periodStart: string
    /** Último día del periodo, incluido. */
    readonly periodEnd: string
    readonly metrics: StatisticMetrics
}

/** Qué estadística se pide: un mapa o una línea suya, un periodo que contiene `date`. */
export interface StatisticQuery {
    readonly mapId: string
    readonly lineId?: number
    readonly granularity: Granularity
    readonly date: string
}

/** La respuesta de la API tal cual llega. */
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

/** Convierte la respuesta de la API; rechaza lo que no tiene la forma esperada (24 horas, 7 días). */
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

/** Primer día del periodo de esa granularidad que contiene `date` (las semanas empiezan en lunes). */
export function periodStartOf(granularity: Granularity, date: string): string {
    const day = parseDate(date)

    switch (granularity) {
        case 'DAY':
            return date
        case 'WEEK':
            return formatDate(new Date(day.getTime() - ((day.getUTCDay() + DAYS_IN_A_WEEK - 1) % DAYS_IN_A_WEEK) * MS_PER_DAY))
        case 'MONTH':
            return formatDate(new Date(Date.UTC(day.getUTCFullYear(), day.getUTCMonth(), 1)))
        case 'YEAR':
            return formatDate(new Date(Date.UTC(day.getUTCFullYear(), 0, 1)))
    }
}

/** El periodo `steps` periodos antes (negativo) o después (positivo) del que empieza en `start`. */
export function shiftPeriod(granularity: Granularity, start: string, steps: number): string {
    const day = parseDate(start)

    switch (granularity) {
        case 'DAY':
            return formatDate(new Date(day.getTime() + steps * MS_PER_DAY))
        case 'WEEK':
            return formatDate(new Date(day.getTime() + steps * DAYS_IN_A_WEEK * MS_PER_DAY))
        case 'MONTH':
            return formatDate(new Date(Date.UTC(day.getUTCFullYear(), day.getUTCMonth() + steps, 1)))
        case 'YEAR':
            return formatDate(new Date(Date.UTC(day.getUTCFullYear() + steps, 0, 1)))
    }
}

/** Último día, incluido, del periodo que empieza en `start`. */
export function periodEndOf(granularity: Granularity, start: string): string {
    return formatDate(new Date(parseDate(shiftPeriod(granularity, start, 1)).getTime() - MS_PER_DAY))
}

/** El último periodo ya terminado antes de `today`: es el más reciente que puede tener estadística. */
export function lastClosedPeriod(granularity: Granularity, today: string): string {
    return shiftPeriod(granularity, periodStartOf(granularity, today), -1)
}

/** Los `count` periodos que terminan en el que empieza en `start`, del más antiguo al más reciente. */
export function periodsUntil(granularity: Granularity, start: string, count: number): string[] {
    return Array.from({ length: count }, (_, index) => shiftPeriod(granularity, start, index - count + 1))
}

/** Si el periodo que empieza en `start` ya ha terminado antes de `today`. */
export function isClosed(granularity: Granularity, start: string, today: string): boolean {
    return periodEndOf(granularity, start) < today
}

function dayInWords(date: string, withYear = true): string {
    const day = parseDate(date)
    const text = `${day.getUTCDate()} de ${MONTH_NAMES[day.getUTCMonth()]}`

    return withYear ? `${text} de ${day.getUTCFullYear()}` : text
}

/** El periodo en palabras: «18 de marzo de 2026», «semana del 16 al 22 de marzo de 2026», «marzo de 2026», «2026». */
export function periodLabel(granularity: Granularity, start: string): string {
    const first = parseDate(start)

    switch (granularity) {
        case 'DAY':
            return dayInWords(start)
        case 'WEEK': {
            const end = periodEndOf('WEEK', start)
            const sameMonth = first.getUTCMonth() === parseDate(end).getUTCMonth()

            return sameMonth
                ? `semana del ${first.getUTCDate()} al ${dayInWords(end)}`
                : `semana del ${dayInWords(start, first.getUTCFullYear() !== parseDate(end).getUTCFullYear())} al ${dayInWords(end)}`
        }
        case 'MONTH':
            return `${MONTH_NAMES[first.getUTCMonth()]} de ${first.getUTCFullYear()}`
        case 'YEAR':
            return String(first.getUTCFullYear())
    }
}

/** El periodo como complemento de una frase: «el 18 de marzo de 2026», «la semana del 16 al 22 de marzo de 2026», «marzo de 2026», «2026». */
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

/** El comienzo de una frase sobre el periodo: «El 18 de marzo de 2026», «En la semana del 16 al 22 de marzo de 2026», «En marzo de 2026», «En 2026». */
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

/** El periodo en pocas letras, para el eje de una gráfica: «18 mar», «16 mar», «mar», «2026». */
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

/** Una duración en segundos como «45 min», «2 h» o «2 h 30 min»; los segundos sueltos se redondean al minuto. */
export function formatSeconds(seconds: number): string {
    const minutes = Math.round(seconds / SECONDS_PER_MINUTE)

    if (minutes <= 0) return seconds > 0 ? 'menos de 1 min' : '0 min'

    const hours = Math.floor(minutes / MINUTES_PER_HOUR)
    const rest = minutes % MINUTES_PER_HOUR

    return [hours ? `${hours} h` : '', rest ? `${rest} min` : ''].filter(Boolean).join(' ')
}

/** Una duración en segundos en pocas letras, para el eje de una gráfica: «45 min», «2 h», «25,5 h». */
export function formatSecondsShort(seconds: number): string {
    const minutes = Math.round(seconds / SECONDS_PER_MINUTE)

    if (minutes < MINUTES_PER_HOUR) return `${minutes} min`

    return `${String(Math.round(minutes / SHORT_HOUR_STEP) / (MINUTES_PER_HOUR / SHORT_HOUR_STEP)).replace(".", ",")} h`
}

/** «1 incidencia» o «3 incidencias». */
export function incidencesText(count: number): string {
    return count === 1 ? '1 incidencia' : `${count} incidencias`
}

export interface Change {
    /** Cuánto más (positivo) o menos (negativo) que el periodo con el que se compara. */
    readonly incidences: number
    readonly affectedSeconds: number
}

/** La diferencia entre un periodo y otro con el que se compara. */
export function compareMetrics(current: StatisticMetrics, previous: StatisticMetrics): Change {
    return {
        incidences: current.incidenceCount - previous.incidenceCount,
        affectedSeconds: current.affectedSeconds - previous.affectedSeconds,
    }
}

/** Un cambio en palabras: «2 más», «1 h 10 min menos» o «igual». Nunca solo un signo ni un color. */
export function describeChange(delta: number, format: (amount: number) => string): string {
    if (delta === 0) return 'igual'

    return `${format(Math.abs(delta))} ${delta > 0 ? 'más' : 'menos'}`
}

/** Cómo fue un periodo frente a otro, diciendo qué se compara: manda el tiempo afectado y, a igualdad, las incidencias. */
export function comparisonHeadline(current: StatisticMetrics, previous: StatisticMetrics): string {
    const change = compareMetrics(current, previous)

    if (change.affectedSeconds !== 0) return change.affectedSeconds < 0 ? 'Menos tiempo afectado que' : 'Más tiempo afectado que'
    if (change.incidences !== 0) return change.incidences < 0 ? 'Menos incidencias que' : 'Más incidencias que'

    return 'Igual que'
}

export type RankingOrder = 'affected' | 'incidences'

/** Las estadísticas de las líneas, de más a menos problemas según el criterio; a igualdad, la que tiene más del otro. */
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

/** El índice del valor más alto de una serie, o `-1` si todos son cero. */
export function peakIndex(counts: readonly number[]): number {
    const peak = Math.max(...counts)

    return peak > 0 ? counts.indexOf(peak) : -1
}

/** Una hora como «08:00». */
const DAYPARTS = [
    { name: 'la madrugada', title: 'Madrugada', hours: 'de 0 a 6 h', range: '0–6 h', from: 0, to: 6 },
    { name: 'la mañana', title: 'Mañana', hours: 'de 6 a 12 h', range: '6–12 h', from: 6, to: 12 },
    { name: 'la tarde', title: 'Tarde', hours: 'de 12 a 18 h', range: '12–18 h', from: 12, to: 18 },
    { name: 'la noche', title: 'Noche', hours: 'de 18 a 24 h', range: '18–24 h', from: 18, to: 24 },
] as const

export interface Daypart {
    /** Con artículo, para una frase: «la mañana». */
    readonly name: string
    /** Solo el nombre, para un rótulo: «Mañana». */
    readonly title: string
    /** En una frase: «de 6 a 12 h». */
    readonly hours: string
    /** En un rótulo: «6–12 h». */
    readonly range: string
    readonly count: number
}

/** Cuántas incidencias empiezan en cada franja del día: madrugada, mañana, tarde y noche. */
export function daypartCounts(countByStartHour: readonly number[]): Daypart[] {
    return DAYPARTS.map(({ name, title, hours, range, from, to }) => ({
        name,
        title,
        hours,
        range,
        count: countByStartHour.slice(from, to).reduce((sum, count) => sum + count, 0),
    }))
}

export interface TopCause {
    readonly cause: Cause
    readonly count: number
    readonly total: number
}

/** La causa con más incidencias y cuántas hubo en total; la primera si empatan; nada si no hubo ninguna. */
export function topCause(countByCause: Record<Cause, number>): TopCause | undefined {
    const entries = Object.entries(countByCause) as [Cause, number][]
    const total = entries.reduce((sum, [, count]) => sum + count, 0)
    const top = entries.reduce<{ cause?: Cause, count: number }>(
        (best, [cause, count]) => (count > best.count ? { cause, count } : best),
        { count: 0 },
    )

    return top.cause ? { cause: top.cause, count: top.count, total } : undefined
}

/** Lo esencial de «cuándo empiezan», en una línea para leerla con la sección cerrada. */
export function whenSummary(metrics: StatisticMetrics): string {
    const peak = peakDaypart(metrics.countByStartHour)

    if (!peak) return 'Ninguna empezó con duración'

    const total = metrics.countByStartHour.reduce((sum, count) => sum + count, 0)

    return `Sobre todo por ${peak.name}: ${peak.count} de ${total}`
}

/** Lo esencial de «por qué ocurren», en una línea para leerla con la sección cerrada. */
export function whySummary(metrics: StatisticMetrics): string {
    const top = topCause(metrics.countByCause)

    return top ? `${causeLabels[top.cause]}: ${top.count} de ${top.total}` : 'No hubo incidencias'
}

/** La franja del día en la que más incidencias empiezan; la primera si empatan; nada si no hay. */
export function peakDaypart(countByStartHour: readonly number[]): Daypart | undefined {
    return daypartCounts(countByStartHour).reduce<Daypart | undefined>(
        (best, part) => (part.count > (best?.count ?? 0) ? part : best),
        undefined,
    )
}

/** La media de los valores que existen, o nada si no hay ninguno. */
export function averageOf(values: readonly (number | null)[]): number | undefined {
    const present = values.filter((value): value is number => value !== null)

    return present.length === 0 ? undefined : present.reduce((sum, value) => sum + value, 0) / present.length
}

export function hourLabel(hour: number): string {
    return `${String(hour).padStart(2, '0')}:00`
}
