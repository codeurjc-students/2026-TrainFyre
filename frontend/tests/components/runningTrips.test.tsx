// @vitest-environment jsdom
import { act, cleanup, renderHook } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { loadRunningTrips } from '../../src/api'
import { REFRESH_MS } from '../../src/hooks/useAutoRefresh'
import { TRIPS_EXPIRY_MS, TRIPS_REFRESH_MS, useRunningTrips } from '../../src/hooks/useRunningTrips'

import type { NetworkLine, RunningTrip, TransportMap } from '../../src/model'

vi.mock('../../src/api', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api')>(),
    loadRunningTrips: vi.fn(),
}))

const map = { id: 'm' } as TransportMap
const line = { id: 1 } as NetworkLine
const trips = [{ tripExternalId: 't' }] as RunningTrip[]

const wait = (ms: number) => act(() => vi.advanceTimersByTimeAsync(ms))

beforeEach(() => vi.useFakeTimers())

afterEach(() => {
    cleanup()
    vi.useRealTimers()
    vi.restoreAllMocks()
    vi.mocked(loadRunningTrips).mockReset()
})

describe('the trips that are running on a line', () => {
    it('are renewed as often as the server reads them, and only while the page is in view', async () => {
        vi.mocked(loadRunningTrips).mockResolvedValue(trips)
        const { result } = renderHook(() => useRunningTrips(map, line))

        expect(result.current).toEqual([])
        await wait(0)
        expect(result.current).toBe(trips)

        await wait(TRIPS_REFRESH_MS)
        expect(loadRunningTrips).toHaveBeenCalledTimes(2)

        vi.spyOn(document, 'visibilityState', 'get').mockReturnValue('hidden')
        await wait(TRIPS_REFRESH_MS * 3)
        expect(loadRunningTrips).toHaveBeenCalledTimes(2)
    })

    it('are asked less often if there are none, because the provider may not tell them', async () => {
        vi.mocked(loadRunningTrips).mockResolvedValue([])
        renderHook(() => useRunningTrips(map, line))
        await wait(0)

        await wait(REFRESH_MS - 1)
        expect(loadRunningTrips).toHaveBeenCalledOnce()
        await wait(1)
        expect(loadRunningTrips).toHaveBeenCalledTimes(2)
    })

    it('stay for a while if they stop arriving, and then go away', async () => {
        vi.mocked(loadRunningTrips).mockResolvedValueOnce(trips).mockRejectedValue(new Error('caído'))
        const { result } = renderHook(() => useRunningTrips(map, line))
        await wait(0)

        await wait(TRIPS_EXPIRY_MS - TRIPS_REFRESH_MS)
        expect(result.current).toBe(trips)
        await wait(TRIPS_REFRESH_MS)
        expect(result.current).toEqual([])
    })

    it('are none if they could not be loaded, and they are tried again', async () => {
        vi.mocked(loadRunningTrips).mockRejectedValueOnce(new Error('caído')).mockResolvedValue(trips)
        const { result } = renderHook(() => useRunningTrips(map, line))
        await wait(0)
        expect(result.current).toEqual([])

        await wait(REFRESH_MS)
        expect(result.current).toBe(trips)
    })

    it.each([
        ['line', map, undefined],
        ['map', undefined, line],
    ])('are not asked without a %s', async (_name, itsMap, itsLine) => {
        const { result } = renderHook(() => useRunningTrips(itsMap, itsLine))
        await wait(REFRESH_MS * 2)

        expect(result.current).toEqual([])
        expect(loadRunningTrips).not.toHaveBeenCalled()
    })
})
