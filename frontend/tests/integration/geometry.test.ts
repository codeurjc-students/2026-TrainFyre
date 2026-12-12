import { afterEach, describe, expect, it, vi } from 'vitest'

import { loadGeometry } from '../../src/api'

const json = (body: unknown) => new Response(JSON.stringify(body))
const signal = () => new AbortController().signal

afterEach(() => {
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
})

describe('lectura pública del trazado de un mapa', () => {
    it('lo pide como GeoJSON y sin credenciales', async () => {
        const collection = { type: 'FeatureCollection', features: [] }
        const fetchMock = vi.fn().mockResolvedValueOnce(json(collection))
        vi.stubGlobal('fetch', fetchMock)

        const result = await loadGeometry('a/b', signal())

        expect(result).toEqual(collection)
        expect(fetchMock.mock.calls[0][0]).toBe('https://api.test/api/v2/maps/a%2Fb/geometry')
        expect(fetchMock.mock.calls[0][1].headers).toEqual({ Accept: 'application/geo+json' })
    })

    it.each([
        ['una respuesta vacía', new Response('')],
        ['algo que no es una colección', json({ type: 'Feature' })],
        ['una colección sin elementos', json({ type: 'FeatureCollection' })],
    ])('rechaza %s', async (_name, response) => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValueOnce(response))

        await expect(loadGeometry('a', signal())).rejects.toThrow('trazado no válido')
    })
})
