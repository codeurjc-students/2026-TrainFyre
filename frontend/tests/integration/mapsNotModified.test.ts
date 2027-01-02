import { afterEach, describe, expect, it, vi } from 'vitest'

import { loadGeometry, loadIncidencePage, loadMap, loadMapBySource, loadMapStops, loadMapSummaryPage, loadRunningTrips } from '../../src/api'

const signal = () => new AbortController().signal

/** Answers any read with something valid, and tells how the browser may use what it already has. */
async function cacheOf(read: () => Promise<unknown>) {
    const fetchMock = vi.fn().mockResolvedValue(new Response(JSON.stringify({
        type: 'FeatureCollection', features: [], content: [], size: 2, totalElements: 0, page: 0, hasNext: false, lines: [], stops: [],
    })))
    vi.stubGlobal('fetch', fetchMock)
    await read().catch(() => undefined)

    return (fetchMock.mock.calls[0][1] as RequestInit).cache
}

afterEach(() => vi.unstubAllGlobals())

describe('what the browser keeps of the answers', () => {
    it.each([
        ['the list of maps', () => loadMapSummaryPage(0, signal())],
        ['a map', () => loadMap('a', signal())],
        ['a map by its source', () => loadMapBySource('renfe', '10', signal())],
        ['the paths of a map', () => loadGeometry('a', signal())],
        ['the stops of a map', () => loadMapStops('a', signal())],
    ])('keeps %s, but always asks whether it has changed', async (_, read) => {
        expect(await cacheOf(read)).toBe('no-cache')
    })

    it.each([
        ['the incidences', () => loadIncidencePage(0, signal())],
        ['the running trains', () => loadRunningTrips({ provider: 'renfe', externalId: '10' }, { externalId: 'C5' }, signal())],
    ])('does not keep %s', async (_, read) => {
        expect(await cacheOf(read)).toBe('no-store')
    })
})
