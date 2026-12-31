// @vitest-environment jsdom
import { act, cleanup, renderHook } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { loadDepartures, loadRunningTrips } from '../../src/api'
import { REFRESH_MS } from '../../src/hooks/useAutoRefresh'
import { DEPARTURES_EXPIRY_MS, useDepartures } from '../../src/hooks/useDepartures'
import { LIVE_REFRESH_MS } from '../../src/hooks/useLiveList'
import { TRIPS_EXPIRY_MS, useRunningTrips } from '../../src/hooks/useRunningTrips'

import type { Departure, NetworkLine, RunningTrip, TransportMap } from '../../src/model'

vi.mock('../../src/api', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api')>(),
    loadDepartures: vi.fn(),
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
    vi.mocked(loadDepartures).mockReset()
    vi.mocked(loadRunningTrips).mockReset()
})

describe('the trips that are running on a line', () => {
    it('are renewed as often as the server reads them, and only while the page is in view', async () => {
        vi.mocked(loadRunningTrips).mockResolvedValue(trips)
        const { result } = renderHook(() => useRunningTrips(map, line))

        expect(result.current).toEqual([])
        await wait(0)
        expect(result.current).toBe(trips)

        await wait(LIVE_REFRESH_MS)
        expect(loadRunningTrips).toHaveBeenCalledTimes(2)

        vi.spyOn(document, 'visibilityState', 'get').mockReturnValue('hidden')
        await wait(LIVE_REFRESH_MS * 3)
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

        await wait(TRIPS_EXPIRY_MS - LIVE_REFRESH_MS)
        expect(result.current).toBe(trips)
        await wait(LIVE_REFRESH_MS)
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

describe('the next departures of a stop', () => {
    const departures = [{ tripExternalId: 't' }] as Departure[]

    it('are renewed while it is chosen, and the ones of another stop are not shown in it', async () => {
        vi.mocked(loadDepartures).mockResolvedValueOnce(departures).mockResolvedValueOnce(departures).mockReturnValue(new Promise(() => {}))
        const { result, rerender } = renderHook(({ stopId }) => useDepartures(map, line, stopId), { initialProps: { stopId: 'a' } })
        await wait(0)
        await wait(LIVE_REFRESH_MS)
        expect(result.current).toBe(departures)
        expect(loadDepartures).toHaveBeenCalledTimes(2)

        rerender({ stopId: 'b' })
        await wait(0)
        expect(result.current).toEqual([])
        expect(loadDepartures).toHaveBeenLastCalledWith(map, line, 'b', expect.any(AbortSignal))
    })

    it('go away soon if they stop arriving', async () => {
        vi.mocked(loadDepartures).mockResolvedValueOnce(departures).mockRejectedValue(new Error('caído'))
        const { result } = renderHook(() => useDepartures(map, line, 'a'))
        await wait(DEPARTURES_EXPIRY_MS - LIVE_REFRESH_MS)
        expect(result.current).toBe(departures)

        await wait(LIVE_REFRESH_MS)
        expect(result.current).toEqual([])
    })

    it('are not asked without a stop', async () => {
        renderHook(() => useDepartures(map, line, undefined))
        await wait(REFRESH_MS)

        expect(loadDepartures).not.toHaveBeenCalled()
    })
})
