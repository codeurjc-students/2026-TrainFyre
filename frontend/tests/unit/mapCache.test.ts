import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import {
    CACHE_TTL_MS,
    cachedLine,
    cachedLineBySource,
    cachedMap,
    catalogComplete,
    catalogSnapshot,
    clearMapCache,
    getMap,
    getMapBySource,
    loadFirstSummaries,
    mapCacheVersion,
    getMapsOfLines,
    resolveLines,
    subscribeMapCache,
} from '../../src/api/mapCache'
import { loadMap, loadMapBySource, loadMapSummaryPage } from '../../src/api/client'

import type { NetworkLine, TransportMap, TransportMapSummary } from '../../src/model'

vi.mock('../../src/api/client', () => ({
    loadMap: vi.fn(),
    loadMapBySource: vi.fn(),
    loadMapSummaryPage: vi.fn(),
}))

const START = new Date('2026-12-01T10:00:00Z')

function line(id: number, externalId: string): NetworkLine {
    return { id, externalId, shortName: `L${id}`, longName: `Línea ${id}: A - B`, type: 'METRO', color: '004B8D', textColor: 'FFFFFF' }
}

function summary(id: string, externalId = id): TransportMapSummary {
    return { id, provider: 'seed', externalId, name: `Mapa ${id}`, timezone: 'Europe/Madrid', country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z' }
}

function full(id: string, lines: NetworkLine[], externalId = id): TransportMap {
    return { ...summary(id, externalId), lines }
}

const slice = (content: TransportMapSummary[], hasNext: boolean, page = 0) => ({ content, page, hasNext })

beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(START)
})

afterEach(() => {
    clearMapCache()
    vi.resetAllMocks()
    vi.useRealTimers()
})

describe('complete maps in the cache', () => {
    it('requests a map only once and serves it from memory the next times', async () => {
        vi.mocked(loadMap).mockResolvedValue(full('a', [line(1, '101')]))

        const first = await getMap('a')
        const second = await getMap('a')

        expect(second).toBe(first)
        expect(loadMap).toHaveBeenCalledOnce()
        expect(cachedMap('a')).toBe(first)
    })

    it('shares a single request among whoever asks for it at once', async () => {
        vi.mocked(loadMap).mockResolvedValue(full('a', []))

        const [one, two] = await Promise.all([getMap('a'), getMap('a')])

        expect(one).toBe(two)
        expect(loadMap).toHaveBeenCalledOnce()
    })

    it('does not remember errors: the next attempt requests it again', async () => {
        vi.mocked(loadMap).mockRejectedValueOnce(new Error('sin conexión')).mockResolvedValueOnce(full('a', []))

        await expect(getMap('a')).rejects.toThrow('sin conexión')
        expect(cachedMap('a')).toBeUndefined()
        await expect(getMap('a')).resolves.toMatchObject({ id: 'a' })
        expect(loadMap).toHaveBeenCalledTimes(2)
    })

    it('expires after ten minutes', async () => {
        vi.mocked(loadMap).mockResolvedValue(full('a', [line(1, '101')]))

        await getMap('a')
        vi.setSystemTime(START.getTime() + CACHE_TTL_MS - 1)

        expect(cachedMap('a')).toBeDefined()
        expect(cachedLine(1)).toBeDefined()

        vi.setSystemTime(START.getTime() + CACHE_TTL_MS)

        expect(cachedMap('a')).toBeUndefined()
        expect(cachedLine(1)).toBeUndefined()

        await getMap('a')

        expect(loadMap).toHaveBeenCalledTimes(2)
    })

    it('is emptied whole and notifies whoever listens', async () => {
        vi.mocked(loadMap).mockResolvedValue(full('a', [line(1, '101')]))
        const listener = vi.fn()
        const stop = subscribeMapCache(listener)

        await getMap('a')
        listener.mockClear()
        const before = mapCacheVersion()

        clearMapCache()

        expect(listener).toHaveBeenCalledOnce()
        expect(mapCacheVersion()).toBe(before + 1)
        expect(cachedMap('a')).toBeUndefined()
        expect(cachedLine(1)).toBeUndefined()

        stop()
        listener.mockClear()
        await getMap('a')

        expect(listener).not.toHaveBeenCalled()
    })

    it('does not store what arrives from a request started before the cache was emptied', async () => {
        let finish: (map: TransportMap) => void = () => undefined

        vi.mocked(loadMap).mockReturnValueOnce(new Promise(resolve => { finish = resolve }))

        const pending = getMap('a')

        clearMapCache()
        finish(full('a', []))

        await expect(pending).resolves.toMatchObject({ id: 'a' })
        expect(cachedMap('a')).toBeUndefined()
    })
})

