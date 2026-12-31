import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { loadGeometry, loadMapStops } from '../../src/api/client'
import { CACHE_TTL_MS, cachedGeometry, cachedMapStops, clearMapCache, getGeometry, getMapStops } from '../../src/api/mapCache'

import type { LineFeatureCollection } from '../../src/model'

vi.mock('../../src/api/client', () => ({
    loadGeometry: vi.fn(),
    loadMap: vi.fn(),
    loadMapBySource: vi.fn(),
    loadMapStops: vi.fn(),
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

describe('cached geometries', () => {
    it('requests the geometry only once even if several ask for it at once and serves it from memory later', async () => {
        vi.mocked(loadGeometry).mockResolvedValue(collection(1))

        const [first, second] = await Promise.all([getGeometry('a'), getGeometry('a')])
        const third = await getGeometry('a')

        expect(first).toBe(second)
        expect(third).toBe(first)
        expect(loadGeometry).toHaveBeenCalledOnce()
        expect(cachedGeometry('a')).toBe(first)
    })

    it('requests it again when it expires and when the cache is emptied', async () => {
        vi.mocked(loadGeometry).mockResolvedValueOnce(collection(1)).mockResolvedValueOnce(collection(2)).mockResolvedValueOnce(collection(3))

        await getGeometry('a')
        vi.setSystemTime(new Date(Date.now() + CACHE_TTL_MS + 1))

        expect(cachedGeometry('a')).toBeUndefined()
        expect((await getGeometry('a')).features[0].id).toBe(2)

        clearMapCache()

        expect(cachedGeometry('a')).toBeUndefined()
        expect((await getGeometry('a')).features[0].id).toBe(3)
    })

    it('delivers but does not store what arrives from a request made before the cache was emptied', async () => {
        let finish: (value: LineFeatureCollection) => void = () => undefined
        vi.mocked(loadGeometry).mockReturnValueOnce(new Promise(resolve => { finish = resolve }))

        const pending = getGeometry('a')
        clearMapCache()
        finish(collection(1))

        expect((await pending).features).toHaveLength(1)
        expect(cachedGeometry('a')).toBeUndefined()
    })

    it('does not remember a failure', async () => {
        vi.mocked(loadGeometry).mockRejectedValueOnce(new Error('caído')).mockResolvedValueOnce(collection(1))

        await expect(getGeometry('a')).rejects.toThrow('caído')
        expect((await getGeometry('a')).features).toHaveLength(1)
    })
})

describe('cached stops', () => {
    it('are requested once, apart from the geometry of the same map, until the cache is emptied', async () => {
        const network = { stops: [], lines: [] }
        vi.mocked(loadMapStops).mockResolvedValue(network)
        vi.mocked(loadGeometry).mockResolvedValue(collection(1))

        await Promise.all([getMapStops('a'), getGeometry('a'), getMapStops('a')])

        expect(loadMapStops).toHaveBeenCalledOnce()
        expect(cachedMapStops('a')).toBe(network)

        clearMapCache()

        expect(cachedMapStops('a')).toBeUndefined()
    })
})
