import { afterEach, describe, expect, it, vi } from 'vitest'

import { loadDepartures, loadRunningTrips } from '../../src/api'

const json = (body: unknown) => new Response(JSON.stringify(body))
const map = { provider: 'renfe', externalId: '10' }
const line = { externalId: 'C 4' }
const load = () => loadRunningTrips(map, line, new AbortController().signal)
const loadNext = () => loadDepartures(map, line, '18000', new AbortController().signal)

afterEach(() => {
    vi.unstubAllGlobals()
})

describe('public read of the trips that are running on a line', () => {
    it('requests the ones of the line without credentials', async () => {
        const trips = [{ tripExternalId: 't', stopExternalIds: ['a'], status: 'STOPPED', seenAt: '2026-12-31T10:00:00Z' }]
        const fetchMock = vi.fn().mockResolvedValueOnce(json(trips))
        vi.stubGlobal('fetch', fetchMock)

        expect(await load()).toEqual(trips)
        expect(fetchMock.mock.calls[0][0]).toBe('https://api.test/api/v2/trips/running?provider=renfe&mapExternalId=10&lineExternalId=C+4')
        expect(fetchMock.mock.calls[0][1].headers).not.toHaveProperty('Authorization')
    })

    it.each([
        ['an empty response', new Response('')],
        ['what is not a list', json({ content: [] })],
        ['a trip without stops', json([{ tripExternalId: 't' }])],
        ['a hole in the list', json([null])],
    ])('rejects %s', async (_name, response) => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValueOnce(response))

        await expect(load()).rejects.toThrow('viajes no válidos')
    })
})

describe('public read of what leaves a stop of a line next', () => {
    it('requests it without credentials', async () => {
        const departures = [{ tripExternalId: 't', stopExternalIds: ['18000', 'a'], stop: 0, plannedAt: '2026-12-31T10:00:00Z', expectedAt: '2026-12-31T10:00:00Z', status: 'SCHEDULED' }]
        const fetchMock = vi.fn().mockResolvedValueOnce(json(departures))
        vi.stubGlobal('fetch', fetchMock)

        expect(await loadNext()).toEqual(departures)
        expect(fetchMock.mock.calls[0][0]).toBe('https://api.test/api/v2/trips/departures?provider=renfe&mapExternalId=10&lineExternalId=C+4&stopExternalId=18000')
        expect(fetchMock.mock.calls[0][1].headers).not.toHaveProperty('Authorization')
    })

    it('rejects what is not a list of departures', async () => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValueOnce(json([{ tripExternalId: 't' }])))

        await expect(loadNext()).rejects.toThrow('viajes no válidos')
    })
})