describe('maps by their source', () => {
    it('requests them by provider and external identifier and leaves them available by id', async () => {
        vi.mocked(loadMapBySource).mockResolvedValue(full('a', [line(1, '101')], 'ext-a'))

        const map = await getMapBySource('seed', 'ext-a')

        expect(loadMapBySource).toHaveBeenCalledWith('seed', 'ext-a', expect.any(AbortSignal))
        await expect(getMapBySource('seed', 'ext-a')).resolves.toBe(map)
        await expect(getMap('a')).resolves.toBe(map)
        expect(loadMapBySource).toHaveBeenCalledOnce()
        expect(loadMap).not.toHaveBeenCalled()
    })

    it('reuses a map that already arrived by id', async () => {
        vi.mocked(loadMap).mockResolvedValue(full('a', [], 'ext-a'))

        await getMap('a')
        await getMapBySource('seed', 'ext-a')

        expect(loadMapBySource).not.toHaveBeenCalled()
    })

    it('requests again if the map of that source expired', async () => {
        vi.mocked(loadMapBySource).mockResolvedValue(full('a', [], 'ext-a'))

        await getMapBySource('seed', 'ext-a')
        vi.setSystemTime(START.getTime() + CACHE_TTL_MS)
        await getMapBySource('seed', 'ext-a')

        expect(loadMapBySource).toHaveBeenCalledTimes(2)
    })
})

describe('line index', () => {
    it('is filled with each stored map, by numeric id and by source', async () => {
        const l1 = line(1, '101')

        vi.mocked(loadMap).mockResolvedValue(full('a', [l1], 'ext-a'))
        await getMap('a')

        expect(cachedLine(1)).toBe(l1)
        expect(cachedLineBySource('seed', 'ext-a', '101')).toBe(l1)
        expect(cachedLine(2)).toBeUndefined()
        expect(cachedLineBySource('seed', 'ext-a', '999')).toBeUndefined()
        expect(cachedLineBySource('seed', 'otro', '101')).toBeUndefined()
    })
})

