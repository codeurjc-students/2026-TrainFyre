import { afterEach, describe, expect, it, vi } from 'vitest'

import { loadGeometry } from '../../src/api'

const json = (body: unknown) => new Response(JSON.stringify(body))
const signal = () => new AbortController().signal

afterEach(() => {
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
})

describe('public read of the geometry of a map', () => {
    it('requests it as GeoJSON and without credentials', async () => {
        const collection = { type: 'FeatureCollection', features: [] }
        const fetchMock = vi.fn().mockResolvedValueOnce(json(collection))
        vi.stubGlobal('fetch', fetchMock)

        const result = await loadGeometry('a/b', signal())

        expect(result).toEqual(collection)
        expect(fetchMock.mock.calls[0][0]).toBe('https://api.test/api/v2/maps/a%2Fb/geometry')
        expect(fetchMock.mock.calls[0][1].headers).toEqual({ Accept: 'application/geo+json' })
    })

    it.each([
        ['an empty response', new Response('')],
        ['something that is not a collection', json({ type: 'Feature' })],
        ['a collection without items', json({ type: 'FeatureCollection' })],
    ])('rejects %s', async (_name, response) => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValueOnce(response))

        await expect(loadGeometry('a', signal())).rejects.toThrow('trazado no válido')
    })
})
