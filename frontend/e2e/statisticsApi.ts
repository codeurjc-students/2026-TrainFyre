import type { Page } from '@playwright/test'

export const MAP_ID = '00000000-0000-4000-8000-000000000001'
const API = 'https://localhost:443/api/v2'
const CORS = { 'Access-Control-Allow-Origin': 'http://localhost:5173' }

const LINES = [
    { id: 1, externalId: '101', shortName: 'L1', longName: 'Línea 1: Pinar de Chamartín - Valdecarros', type: 'METRO', color: '2DBEF0', textColor: 'FFFFFF' },
    { id: 2, externalId: '102', shortName: 'L2', longName: 'Línea 2: Las Rosas - Cuatro Caminos', type: 'METRO', color: 'ED1C24', textColor: 'FFFFFF' },
    { id: 3, externalId: '103', shortName: 'L3', longName: 'Línea 3: Villaverde Alto - Moncloa', type: 'METRO', color: 'FFD400', textColor: '12263A' },
    { id: 4, externalId: '104', shortName: 'L4', longName: 'Línea 4: Argüelles - Pinar de Chamartín', type: 'METRO', color: 'B65518', textColor: 'FFFFFF' },
    { id: 6, externalId: '106', shortName: 'L6', longName: 'Línea 6: Circular', type: 'METRO', color: '9E9E9E', textColor: 'FFFFFF' },
]

const MAP = {
    id: MAP_ID, provider: 'seed', externalId: '1', name: 'Metro de Madrid', timezone: 'Europe/Madrid',
    country: 'ES', website: null, lastUpdatedAt: '2026-12-01T00:00:00Z', lines: LINES,
}

const SEVERITY = { CRITICAL: 0, HIGH: 3, MODERATE: 6, LOW: 2, INFORMATIONAL: 1 }
const CAUSE = {
    WEATHER: 1, MAINTENANCE: 3, STRIKE: 0, TECHNICAL_PROBLEM: 6, MEDICAL_EMERGENCY: 1, POLICE_ACTION: 0, HOLIDAY: 0, OTHER: 1,
}

function metrics(seed: number) {
    const hours = Array.from({ length: 24 }, (_, hour) => Math.max(0, Math.round(4 * Math.sin(((hour - 6) / 24) * Math.PI * 2 * (seed % 2 ? 1 : 1.2)) + 2)))
    const total = hours.reduce((sum, value) => sum + value, 0)

    return {
        incidenceCount: total || 1,
        countBySeverity: SEVERITY,
        countByCause: CAUSE,
        countByStartHour: hours,
        countByWeekday: [4, 5, 3, 6, 9, 2, 1].map(value => value + (seed % 3)),
        lastingIncidenceCount: total,
        totalDuration: `PT${20 + seed}H15M`,
        longestIncidence: 'PT3H10M',
        affectedTime: `PT${14 + seed}H30M`,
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

/** Periodos que existen: nada anterior a 2025-11, y nada a partir de diciembre de 2026. */
function exists(granularity: string, start: string): boolean {
    return start >= '2025-11-01' && start < '2026-12-01' && granularity !== 'DAY' || (granularity === 'DAY' && start >= '2026-12-01' && start < '2026-12-16')
}

function statistic(granularity: string, date: string, lineId: number | null) {
    const start = startOf(granularity, date)

    return {
        mapId: MAP_ID,
        lineId,
        granularity,
        periodStart: start,
        periodEnd: periodEnd(granularity, start),
        metrics: metrics(Number(start.slice(5, 7)) + (lineId ?? 0)),
    }
}

/** Una API simulada de mapas y estadísticas, suficiente para recorrer la página. */
export async function stubStatistics(page: Page): Promise<void> {
    await page.route(`${API}/**`, async route => {
        const url = new URL(route.request().url())
        const respond = (status: number, body: unknown) => route.fulfill({ status, contentType: 'application/json', headers: CORS, body: JSON.stringify(body) })

        if (url.pathname === '/api/v2/statistics/lines') {
            const granularity = url.searchParams.get('granularity') ?? 'MONTH'
            const date = url.searchParams.get('date') ?? ''

            return respond(200, exists(granularity, startOf(granularity, date)) ? LINES.map(line => statistic(granularity, date, line.id)) : [])
        }

        if (url.pathname === '/api/v2/statistics') {
            const granularity = url.searchParams.get('granularity') ?? 'MONTH'
            const date = url.searchParams.get('date') ?? ''
            const lineId = url.searchParams.get('lineId')

            return exists(granularity, startOf(granularity, date))
                ? respond(200, statistic(granularity, date, lineId ? Number(lineId) : null))
                : respond(404, { detail: 'No statistic' })
        }

        if (url.pathname === `/api/v2/maps/${MAP_ID}`) return respond(200, MAP)
        if (url.pathname === '/api/v2/maps') return respond(200, { content: [{ ...MAP, lines: undefined }], page: 0, hasNext: false })

        return respond(404, {})
    })
}