describe('paged list of metadata', () => {
    it('returns the first page without waiting for the others, which go on in the background', async () => {
        let second: (value: ReturnType<typeof slice>) => void = () => undefined

        vi.mocked(loadMapSummaryPage)
            .mockResolvedValueOnce(slice([summary('a')], true))
            .mockReturnValueOnce(new Promise(resolve => { second = resolve }))

        const first = await loadFirstSummaries()

        expect(first.map(map => map.id)).toEqual(['a'])
        expect(catalogComplete()).toBe(false)

        const listener = vi.fn()
        const stop = subscribeMapCache(listener)

        second(slice([summary('b')], false, 1))
        await vi.waitFor(() => expect(catalogComplete()).toBe(true))

        stop()

        expect(catalogSnapshot().map(map => map.id)).toEqual(['a', 'b'])
        expect(listener).toHaveBeenCalled()
        expect(loadMapSummaryPage).toHaveBeenNthCalledWith(1, 0, expect.any(AbortSignal))
        expect(loadMapSummaryPage).toHaveBeenNthCalledWith(2, 1, expect.any(AbortSignal))
    })

    it('does not request again what it already has and gives the same result until another page arrives', async () => {
        vi.mocked(loadMapSummaryPage).mockResolvedValue(slice([summary('a')], false))

        await loadFirstSummaries()
        const snapshot = catalogSnapshot()
        await loadFirstSummaries()

        expect(loadMapSummaryPage).toHaveBeenCalledOnce()
        expect(catalogSnapshot()).toBe(snapshot)
    })

    it('stops if a page arrives empty even if it says that there are more', async () => {
        vi.mocked(loadMapSummaryPage).mockResolvedValue(slice([], true))

        await expect(loadFirstSummaries()).resolves.toEqual([])

        expect(catalogComplete()).toBe(true)
        expect(loadMapSummaryPage).toHaveBeenCalledOnce()
    })

    it('if the first page fails, it fails; if a later one fails, it keeps what was downloaded and resumes', async () => {
        vi.mocked(loadMapSummaryPage).mockRejectedValueOnce(new Error('sin conexión'))

        await expect(loadFirstSummaries()).rejects.toThrow('sin conexión')
        expect(catalogSnapshot()).toEqual([])

        vi.mocked(loadMapSummaryPage)
            .mockResolvedValueOnce(slice([summary('a')], true))
            .mockRejectedValueOnce(new Error('se cortó'))
            .mockResolvedValueOnce(slice([summary('b')], false, 1))

        await expect(loadFirstSummaries()).resolves.toHaveLength(1)
        await vi.waitFor(() => expect(loadMapSummaryPage).toHaveBeenCalledTimes(3))
        // Lets the failed download finish cleaning up before resuming.
        await new Promise(resolve => setTimeout(resolve))
        expect(catalogSnapshot().map(map => map.id)).toEqual(['a'])
        expect(catalogComplete()).toBe(false)

        await loadFirstSummaries()
        await vi.waitFor(() => expect(catalogComplete()).toBe(true))

        expect(catalogSnapshot().map(map => map.id)).toEqual(['a', 'b'])
    })

    it('expires after ten minutes and is requested again from the start', async () => {
        vi.mocked(loadMapSummaryPage).mockResolvedValue(slice([summary('a')], false))

        await loadFirstSummaries()
        vi.setSystemTime(START.getTime() + CACHE_TTL_MS)

        expect(catalogSnapshot()).toEqual([])
        expect(catalogComplete()).toBe(false)

        await loadFirstSummaries()

        expect(loadMapSummaryPage).toHaveBeenCalledTimes(2)
    })

    it('a half-finished list that is still downloading does not expire, and a stopped one does', async () => {
        let second: (value: ReturnType<typeof slice>) => void = () => undefined

        vi.mocked(loadMapSummaryPage)
            .mockResolvedValueOnce(slice([summary('a')], true))
            .mockReturnValueOnce(new Promise(resolve => { second = resolve }))

        await loadFirstSummaries()
        vi.setSystemTime(START.getTime() + CACHE_TTL_MS)

        expect(catalogSnapshot().map(map => map.id)).toEqual(['a'])

        second(slice([summary('b')], false, 1))
        await vi.waitFor(() => expect(catalogComplete()).toBe(false))
    })

    it('whoever waits for the first page keeps waiting if the cache changes without it having arrived', async () => {
        let first: (value: ReturnType<typeof slice>) => void = () => undefined

        vi.mocked(loadMap).mockResolvedValue(full('x', []))
        vi.mocked(loadMapSummaryPage).mockReturnValueOnce(new Promise(resolve => { first = resolve }))

        const pending = loadFirstSummaries()

        // A complete map that reaches the cache notifies the listeners, but the first page is not there yet.
        await getMap('x')
        let settled = false

        void pending.then(() => { settled = true })
        await Promise.resolve()

        expect(settled).toBe(false)

        first(slice([summary('a')], false))

        await expect(pending).resolves.toHaveLength(1)
    })

    it('the failures of later pages do not break what was already downloaded, even if tried again', async () => {
        vi.mocked(loadMapSummaryPage)
            .mockResolvedValueOnce(slice([summary('a')], true))
            .mockRejectedValue(new Error('se cortó'))

        await loadFirstSummaries()
        await vi.waitFor(() => expect(loadMapSummaryPage).toHaveBeenCalledTimes(2))
        await new Promise(resolve => setTimeout(resolve))
        await expect(loadFirstSummaries()).resolves.toHaveLength(1)
        await vi.waitFor(() => expect(loadMapSummaryPage).toHaveBeenCalledTimes(3))

        expect(catalogSnapshot().map(map => map.id)).toEqual(['a'])
    })

    it('propagates as an error what is not an Error if the first page fails', async () => {
        vi.mocked(loadMapSummaryPage).mockRejectedValue('raro')

        await expect(loadFirstSummaries()).rejects.toThrow('raro')
    })

    it('emptying the cache halfway through the download discards it', async () => {
        let first: (value: ReturnType<typeof slice>) => void = () => undefined

        vi.mocked(loadMapSummaryPage).mockReturnValueOnce(new Promise(resolve => { first = resolve }))

        const pending = loadFirstSummaries().catch(() => undefined)

        clearMapCache()
        first(slice([summary('a')], true))
        await pending

        expect(catalogSnapshot()).toEqual([])
    })
})

