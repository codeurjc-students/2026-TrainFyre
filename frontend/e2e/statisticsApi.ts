import type { Page } from '@playwright/test'

export const MAP_ID = '00000000-0000-4000-8000-000000000001'
const API = 'https://localhost:443/api/v2'
const CORS = { 'Access-Control-Allow-Origin': 'http://localhost:4173' }

const LINES = [
    { id: 1, externalId: '101', shortName: 'L1', longName: 'Línea 1: Pinar de Chamartín - Valdecarros', type: 'METRO', color: '2DBEF0', textColor: 'FFFFFF' },
    { id: 2, externalId: '102', shortName: 'L2', longName: 'Línea 2: Las Rosas - Cuatro Caminos', type: 'METRO', color: 'ED1C24', textColor: 'FFFFFF' },
    { id: 3, externalId: '103', shortName: 'L3', longName: 'Línea 3: Villaverde Alto - Moncloa', type: 'METRO', color: 'FFD400', textColor: '12263A' },
    { id: 4, externalId: '104', shortName: 'SE766', longName: 'Línea 4: Plaza de Cibeles - Colonia San Cristobal de los Angeles', type: 'METRO', color: 'B65518', textColor: 'FFFFFF' },
    { id: 6, externalId: '106', shortName: 'L6', longName: 'Línea 6: Circular', type: 'METRO', color: '9E9E9E', textColor: 'FFFFFF' },
]

const MAP = {
    id: MAP_ID, provider: 'seed', externalId: '1', name: 'Metro de Madrid', timezone: 'Europe/Madrid',
    country: 'ES', website: null, lastUpdatedAt: '2026-12-01T00:00:00Z', lines: LINES,
}

const MONTHLY_INCIDENCES = [14, 0, 31, 22, 58, 40, 12, 27, 35, 19, 44, 58]

function metrics(seed: number, month: number) {
    const count = MONTHLY_INCIDENCES[(month - 1) % 12] + (seed % 3)
    const quiet = count === 0
    const hours = Array.from({ length: 24 }, (_, hour) => (quiet ? 0 : Math.max(0, Math.round((count / 9) * Math.sin(((hour - 5) / 24) * Math.PI * 2) + count / 24))))
    const lasting = quiet ? 0 : Math.max(1, Math.round(count * 0.8))

    return {
        incidenceCount: count,
        countBySeverity: quiet ? { CRITICAL: 0, HIGH: 0, MODERATE: 0, LOW: 0, INFORMATIONAL: 0 } : { CRITICAL: Math.floor(count / 30), HIGH: Math.floor(count / 5), MODERATE: Math.floor(count / 2.2), LOW: Math.floor(count / 4), INFORMATIONAL: count - Math.floor(count / 30) - Math.floor(count / 5) - Math.floor(count / 2.2) - Math.floor(count / 4) },
        countByCause: quiet ? { WEATHER: 0, MAINTENANCE: 0, STRIKE: 0, TECHNICAL_PROBLEM: 0, MEDICAL_EMERGENCY: 0, POLICE_ACTION: 0, HOLIDAY: 0, OTHER: 0 } : { WEATHER: Math.floor(count / 12), MAINTENANCE: Math.floor(count / 4), STRIKE: 0, TECHNICAL_PROBLEM: Math.floor(count / 2), MEDICAL_EMERGENCY: 1, POLICE_ACTION: 0, HOLIDAY: 0, OTHER: count - Math.floor(count / 12) - Math.floor(count / 4) - Math.floor(count / 2) - 1 },
        countByStartHour: hours,
        countByWeekday: quiet ? [0, 0, 0, 0, 0, 0, 0] : [4, 5, 3, 6, 9, 2, 1].map(value => Math.round((value * count) / 30)),
        lastingIncidenceCount: lasting,
        totalDuration: quiet ? "PT0S" : `PT${count * 2 + 3}H15M`,
        longestIncidence: quiet ? "PT0S" : "PT3H10M",
        affectedTime: quiet ? "PT0S" : `PT${count + 8}H30M`,
    }
}

function periodEnd(granularity: string, start: string): string {
    const date = new Date(`${start}T00:00:00Z`)

    if (granularity === 'MONTH') return new Date(Date.UTC(date.getUTCFullYear(), date.getUTCMonth() + 1, 0)).toISOString().slice(0, 10)
    if (granularity === 'YEAR') return `${date.getUTCFullYear()}-12-31`
    if (granularity === 'WEEK') return new Date(date.getTime() + 6 * 86_400_000).toISOString().slice(0, 10)

    return start
}

function startOf(granularity: string, date: string): string {
    const day = new Date(`${date}T00:00:00Z`)

    if (granularity === 'MONTH') return `${date.slice(0, 7)}-01`
    if (granularity === 'YEAR') return `${date.slice(0, 4)}-01-01`
    if (granularity === 'WEEK') return new Date(day.getTime() - ((day.getUTCDay() + 6) % 7) * 86_400_000).toISOString().slice(0, 10)

    return date
}

