import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { ApiError, clearStatisticsCache, getLineStatistics, getStatistic, getStatisticRange } from '../../src/api'

import type { StatisticResponse } from '../../src/model'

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