describe('search of lines by their identifier', () => {
    it('requests nothing if all of them are already in the cache', async () => {
        vi.mocked(loadMap).mockResolvedValue(full('a', [line(1, '101')]))
        await getMap('a')

        await resolveLines([1])

        expect(loadMapSummaryPage).not.toHaveBeenCalled()
        expect(loadMap).toHaveBeenCalledOnce()
    })

    it('scans the maps 3 at a time, without repeating, until it finds all the pending ones', async () => {
        const maps = ['a', 'b', 'c', 'd', 'e'].map(id => full(id, [line(id.charCodeAt(0), id)]))

        vi.mocked(loadMapSummaryPage)
            .mockResolvedValueOnce(slice(maps.slice(0, 2), true))
            .mockResolvedValueOnce(slice(maps.slice(2), false, 1))
        vi.mocked(loadMap).mockImplementation(async id => maps.find(map => map.id === id)!)

        await resolveLines([maps[1].lines[0].id, maps[3].lines[0].id])

        expect(cachedLine(maps[1].lines[0].id)).toBeDefined()
        expect(cachedLine(maps[3].lines[0].id)).toBeDefined()
        // With the first batch (a, b, c) it finds the one of b; the one of d requests the second page and the batch d,
        // e.
        expect(vi.mocked(loadMap).mock.calls.map(call => call[0])).toEqual(['a', 'b', 'c', 'd', 'e'])
        expect(loadMapSummaryPage).toHaveBeenCalledTimes(2)
    })

    it('gives each map of those lines once, and leaves out the lines that are on none', async () => {
        const maps = [full('a', [line(1, '101'), line(2, '102')]), full('b', [line(3, '103')]), full('c', [line(4, '104')])]

        vi.mocked(loadMapSummaryPage).mockResolvedValue(slice(maps, false))
        vi.mocked(loadMap).mockImplementation(async id => maps.find(map => map.id === id)!)

        expect((await getMapsOfLines([1, 4, 2, 999])).map(map => map.id)).toEqual(['a', 'c'])
        expect(loadMap).toHaveBeenCalledTimes(3)
    })

    it('stops as soon as it finds all the pending ones', async () => {
        const maps = ['a', 'b', 'c', 'd'].map(id => full(id, [line(id.charCodeAt(0), id)]))

        vi.mocked(loadMapSummaryPage).mockResolvedValue(slice(maps, false))
        vi.mocked(loadMap).mockImplementation(async id => maps.find(map => map.id === id)!)

        await resolveLines([maps[0].lines[0].id])

        expect(vi.mocked(loadMap).mock.calls.map(call => call[0])).toEqual(['a', 'b', 'c'])
    })

    it('runs out of the catalogue without failing if some line does not exist and tolerates maps that do not load', async () => {
        vi.mocked(loadMapSummaryPage).mockResolvedValue(slice([summary('a'), summary('b')], false))
        vi.mocked(loadMap)
            .mockRejectedValueOnce(new Error('no disponible'))
            .mockResolvedValueOnce(full('b', [line(2, '102')]))

        await resolveLines([2, 999])

        expect(cachedLine(2)).toBeDefined()
        expect(cachedLine(999)).toBeUndefined()
        expect(loadMap).toHaveBeenCalledTimes(2)
    })

    it('does not repeat the maps that were already in the cache', async () => {
        vi.mocked(loadMap).mockImplementation(async id => full(id, [line(id === 'a' ? 1 : 2, id)]))
        vi.mocked(loadMapSummaryPage).mockResolvedValue(slice([summary('a'), summary('b')], false))
        await getMap('a')
        vi.mocked(loadMap).mockClear()

        await resolveLines([2])

        expect(vi.mocked(loadMap).mock.calls.map(call => call[0])).toEqual(['a', 'b'].filter(id => id === 'b'))
    })
})
