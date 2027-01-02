import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { ApiError, clearStatisticsCache, getDailyStatistics, getLinePunctuality, getLineStatistics, getPunctuality, getStatistic, getStatisticRange } from '../../src/api'

import type { PunctualityResponse, StatisticResponse } from '../../src/model'

const MAP_ID = '00000000-0000-4000-8000-000000000001'

function body(lineId: number | null = null, periodStart = '2026-03-01'): StatisticResponse {
    return {
        mapId: MAP_ID,
        lineId,
        granularity: 'MONTH',
        periodStart,
        periodEnd: '2026-03-31',
        metrics: {
            incidenceCount: 2,
            countBySeverity: { CRITICAL: 0, HIGH: 1, MODERATE: 1, LOW: 0, INFORMATIONAL: 0 },
            countByCause: {
                WEATHER: 0, MAINTENANCE: 1, STRIKE: 1, TECHNICAL_PROBLEM: 0,
                MEDICAL_EMERGENCY: 0, POLICE_ACTION: 0, HOLIDAY: 0, OTHER: 0,
            },
            countByStartHour: Array.from({ length: 24 }, () => 0),
            countByWeekday: Array.from({ length: 7 }, () => 0),
            lastingIncidenceCount: 2,
            totalDuration: 'PT3H',
            longestIncidence: 'PT2H',
            affectedTime: 'PT2H30M',
        },
    }
}

function json(payload: unknown, status = 200) {
    return new Response(JSON.stringify(payload), { status, headers: { 'Content-Type': 'application/json' } })
}

const fetchMock = vi.fn()

beforeEach(() => {
    vi.stubGlobal('fetch', fetchMock)
    clearStatisticsCache()
})

afterEach(() => {
    fetchMock.mockReset()
    vi.unstubAllGlobals()
})

describe('getDailyStatistics', () => {
    it('requests the days of the period of a line in one request, without sending credentials', async () => {
        const days = ['2026-03-01', '2026-03-02'].map(date => ({ ...body(3, date), granularity: 'DAY', periodEnd: date }))

        fetchMock.mockResolvedValueOnce(json(days))

        const statistics = await getDailyStatistics({ mapId: MAP_ID, lineId: 3, granularity: 'MONTH', date: '2026-03-01' })

        const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit]
        expect(url).toContain(`/statistics/days?mapId=${MAP_ID}&lineId=3&granularity=MONTH&date=2026-03-01`)
        expect(new Headers(init.headers).has('Authorization')).toBe(false)
        expect(statistics.map(({ periodStart, metrics }) => [periodStart, metrics.affectedSeconds])).toEqual([['2026-03-01', 9000], ['2026-03-02', 9000]])
    })
})

