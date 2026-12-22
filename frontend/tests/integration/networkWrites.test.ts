import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { ApiError, cachedMap, clearMapCache, getMap, logout, networkApi } from '../../src/api'
import { publishSession } from '../../src/api/session'

import type { LineInput, MapInput } from '../../src/model'

const metadata: MapInput = { provider: 'seed', externalId: '1', name: 'Metro', timezone: 'Europe/Madrid', country: 'ES', website: null }
const line: LineInput = { externalId: 'L1', name: { shortName: 'L1', longName: null }, type: 'METRO', colors: { color: '004B8D', textColor: 'FFFFFF' } }
const MAP_ID = '11111111-1111-4111-8111-111111111111'

const json = (body: unknown, status = 200) => new Response(JSON.stringify(body), { status })
const empty = (status = 204) => new Response(null, { status })

beforeEach(() => {
    publishSession({
        id: '00000000-0000-4000-8000-000000000001',
        token: 'token',
        deadline: Date.now() + 60_000,
        user: { email: 'admin@trainfyre.test', roles: ['ADMIN'], alertSubscriptions: [] },
    })
})

afterEach(() => {
    logout('')
    clearMapCache()
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
})

function call(fetchMock: ReturnType<typeof vi.fn>, index = 0) {
    const [url, init] = fetchMock.mock.calls[index] as [string, RequestInit]

    return { url, method: init.method, body: init.body ? JSON.parse(String(init.body)) : undefined, headers: init.headers as Record<string, string> }
}

describe('writes of maps and lines', () => {
    it('creates a map with its lines and returns its identifier', async () => {
        const fetchMock = vi.fn().mockResolvedValue(json(MAP_ID, 201))

        vi.stubGlobal('fetch', fetchMock)

        await expect(networkApi.createMap(metadata, [line])).resolves.toBe(MAP_ID)

        expect(call(fetchMock)).toMatchObject({
            url: 'https://api.test/api/v2/maps',
            method: 'POST',
            body: { metadata, lines: [line] },
            headers: { Authorization: 'Bearer token' },
        })
    })

    it('creates a map without lines if they are not given', async () => {
        const fetchMock = vi.fn().mockResolvedValue(json(MAP_ID, 201))

        vi.stubGlobal('fetch', fetchMock)
        await networkApi.createMap(metadata)

        expect(call(fetchMock).body.lines).toEqual([])
    })

    it('updates and deletes a map by its id', async () => {
        const fetchMock = vi.fn().mockResolvedValue(empty())

        vi.stubGlobal('fetch', fetchMock)
        await networkApi.updateMap(MAP_ID, metadata)
        await networkApi.deleteMap(MAP_ID)

        expect(call(fetchMock, 0)).toMatchObject({ url: `https://api.test/api/v2/maps/${MAP_ID}`, method: 'PUT', body: metadata })
        expect(call(fetchMock, 1)).toMatchObject({ url: `https://api.test/api/v2/maps/${MAP_ID}`, method: 'DELETE' })
    })

    it('creates, changes and deletes a line of a map', async () => {
        const fetchMock = vi.fn().mockResolvedValue(empty())

        vi.stubGlobal('fetch', fetchMock)
        await networkApi.createLine(MAP_ID, line)
        await networkApi.updateLine(MAP_ID, 7, { type: 'BUS' })
        await networkApi.deleteLine(MAP_ID, 7)

        expect(call(fetchMock, 0)).toMatchObject({ url: `https://api.test/api/v2/maps/${MAP_ID}/lines`, method: 'POST', body: line })
        expect(call(fetchMock, 1)).toMatchObject({ url: `https://api.test/api/v2/maps/${MAP_ID}/lines/7`, method: 'PATCH', body: { type: 'BUS' } })
        expect(call(fetchMock, 2)).toMatchObject({ url: `https://api.test/api/v2/maps/${MAP_ID}/lines/7`, method: 'DELETE' })
    })

    it('after each correct write it empties the map cache', async () => {
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(json({ id: MAP_ID, provider: 'seed', externalId: '1', name: 'Metro', timezone: 'UTC', country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z', lines: [] }))
            .mockResolvedValueOnce(empty())

        vi.stubGlobal('fetch', fetchMock)
        await getMap(MAP_ID)

        expect(cachedMap(MAP_ID)).toBeDefined()

        await networkApi.deleteMap(MAP_ID)

        expect(cachedMap(MAP_ID)).toBeUndefined()
    })

    it('if the write fails it does not touch the cache and explains the error in Spanish', async () => {
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(json({ id: MAP_ID, provider: 'seed', externalId: '1', name: 'Metro', timezone: 'UTC', country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z', lines: [] }))
            .mockResolvedValueOnce(json({ detail: 'a map with source seed/1 already exists' }, 409))

        vi.stubGlobal('fetch', fetchMock)
        await getMap(MAP_ID)

        const failure = await networkApi.createMap(metadata).catch((error: unknown) => error)

        expect(failure).toBeInstanceOf(ApiError)
        expect(failure).toMatchObject({ status: 409, message: 'Ya hay un mapa con ese proveedor y ese identificador.', detail: 'a map with source seed/1 already exists' })
        expect(cachedMap(MAP_ID)).toBeDefined()
    })

    it.each([
        ['deleting a map that no longer exists', () => networkApi.deleteMap(MAP_ID), json({ detail: 'no map with id x exists' }, 404), 'Ese mapa o esa línea ya no existe.'],
        ['a time zone that the server rejects', () => networkApi.updateMap(MAP_ID, metadata), json({ detail: 'Unknown time-zone ID' }, 400), 'La zona horaria no es válida. Elige una de la lista.'],
        ['a server error', () => networkApi.deleteLine(MAP_ID, 1), json({}, 500), 'Algo ha fallado de nuestro lado. Inténtalo de nuevo en unos minutos.'],
    ])('translates %s', async (_name, run, response, message) => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(response))

        await expect(run()).rejects.toMatchObject({ message })
    })

    it('a failure that does not come from the API is propagated as it is', async () => {
        vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))

        await expect(networkApi.deleteMap(MAP_ID)).rejects.toMatchObject({ status: 0 })
    })

    it('without a session it asks to sign in', async () => {
        logout('')

        await expect(networkApi.deleteMap(MAP_ID)).rejects.toMatchObject({ status: 401 })
    })
})

describe('technical text of the errors', () => {
    it('keeps the detail that the server sends when it is a text', async () => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json({ detail: 'texto técnico' }, 418)))

        await expect(networkApi.deleteMap(MAP_ID)).rejects.toMatchObject({ detail: 'texto técnico' })
    })

    it.each([[json({ detail: 5 }, 418)], [json('texto', 418)], [json(null, 418)], [json({}, 418)]])('ignores a body without a text detail', async response => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(response))

        await expect(networkApi.deleteMap(MAP_ID)).rejects.toMatchObject({ detail: undefined })
    })
})
