import { afterEach, describe, expect, it, vi } from 'vitest'

import { loadNetwork } from '../../src/api'

const summary = (id: string) => ({
    id,
    provider: 'seed',
    externalId: id,
    name: `Mapa ${id}`,
    timezone: 'Europe/Madrid',
    country: 'ES',
    website: null,
    lastUpdatedAt: '2026-10-02T00:00:00Z',
})

const json = (body: unknown) => new Response(JSON.stringify(body))

afterEach(() => {
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
})

describe('carga de la red (lecturas públicas)', () => {
    it('lee todas las páginas de mapas y las líneas de cada uno sin credenciales', async () => {
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(json({ content: [summary('a')], page: 0, hasNext: true }))
            .mockResolvedValueOnce(json({ content: [summary('b')], page: 1, hasNext: false }))
            .mockResolvedValueOnce(json({ ...summary('a'), lines: [{ id: 1 }] }))
            .mockResolvedValueOnce(json({ ...summary('b'), lines: [] }))
        vi.stubGlobal('fetch', fetchMock)

        const maps = await loadNetwork(new AbortController().signal)

        expect(maps.map(map => map.id)).toEqual(['a', 'b'])
        expect(fetchMock.mock.calls.map(call => call[0])).toEqual([
            'https://api.test/api/v2/maps?page=0&size=2',
            'https://api.test/api/v2/maps?page=1&size=2',
            'https://api.test/api/v2/maps/a',
            'https://api.test/api/v2/maps/b',
        ])
        expect(fetchMock.mock.calls.every(call => !('Authorization' in (call[1].headers as object)))).toBe(true)
    })

    it('se detiene si una página llega vacía aunque diga que hay más', async () => {
        const fetchMock = vi.fn().mockResolvedValueOnce(json({ content: [], page: 0, hasNext: true }))
        vi.stubGlobal('fetch', fetchMock)

        await expect(loadNetwork(new AbortController().signal)).resolves.toEqual([])
        expect(fetchMock).toHaveBeenCalledOnce()
    })

    it.each([
        ['un listado sin contenido', [json({ page: 0, hasNext: false })], 'listado de mapas no válido'],
        [
            'un mapa sin líneas',
            [json({ content: [summary('a')], page: 0, hasNext: false }), json(summary('a'))],
            'mapa sin líneas válidas',
        ],
    ])('rechaza %s', async (_name, responses, message) => {
        const fetchMock = vi.fn()

        for (const response of responses) fetchMock.mockResolvedValueOnce(response)

        vi.stubGlobal('fetch', fetchMock)

        await expect(loadNetwork(new AbortController().signal)).rejects.toThrow(message)
    })
})