describe('getStatistic', () => {
    it('requests the statistic of a map without sending credentials and converts it', async () => {
        fetchMock.mockResolvedValueOnce(json(body()))

        const statistic = await getStatistic({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-03-18' })

        const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit]
        expect(url).toContain(`/statistics?mapId=${MAP_ID}&granularity=MONTH&date=2026-03-18`)
        expect(new Headers(init.headers).has('Authorization')).toBe(false)
        expect(statistic?.metrics.affectedSeconds).toBe(9000)
    })

    it('adds the line when the one of a line is requested', async () => {
        fetchMock.mockResolvedValueOnce(json(body(7)))

        await getStatistic({ mapId: MAP_ID, lineId: 7, granularity: 'MONTH', date: '2026-03-01' })

        expect((fetchMock.mock.calls[0] as [string])[0]).toContain('lineId=7')
    })

    it('remembers the statistic: another day of the same period does not request it again', async () => {
        fetchMock.mockResolvedValueOnce(json(body()))

        const first = await getStatistic({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-03-01' })
        const second = await getStatistic({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-03-30' })

        expect(second).toBe(first)
        expect(fetchMock).toHaveBeenCalledTimes(1)
    })

    it('tells the line from the whole map when remembering', async () => {
        fetchMock.mockResolvedValueOnce(json(body())).mockResolvedValueOnce(json(body(7)))

        await getStatistic({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-03-01' })
        await getStatistic({ mapId: MAP_ID, lineId: 7, granularity: 'MONTH', date: '2026-03-01' })

        expect(fetchMock).toHaveBeenCalledTimes(2)
    })

    it('returns null if the period has no statistic yet and requests it again later', async () => {
        fetchMock.mockResolvedValueOnce(json({}, 404)).mockResolvedValueOnce(json(body()))

        expect(await getStatistic({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-03-01' })).toBeNull()
        expect(await getStatistic({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-03-01' })).not.toBeNull()
        expect(fetchMock).toHaveBeenCalledTimes(2)
    })

    it('lets the other errors through', async () => {
        fetchMock.mockResolvedValueOnce(json({}, 500))

        await expect(getStatistic({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-03-01' })).rejects.toBeInstanceOf(ApiError)
    })

    it('rejects a response that does not have the expected shape', async () => {
        fetchMock.mockResolvedValueOnce(json({ ...body(), granularity: 'DECADE' }))

        await expect(getStatistic({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-03-01' })).rejects.toThrow('estadística no válida')
    })
})

describe('Punctuality', () => {
    const march = { mapId: MAP_ID, granularity: 'MONTH', date: '2026-03-18' } as const

    function arrived(known: number, lineId: number | null = null): PunctualityResponse {
        const figures = { trips: 4, known, onTime: 1, cancelled: 0, onTimePercentage: 50, meanLateness: 'PT9M', delays: { UP_TO_3: 1, UP_TO_5: 0, UP_TO_10: 1, UP_TO_15: 0, OVER_15: 0 }, affected: { CRITICAL: 0, HIGH: 0, MODERATE: 0, LOW: 0, INFORMATIONAL: 0 }, servicePercentage: 100, reliability: 75 }

        return { mapId: MAP_ID, lineId, granularity: 'MONTH', periodStart: '2026-03-01', whole: figures, byDayPart: { EARLY_MORNING: figures, MORNING: figures, AFTERNOON: figures, NIGHT: figures } }
    }

    it('requests the one of a line without sending credentials and remembers it', async () => {
        fetchMock.mockResolvedValueOnce(json(arrived(2, 3)))

        const found = await getPunctuality({ ...march, lineId: 3 })

        expect(found.whole.meanLatenessSeconds).toBe(540)
        expect(String(fetchMock.mock.calls[0][0])).toContain(`/statistics/punctuality?mapId=${MAP_ID}&lineId=3&granularity=MONTH&date=2026-03-18`)
        expect(await getPunctuality({ ...march, lineId: 3, date: '2026-03-01' })).toBe(found)
        expect(fetchMock).toHaveBeenCalledTimes(1)
    })

    it('requests the ones of the lines and remembers them', async () => {
        fetchMock.mockResolvedValueOnce(json([arrived(0, 2), arrived(2, 3)]))

        const found = await getLinePunctuality(march)

        expect(found.map(line => line.lineId)).toEqual([2, 3])
        expect(String(fetchMock.mock.calls[0][0])).toContain('/statistics/punctuality/lines?')
        expect(await getLinePunctuality(march)).toBe(found)
        expect(fetchMock).toHaveBeenCalledTimes(1)
    })

    it('does not remember it when nothing is known: it may be known later', async () => {
        fetchMock.mockImplementation(async url => json(String(url).includes('/lines') ? [arrived(0, 2)] : arrived(0)))

        await getPunctuality(march)
        await getPunctuality(march)
        await getLinePunctuality(march)
        await getLinePunctuality(march)

        expect(fetchMock).toHaveBeenCalledTimes(4)
    })
})

describe('getStatisticRange', () => {
    it('requests the first and the last day with statistics of a map without sending credentials', async () => {
        fetchMock.mockResolvedValueOnce(json({ firstDay: '2026-12-16', lastDay: '2026-12-25' }))

        expect(await getStatisticRange(MAP_ID)).toEqual({ firstDay: '2026-12-16', lastDay: '2026-12-25' })

        const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit]
        expect(url).toContain(`/statistics/range?mapId=${MAP_ID}`)
        expect(new Headers(init.headers).has('Authorization')).toBe(false)
    })

    it('says with a 404 that the map has no statistics yet', async () => {
        fetchMock.mockResolvedValueOnce(json({}, 404))

        await expect(getStatisticRange(MAP_ID)).rejects.toMatchObject({ status: 404 })
    })
})

describe('getLineStatistics', () => {
    it('requests the lines of a map in a period and remembers the list', async () => {
        fetchMock.mockResolvedValueOnce(json([body(1), body(2)]))

        const lines = await getLineStatistics({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-03-18' })
        const again = await getLineStatistics({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-03-02' })

        expect((fetchMock.mock.calls[0] as [string])[0]).toContain(`/statistics/lines?mapId=${MAP_ID}&granularity=MONTH&date=2026-03-18`)
        expect(lines.map(line => line.lineId)).toEqual([1, 2])
        expect(again).toBe(lines)
        expect(fetchMock).toHaveBeenCalledTimes(1)
    })

    it('does not remember an empty list: the period may be generated later', async () => {
        fetchMock.mockResolvedValueOnce(json([])).mockResolvedValueOnce(json([body(1)]))

        expect(await getLineStatistics({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-03-01' })).toEqual([])
        expect(await getLineStatistics({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-03-01' })).toHaveLength(1)
    })
})
