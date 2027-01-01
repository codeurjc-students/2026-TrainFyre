import { afterEach, describe, expect, it, vi } from 'vitest'

import { loadMap, loadMapBySource, loadMapSummaryPage } from '../../src/api'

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
const signal = () => new AbortController().signal

afterEach(() => {
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
})

describe('public reads of maps', () => {
    it('reads a page of metadata without credentials', async () => {
        const fetchMock = vi.fn().mockResolvedValueOnce(json({ content: [summary('a')], page: 1, hasNext: true }))
        vi.stubGlobal('fetch', fetchMock)

        const page = await loadMapSummaryPage(1, signal())

        expect(page.content.map(map => map.id)).toEqual(['a'])
        expect(page.hasNext).toBe(true)
        expect(fetchMock.mock.calls[0][0]).toBe('https://api.test/api/v2/maps?page=1&size=2')
        expect(fetchMock.mock.calls[0][1].headers as object).not.toHaveProperty('Authorization')
    })

    it('reads only the maps of some lines', async () => {
        const fetchMock = vi.fn().mockResolvedValueOnce(json({ content: [], page: 0, hasNext: false }))
        vi.stubGlobal('fetch', fetchMock)

        await loadMapSummaryPage(0, signal(), [7, 12])

        expect(fetchMock.mock.calls[0][0]).toBe('https://api.test/api/v2/maps?page=0&size=2&lineId=7&lineId=12')
    })

    it('reads a map with its lines by id', async () => {
        const fetchMock = vi.fn().mockResolvedValueOnce(json({ ...summary('a'), lines: [{ id: 1 }] }))
        vi.stubGlobal('fetch', fetchMock)

        const map = await loadMap('a/b', signal())

        expect(map.lines).toHaveLength(1)
        expect(fetchMock.mock.calls[0][0]).toBe('https://api.test/api/v2/maps/a%2Fb')
        expect(fetchMock.mock.calls[0][1].headers as object).not.toHaveProperty('Authorization')
    })

    it('reads a map with its lines by provider and external identifier', async () => {
        const fetchMock = vi.fn().mockResolvedValueOnce(json({ ...summary('a'), lines: [] }))
        vi.stubGlobal('fetch', fetchMock)

        await loadMapBySource('seed one', 'ext/1', signal())

        expect(fetchMock.mock.calls[0][0]).toBe('https://api.test/api/v2/maps/sources/seed%20one/ext%2F1')
        expect(fetchMock.mock.calls[0][1].headers as object).not.toHaveProperty('Authorization')
    })

    it.each([
        ['a list without content', () => loadMapSummaryPage(0, signal()), json({ page: 0, hasNext: false }), 'listado de mapas no válido'],
        ['a map without lines', () => loadMap('a', signal()), json(summary('a')), 'mapa sin líneas válidas'],
        ['a map by source without lines', () => loadMapBySource('seed', 'a', signal()), json(summary('a')), 'mapa sin líneas válidas'],
    ])('rejects %s', async (_name, call, response, message) => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValueOnce(response))

        await expect(call()).rejects.toThrow(message)
    })
})