const RANGE = { firstDay: '2025-11-01', lastDay: '2026-12-15' }

/** Periods that exist: the ones that are over between the first and the last day, except July. */
function exists(granularity: string, start: string): boolean {
    return periodEnd(granularity, start) >= RANGE.firstDay && periodEnd(granularity, start) <= RANGE.lastDay && start !== '2026-07-01'
}

function statistic(granularity: string, date: string, lineId: number | null) {
    const start = startOf(granularity, date)

    return {
        mapId: MAP_ID,
        lineId,
        granularity,
        periodStart: start,
        periodEnd: periodEnd(granularity, start),
        metrics: metrics(lineId ?? 0, Number(start.slice(5, 7))),
    }
}

/** Every day of a period, with incidences in one of every five. */
function daysAnswer(url: URL) {
    const granularity = url.searchParams.get('granularity') ?? 'MONTH'
    const lineId = url.searchParams.get('lineId')
    const start = startOf(granularity, url.searchParams.get('date') ?? '')
    const days = Array.from({ length: 31 }, (_, index) => new Date(Date.parse(start) + index * 86_400_000).toISOString().slice(0, 10))

    return days.filter(day => day <= periodEnd(granularity, start)).map((day, index) => {
        const found = statistic('DAY', day, lineId ? Number(lineId) : null)

        return index % 5 === 0 ? found : { ...found, metrics: metrics(0, 2) }
    })
}

/** How 20 trains arrived, that many of them on time; of another 2 nothing is known. Or that many groups of 20. */
function arrivals(onTime: number, groups: number) {
    const late = 20 - onTime

    return {
        trips: 22 * groups, known: 20 * groups, onTime: onTime * groups, cancelled: 0, onTimePercentage: onTime * 5, meanLateness: 'PT9M',
        delays: { UP_TO_3: onTime * groups, UP_TO_5: 0, UP_TO_10: late * groups, UP_TO_15: 0, OVER_15: 0 },
        affected: { CRITICAL: 0, HIGH: 0, MODERATE: 0, LOW: 0, INFORMATIONAL: 0 }, servicePercentage: 100, reliability: 50 + Math.floor(onTime * 2.5),
    }
}

function punctuality(granularity: string, date: string, lineId: number | null) {
    const figures = arrivals(10 + (lineId ?? 0), granularity === 'YEAR' ? 15_000 : 1)

    return {
        mapId: MAP_ID, lineId, granularity, periodStart: startOf(granularity, date), whole: figures,
        byDayPart: { EARLY_MORNING: figures, MORNING: figures, AFTERNOON: figures, NIGHT: figures },
    }
}

/** The one of every line, or the one of a line or of the whole map. */
function punctualityAnswer(url: URL) {
    const granularity = url.searchParams.get('granularity') ?? 'MONTH'
    const date = url.searchParams.get('date') ?? ''
    const lineId = url.searchParams.get('lineId')

    if (url.pathname.endsWith('/lines')) return LINES.map(line => punctuality(granularity, date, line.id))

    return punctuality(granularity, date, lineId ? Number(lineId) : null)
}

function linesAnswer(url: URL) {
    const granularity = url.searchParams.get('granularity') ?? 'MONTH'
    const date = url.searchParams.get('date') ?? ''

    return exists(granularity, startOf(granularity, date)) ? LINES.map(line => statistic(granularity, date, line.id)) : []
}

/** A simulated API of maps and statistics, enough to go through the page. */
export async function stubStatistics(page: Page): Promise<void> {
    await page.route(`${API}/**`, async route => {
        const url = new URL(route.request().url())
        const respond = (status: number, body: unknown) => route.fulfill({ status, contentType: 'application/json', headers: CORS, body: JSON.stringify(body) })

        if (url.pathname === '/api/v2/statistics/range') return respond(200, RANGE)

        if (url.pathname.startsWith('/api/v2/statistics/punctuality')) return respond(200, punctualityAnswer(url))

        if (url.pathname === '/api/v2/statistics/days') return respond(200, daysAnswer(url))

        if (url.pathname === '/api/v2/statistics/lines') return respond(200, linesAnswer(url))

        if (url.pathname === '/api/v2/statistics') {
            const granularity = url.searchParams.get('granularity') ?? 'MONTH'
            const date = url.searchParams.get('date') ?? ''
            const lineId = url.searchParams.get('lineId')

            return exists(granularity, startOf(granularity, date))
                ? respond(200, statistic(granularity, date, lineId ? Number(lineId) : null))
                : respond(404, { detail: 'No statistic' })
        }

        if (url.pathname === `/api/v2/maps/${MAP_ID}` || url.pathname === '/api/v2/maps/sources/seed/1') return respond(200, MAP)
        if (url.pathname === '/api/v2/maps') return respond(200, { content: [{ ...MAP, lines: undefined }], page: 0, hasNext: false })

        return respond(404, {})
    })
}
