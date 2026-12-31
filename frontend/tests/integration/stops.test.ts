import { afterEach, describe, expect, it, vi } from 'vitest'

import { loadMapStops } from '../../src/api'

const json = (body: unknown) => new Response(JSON.stringify(body))
const signal = () => new AbortController().signal

afterEach(() => {
    vi.unstubAllGlobals()
})

describe('public read of the stops of a map', () => {
    it('requests them without credentials', async () => {
        const network = { stops: [], lines: [] }
        const fetchMock = vi.fn().mockResolvedValueOnce(json(network))
        vi.stubGlobal('fetch', fetchMock)

        expect(await loadMapStops('a/b', signal())).toEqual(network)
        expect(fetchMock.mock.calls[0][0]).toBe('https://api.test/api/v2/maps/a%2Fb/stops')
        expect(fetchMock.mock.calls[0][1].headers).not.toHaveProperty('Authorization')
    })

    it.each([
        ['an empty response', new Response('')],
        ['stops without lines', json({ stops: [] })],
        ['lines without stops', json({ lines: [] })],
    ])('rejects %s', async (_name, response) => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValueOnce(response))

        await expect(loadMapStops('a', signal())).rejects.toThrow('paradas no válidas')
    })
})
