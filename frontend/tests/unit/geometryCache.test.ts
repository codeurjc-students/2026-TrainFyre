import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { loadGeometry } from '../../src/api/client'
import { CACHE_TTL_MS, cachedGeometry, clearMapCache, getGeometry } from '../../src/api/mapCache'

import type { LineFeatureCollection } from '../../src/model'

vi.mock('../../src/api/client', () => ({
    loadGeometry: vi.fn(),
    loadMap: vi.fn(),
    loadMapBySource: vi.fn(),
    loadMapSummaryPage: vi.fn(),
}))

const collection = (id: number): LineFeatureCollection => ({
    type: 'FeatureCollection',
    features: [{
        type: 'Feature',
        id,
        properties: { lineId: id, externalId: `L${id}`, shortName: `L${id}`, longName: 'A - B', type: 'METRO', color: '004B8D', textColor: 'FFFFFF' },
        geometry: { type: 'MultiLineString', coordinates: [[[-3.7, 40.4], [-3.6, 40.5]]] },
    }],
})

beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date('2026-12-01T10:00:00Z'))
})

afterEach(() => {
    clearMapCache()
    vi.resetAllMocks()
    vi.useRealTimers()
})

describe('trazados en caché', () => {
    it('pide el trazado una sola vez aunque lo pidan varias a la vez y lo sirve de memoria después', async () => {
        vi.mocked(loadGeometry).mockResolvedValue(collection(1))

        const [first, second] = await Promise.all([getGeometry('a'), getGeometry('a')])
        const third = await getGeometry('a')

        expect(first).toBe(second)
        expect(third).toBe(first)
        expect(loadGeometry).toHaveBeenCalledOnce()
        expect(cachedGeometry('a')).toBe(first)
    })

    it('lo vuelve a pedir cuando caduca y al vaciar la caché', async () => {
        vi.mocked(loadGeometry).mockResolvedValueOnce(collection(1)).mockResolvedValueOnce(collection(2)).mockResolvedValueOnce(collection(3))

        await getGeometry('a')
        vi.setSystemTime(new Date(Date.now() + CACHE_TTL_MS + 1))

        expect(cachedGeometry('a')).toBeUndefined()
        expect((await getGeometry('a')).features[0].id).toBe(2)

        clearMapCache()

        expect(cachedGeometry('a')).toBeUndefined()
        expect((await getGeometry('a')).features[0].id).toBe(3)
    })

    it('entrega pero no guarda lo que llega de una petición anterior a vaciar la caché', async () => {
        let finish: (value: LineFeatureCollection) => void = () => undefined
        vi.mocked(loadGeometry).mockReturnValueOnce(new Promise(resolve => { finish = resolve }))

        const pending = getGeometry('a')
        clearMapCache()
        finish(collection(1))

        expect((await pending).features).toHaveLength(1)
        expect(cachedGeometry('a')).toBeUndefined()
    })

    it('no recuerda un fallo', async () => {
        vi.mocked(loadGeometry).mockRejectedValueOnce(new Error('caído')).mockResolvedValueOnce(collection(1))

        await expect(getGeometry('a')).rejects.toThrow('caído')
        expect((await getGeometry('a')).features).toHaveLength(1)
    })
})
