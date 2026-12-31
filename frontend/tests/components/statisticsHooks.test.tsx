// @vitest-environment jsdom
import { act, cleanup, renderHook, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { getLinePunctuality, getLineStatistics, getPunctuality, getStatistic, getStatisticRange } from '../../src/api/statistics'
import { useLinePunctuality, useLineStatistics, usePeriodResult, usePunctuality, usePunctualitySeries, useStatistic, useStatisticRange, useStatisticSeries } from '../../src/hooks/useStatistics'

import type { Punctuality, Statistic } from '../../src/model'

vi.mock('../../src/api/statistics', () => ({
    getStatistic: vi.fn(),
    getLineStatistics: vi.fn(), getLinePunctuality: vi.fn(), getPunctuality: vi.fn(),
    getStatisticRange: vi.fn(),
}))

const MAP_ID = '00000000-0000-4000-8000-000000000001'

const found = { mapId: MAP_ID, granularity: 'MONTH', periodStart: '2026-02-01' } as Statistic

afterEach(() => {
    cleanup()
    vi.resetAllMocks()
})

describe('useStatistic', () => {
    it('requests nothing while there is nothing to request', async () => {
        const { result } = renderHook(() => useStatistic(undefined))

        await waitFor(() => expect(result.current.loading).toBe(false))

        expect(result.current.data).toBeUndefined()
        expect(getStatistic).not.toHaveBeenCalled()
    })

    it('requests the statistic of the period and returns it', async () => {
        vi.mocked(getStatistic).mockResolvedValue(found)

        const { result } = renderHook(() => useStatistic({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-02-14' }))

        await waitFor(() => expect(result.current.data).toBe(found))

        expect(getStatistic).toHaveBeenCalledWith({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-02-14' }, expect.any(AbortSignal))
    })

    it('returns null when the period has no statistic', async () => {
        vi.mocked(getStatistic).mockResolvedValue(null)

        const { result } = renderHook(() => useStatistic({ mapId: MAP_ID, lineId: 3, granularity: 'DAY', date: '2026-02-14' }))

        await waitFor(() => expect(result.current.loading).toBe(false))

        expect(result.current.data).toBeNull()
    })
})

describe('useStatisticRange', () => {
    it('requests nothing while the map is not known', async () => {
        const { result } = renderHook(() => useStatisticRange(undefined))

        await waitFor(() => expect(result.current.loading).toBe(false))

        expect(result.current.data).toBeUndefined()
        expect(getStatisticRange).not.toHaveBeenCalled()
    })

    it('requests the days with statistics of the map', async () => {
        const range = { firstDay: '2026-12-16', lastDay: '2026-12-25' }
        vi.mocked(getStatisticRange).mockResolvedValue(range)

        const { result } = renderHook(() => useStatisticRange(MAP_ID))

        await waitFor(() => expect(result.current.data).toEqual(range))
    })
})

describe('usePeriodResult', () => {
    const day = { mapId: MAP_ID, granularity: 'DAY', date: '2026-12-24' } as const
    const affected = { ...found, metrics: { affectedSeconds: 600 } } as Statistic
    const quiet = { ...found, metrics: { affectedSeconds: 0 } } as Statistic

    it('joins the statistic of a map with the ones of its lines', async () => {
        vi.mocked(getStatistic).mockResolvedValue(found)
        vi.mocked(getLineStatistics).mockResolvedValue([affected, quiet])

        const { result } = renderHook(() => usePeriodResult(day))

        await waitFor(() => expect(result.current.data).toEqual({ statistic: found, lines: [affected, quiet] }))
    })

    it('does not request the lines when it is about one of them', async () => {
        vi.mocked(getStatistic).mockResolvedValue(found)

        const { result } = renderHook(() => usePeriodResult({ ...day, lineId: 3 }))

        await waitFor(() => expect(result.current.data).toEqual({ statistic: found }))

        expect(getLineStatistics).not.toHaveBeenCalled()
    })

    it('is null when the period has no statistic', async () => {
        vi.mocked(getStatistic).mockResolvedValue(null)
        vi.mocked(getLineStatistics).mockResolvedValue([])

        const { result } = renderHook(() => usePeriodResult(day))

        await waitFor(() => expect(result.current.data).toBeNull())
    })

    it('fails if the lines fail, and requests both again on retrying', async () => {
        vi.mocked(getStatistic).mockResolvedValue(found)
        vi.mocked(getLineStatistics).mockRejectedValueOnce(new Error('No llegaron las líneas.')).mockResolvedValue([affected])

        const { result } = renderHook(() => usePeriodResult(day))

        await waitFor(() => expect(result.current.error).toBe('No llegaron las líneas.'))
        // Without its lines it would be taken for a line and compared by time.
        expect(result.current.data).toBeUndefined()

        act(() => result.current.reload())

        await waitFor(() => expect(result.current.data).toEqual({ statistic: found, lines: [affected] }))
        expect(getStatistic).toHaveBeenCalledTimes(2)
    })
})

describe('useStatisticSeries', () => {
    it('returns an empty series while there is nothing to request', async () => {
        const { result } = renderHook(() => useStatisticSeries(undefined, 3))

        await waitFor(() => expect(result.current.loading).toBe(false))

        expect(result.current.data).toEqual([])
        expect(getStatistic).not.toHaveBeenCalled()
    })

    it('requests one period per column, from the oldest to the most recent, and keeps the gaps', async () => {
        vi.mocked(getStatistic).mockImplementation(async query => (query.date === '2026-01-01' ? null : found))

        const { result } = renderHook(() => useStatisticSeries({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-03-18' }, 3))

        await waitFor(() => expect(result.current.data).toHaveLength(3))

        expect(result.current.data).toEqual([
            { start: '2026-01-01', statistic: null },
            { start: '2026-02-01', statistic: found },
            { start: '2026-03-01', statistic: found },
        ])
        expect(vi.mocked(getStatistic).mock.calls.map(([query]) => query.date)).toEqual(['2026-01-01', '2026-02-01', '2026-03-01'])
    })
})

describe('Punctuality hooks', () => {
    const month = { mapId: MAP_ID, granularity: 'MONTH', date: '2026-02-14' } as const
    const arrived = { mapId: MAP_ID, periodStart: '2026-02-01' } as Punctuality

    it('request the one of the period and the ones of the lines', async () => {
        vi.mocked(getPunctuality).mockResolvedValue(arrived)
        vi.mocked(getLinePunctuality).mockResolvedValue([arrived])

        const { result } = renderHook(() => ({ whole: usePunctuality({ ...month, lineId: 3 }), lines: useLinePunctuality(month) }))

        await waitFor(() => expect(result.current.whole.data).toBe(arrived))
        await waitFor(() => expect(result.current.lines.data).toEqual([arrived]))
        expect(getPunctuality).toHaveBeenCalledWith({ ...month, lineId: 3 }, expect.any(AbortSignal))
        expect(getLinePunctuality).toHaveBeenCalledWith(month, expect.any(AbortSignal))
    })

    it('request the last periods, and nothing while there is nothing to request', async () => {
        vi.mocked(getPunctuality).mockResolvedValue(arrived)

        const { result } = renderHook(() => ({ none: usePunctualitySeries(undefined, 2), months: usePunctualitySeries(month, 2) }))

        await waitFor(() => expect(result.current.months.data).toEqual([arrived, arrived]))
        expect(result.current.none.data).toEqual([])
        expect(vi.mocked(getPunctuality).mock.calls.map(([query]) => query.date)).toEqual(['2026-01-01', '2026-02-01'])
    })
})

describe('useLineStatistics', () => {
    it('returns an empty list while there is nothing to request', async () => {
        const { result } = renderHook(() => useLineStatistics(undefined))

        await waitFor(() => expect(result.current.loading).toBe(false))

        expect(result.current.data).toEqual([])
        expect(getLineStatistics).not.toHaveBeenCalled()
    })

    it('requests the lines of the map in the period', async () => {
        vi.mocked(getLineStatistics).mockResolvedValue([found])

        const { result } = renderHook(() => useLineStatistics({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-02-14' }))

        await waitFor(() => expect(result.current.data).toEqual([found]))

        expect(getLineStatistics).toHaveBeenCalledWith({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-02-14' }, expect.any(AbortSignal))
    })
})
