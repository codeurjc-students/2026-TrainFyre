// @vitest-environment jsdom
import { cleanup, renderHook, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { getLineStatistics, getStatistic } from '../../src/api/statistics'
import { useLineStatistics, useStatistic, useStatisticSeries } from '../../src/hooks/useStatistics'

import type { Statistic } from '../../src/model'

vi.mock('../../src/api/statistics', () => ({
    getStatistic: vi.fn(),
    getLineStatistics: vi.fn(),
}))

const MAP_ID = '00000000-0000-4000-8000-000000000001'

const found = { mapId: MAP_ID, granularity: 'MONTH', periodStart: '2026-02-01' } as Statistic

afterEach(() => {
    cleanup()
    vi.resetAllMocks()
})

describe('useStatistic', () => {
    it('no pide nada mientras no hay qué pedir', async () => {
        const { result } = renderHook(() => useStatistic(undefined))

        await waitFor(() => expect(result.current.loading).toBe(false))

        expect(result.current.data).toBeUndefined()
        expect(getStatistic).not.toHaveBeenCalled()
    })

    it('pide la estadística del periodo y la devuelve', async () => {
        vi.mocked(getStatistic).mockResolvedValue(found)

        const { result } = renderHook(() => useStatistic({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-02-14' }))

        await waitFor(() => expect(result.current.data).toBe(found))

        expect(getStatistic).toHaveBeenCalledWith({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-02-14' }, expect.any(AbortSignal))
    })

    it('devuelve null cuando el periodo no tiene estadística', async () => {
        vi.mocked(getStatistic).mockResolvedValue(null)

        const { result } = renderHook(() => useStatistic({ mapId: MAP_ID, lineId: 3, granularity: 'DAY', date: '2026-02-14' }))

        await waitFor(() => expect(result.current.loading).toBe(false))

        expect(result.current.data).toBeNull()
    })
})

describe('useStatisticSeries', () => {
    it('devuelve una serie vacía mientras no hay qué pedir', async () => {
        const { result } = renderHook(() => useStatisticSeries(undefined, 3))

        await waitFor(() => expect(result.current.loading).toBe(false))

        expect(result.current.data).toEqual([])
        expect(getStatistic).not.toHaveBeenCalled()
    })

    it('pide un periodo por columna, del más antiguo al más reciente, y conserva los huecos', async () => {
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

describe('useLineStatistics', () => {
    it('devuelve una lista vacía mientras no hay qué pedir', async () => {
        const { result } = renderHook(() => useLineStatistics(undefined))

        await waitFor(() => expect(result.current.loading).toBe(false))

        expect(result.current.data).toEqual([])
        expect(getLineStatistics).not.toHaveBeenCalled()
    })

    it('pide las líneas del mapa en el periodo', async () => {
        vi.mocked(getLineStatistics).mockResolvedValue([found])

        const { result } = renderHook(() => useLineStatistics({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-02-14' }))

        await waitFor(() => expect(result.current.data).toEqual([found]))

        expect(getLineStatistics).toHaveBeenCalledWith({ mapId: MAP_ID, granularity: 'MONTH', date: '2026-02-14' }, expect.any(AbortSignal))
    })
})
