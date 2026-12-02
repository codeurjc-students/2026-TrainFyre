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
        user: { username: 'admin', roles: ['ADMIN'], alertSubscriptions: [] },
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

describe('escrituras de mapas y líneas', () => {
    it('crea un mapa con sus líneas y devuelve su identificador', async () => {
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

    it('crea un mapa sin líneas si no se dan', async () => {
        const fetchMock = vi.fn().mockResolvedValue(json(MAP_ID, 201))

        vi.stubGlobal('fetch', fetchMock)
        await networkApi.createMap(metadata)

        expect(call(fetchMock).body.lines).toEqual([])
    })

    it('actualiza y borra un mapa por su id', async () => {
        const fetchMock = vi.fn().mockResolvedValue(empty())

        vi.stubGlobal('fetch', fetchMock)
        await networkApi.updateMap(MAP_ID, metadata)
        await networkApi.deleteMap(MAP_ID)

        expect(call(fetchMock, 0)).toMatchObject({ url: `https://api.test/api/v2/maps/${MAP_ID}`, method: 'PUT', body: metadata })
        expect(call(fetchMock, 1)).toMatchObject({ url: `https://api.test/api/v2/maps/${MAP_ID}`, method: 'DELETE' })
    })

    it('crea, cambia y borra una línea de un mapa', async () => {
        const fetchMock = vi.fn().mockResolvedValue(empty())

        vi.stubGlobal('fetch', fetchMock)
        await networkApi.createLine(MAP_ID, line)
        await networkApi.updateLine(MAP_ID, 7, { type: 'BUS' })
        await networkApi.deleteLine(MAP_ID, 7)

        expect(call(fetchMock, 0)).toMatchObject({ url: `https://api.test/api/v2/maps/${MAP_ID}/lines`, method: 'POST', body: line })
        expect(call(fetchMock, 1)).toMatchObject({ url: `https://api.test/api/v2/maps/${MAP_ID}/lines/7`, method: 'PATCH', body: { type: 'BUS' } })
        expect(call(fetchMock, 2)).toMatchObject({ url: `https://api.test/api/v2/maps/${MAP_ID}/lines/7`, method: 'DELETE' })
    })

    it('tras cada escritura correcta vacía la caché de mapas', async () => {
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(json({ id: MAP_ID, provider: 'seed', externalId: '1', name: 'Metro', timezone: 'UTC', country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z', lines: [] }))
            .mockResolvedValueOnce(empty())

        vi.stubGlobal('fetch', fetchMock)
        await getMap(MAP_ID)

        expect(cachedMap(MAP_ID)).toBeDefined()

        await networkApi.deleteMap(MAP_ID)

        expect(cachedMap(MAP_ID)).toBeUndefined()
    })

    it('si la escritura falla no toca la caché y explica el error en español', async () => {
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
        ['borrar un mapa que ya no existe', () => networkApi.deleteMap(MAP_ID), json({ detail: 'no map with id x exists' }, 404), 'Ese mapa o esa línea ya no existe.'],
        ['una zona horaria que el servidor rechaza', () => networkApi.updateMap(MAP_ID, metadata), json({ detail: 'Unknown time-zone ID' }, 400), 'La zona horaria no es válida. Elige una de la lista.'],
        ['un error del servidor', () => networkApi.deleteLine(MAP_ID, 1), json({}, 500), 'El backend no pudo completar la operación. Comprueba su estado antes de reintentar.'],
    ])('traduce %s', async (_name, run, response, message) => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(response))

        await expect(run()).rejects.toMatchObject({ message })
    })

    it('un fallo que no viene de la API se propaga tal cual', async () => {
        vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))

        await expect(networkApi.deleteMap(MAP_ID)).rejects.toMatchObject({ status: 0 })
    })

    it('sin sesión pide iniciarla', async () => {
        logout('')

        await expect(networkApi.deleteMap(MAP_ID)).rejects.toMatchObject({ status: 401 })
    })
})

describe('texto técnico de los errores', () => {
    it('conserva el detalle que envía el servidor cuando es un texto', async () => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json({ detail: 'texto técnico' }, 418)))

        await expect(networkApi.deleteMap(MAP_ID)).rejects.toMatchObject({ detail: 'texto técnico' })
    })

    it.each([[json({ detail: 5 }, 418)], [json('texto', 418)], [json(null, 418)], [json({}, 418)]])('ignora un cuerpo sin detalle de texto', async response => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(response))

        await expect(networkApi.deleteMap(MAP_ID)).rejects.toMatchObject({ detail: undefined })
    })
})
