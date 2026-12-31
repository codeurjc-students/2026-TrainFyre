import { afterEach, describe, expect, it, vi } from 'vitest'

import { loadRunningTrips } from '../../src/api'

const json = (body: unknown) => new Response(JSON.stringify(body))
const load = () => loadRunningTrips({ provider: 'renfe', externalId: '10' }, { externalId: 'C 4' }, new AbortController().signal)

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
