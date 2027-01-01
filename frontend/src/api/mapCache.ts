import { loadGeometry, loadMap, loadMapBySource, loadMapStops, loadMapSummaryPage } from './client'

import type { NetworkLine, TransportMap, TransportMapSummary } from '../model'

/** How long what is downloaded of a map lives in memory before it is requested again. */
export const CACHE_TTL_MS = 10 * 60_000

/** How many maps are requested at once when looking for lines by their numeric identifier. */
const SCAN_BATCH = 3

/** Shared requests are not cancelled: a consumer that leaves must not break the others. */
const NEVER_ABORTED = new AbortController().signal

interface Entry<T> {
    readonly value: T
    readonly expires: number
}

interface CachedLine {
    readonly line: NetworkLine
    readonly mapId: string
}

interface Catalog {
    readonly maps: readonly TransportMapSummary[]
    readonly nextPage: number
    readonly complete: boolean
    readonly expires: number
}

const EMPTY_CATALOG: Catalog = { maps: [], nextPage: 0, complete: false, expires: 0 }

let generation = 0
let version = 0
let maps = new Map<string, Entry<TransportMap>>()
let sources = new Map<string, Entry<string>>()
let linesById = new Map<number, Entry<CachedLine>>()
let linesBySource = new Map<string, Entry<CachedLine>>()
let catalog = EMPTY_CATALOG
let catalogTask: Promise<void> | undefined
const inflight = new Map<string, Promise<unknown>>()
const listeners = new Set<() => void>()

const sourceKey = (provider: string, externalId: string) => `${provider}\u0000${externalId}`
const lineKey = (provider: string, mapExternalId: string, externalId: string) => `${provider}\u0000${mapExternalId}\u0000${externalId}`

function alive<T>(entry: Entry<T> | undefined): T | undefined {
    return entry && entry.expires > Date.now() ? entry.value : undefined
}

function notify() {
    version++
    for (const listener of listeners) listener()
}

/** For `useSyncExternalStore`: notifies every time the cache gains or loses data. */
export function subscribeMapCache(listener: () => void): () => void {
    listeners.add(listener)

    return () => listeners.delete(listener)
}

export function mapCacheVersion(): number {
    return version
}

/** Empties the whole cache. Called when "Actualizar" is pressed and when an administrator changes maps or lines. */
export function clearMapCache(): void {
    generation++
    maps = new Map()
    geometries.clear()
    stops.clear()
    sources = new Map()
    linesById = new Map()
    linesBySource = new Map()
    catalog = EMPTY_CATALOG
    catalogTask = undefined
    inflight.clear()
    notify()
}

/** A single request per key even if several ask for it at once; if it fails, it is not remembered. */
function shared<T>(key: string, task: () => Promise<T>): Promise<T> {
    const running = inflight.get(key)

    if (running) return running as Promise<T>

    const promise = task().finally(() => {
        if (inflight.get(key) === promise) inflight.delete(key)
    })

    inflight.set(key, promise)

    return promise
}

/** What is requested apart of a map, because it is heavy and not every page needs it: once, and stored. */
function partOfMap<T>(name: string, load: (id: string) => Promise<T>) {
    const entries = new Map<string, Entry<T>>()
    const cached = (id: string) => alive(entries.get(id))

    function get(id: string): Promise<T> {
        const hit = cached(id)

        if (hit) return Promise.resolve(hit)

        const startedIn = generation

        return shared(`${name}:${id}`, async () => {
            const value = await load(id)

            if (startedIn === generation) entries.set(id, { value, expires: Date.now() + CACHE_TTL_MS })

            return value
        })
    }

    return { cached, get, clear: () => entries.clear() }
}

const geometries = partOfMap('geometry', id => loadGeometry(id, NEVER_ABORTED))
const stops = partOfMap('stops', id => loadMapStops(id, NEVER_ABORTED))

/** The geometry of a map (it can weigh more than 1 MB), and the one in memory that has not expired. */
export const getGeometry = geometries.get
export const cachedGeometry = geometries.cached

/** The stops of a map and of each of its lines, and the ones in memory that have not expired. */
export const getMapStops = stops.get
export const cachedMapStops = stops.cached

function storeMap(map: TransportMap, startedIn: number): TransportMap {
    // A download started before the cache was emptied may bring outdated data: it is delivered but not stored.
    if (startedIn !== generation) return map

    const expires = Date.now() + CACHE_TTL_MS

    maps.set(map.id, { value: map, expires })
    sources.set(sourceKey(map.provider, map.externalId), { value: map.id, expires })

    for (const line of map.lines) {
        const cached = { value: { line, mapId: map.id }, expires }

        linesById.set(line.id, cached)
        linesBySource.set(lineKey(map.provider, map.externalId, line.externalId), cached)
    }

    notify()

    return map
}

/** The complete map if it is in memory and has not expired. */
export function cachedMap(id: string): TransportMap | undefined {
    return alive(maps.get(id))
}

/** The complete map of that source (provider and external id) if it is in memory and has not expired. */
export function cachedMapBySource(provider: string, externalId: string): TransportMap | undefined {
    const id = alive(sources.get(sourceKey(provider, externalId)))

    return id ? cachedMap(id) : undefined
}

/** The line with that numeric identifier, if one of its maps is in memory. */
export function cachedLine(id: number): NetworkLine | undefined {
    return alive(linesById.get(id))?.line
}

/** The line with that source (provider, external id of the map and external id of the line), if it is in memory. */
export function cachedLineBySource(provider: string, mapExternalId: string, externalId: string): NetworkLine | undefined {
    return alive(linesBySource.get(lineKey(provider, mapExternalId, externalId)))?.line
}

/** A complete map: from the cache if it has it and, if not, it is downloaded once and stored. */
export function getMap(id: string): Promise<TransportMap> {
    const hit = cachedMap(id)

    if (hit) return Promise.resolve(hit)

    const startedIn = generation

    return shared(`map:${id}`, async () => storeMap(await loadMap(id, NEVER_ABORTED), startedIn))
}

/** The same, from the source of the map (which is what incidences carry). */
export function getMapBySource(provider: string, externalId: string): Promise<TransportMap> {
    const key = sourceKey(provider, externalId)
    const id = alive(sources.get(key))
    const hit = id && cachedMap(id)

    if (hit) return Promise.resolve(hit)

    const startedIn = generation

    return shared(`source:${key}`, async () => storeMap(await loadMapBySource(provider, externalId, NEVER_ABORTED), startedIn))
}

const NO_MAPS: readonly TransportMapSummary[] = []

function liveCatalog(): Catalog {
    // A half-finished list that is still downloading is not thrown away: only what is complete or stopped expires.
    if (catalog.expires && catalog.expires <= Date.now() && (catalog.complete || !catalogTask)) catalog = EMPTY_CATALOG

    return catalog
}

/** The metadata of the maps downloaded so far; the reference only changes when a page arrives. */
export function catalogSnapshot(): readonly TransportMapSummary[] {
    return liveCatalog().maps.length ? catalog.maps : NO_MAPS
}

/** Whether every page of the list has already been downloaded. */
export function catalogComplete(): boolean {
    return liveCatalog().complete
}

function fetchNextPage(): Promise<void> {
    const page = liveCatalog().nextPage
    const startedIn = generation

    return shared(`catalog:${page}`, async () => {
        const slice = await loadMapSummaryPage(page, NEVER_ABORTED)

        if (startedIn !== generation) return

        catalog = {
            maps: [...catalog.maps, ...slice.content],
            nextPage: page + 1,
            complete: !slice.hasNext || !slice.content.length,
            expires: catalog.expires || Date.now() + CACHE_TTL_MS,
        }
        notify()
    })
}

/** Requests the missing pages one after another, while the cache does not change and the catalogue is not complete. */
async function pullCatalog(startedIn: number): Promise<void> {
    if (startedIn !== generation || catalog.complete) return

    await fetchNextPage()
    await pullCatalog(startedIn)
}

/** Keeps requesting pages in the background; if one fails, what was downloaded is kept and it resumes from there. */
function continueCatalog(): Promise<void> {
    if (liveCatalog().complete) return Promise.resolve()

    catalogTask ??= (async () => {
        const startedIn = generation

        try {
            await pullCatalog(startedIn)
        } finally {
            if (startedIn === generation) catalogTask = undefined
        }
    })()

    return catalogTask
}

/**
 * Returns the metadata as soon as the first page arrives, without waiting for the rest: the other pages are requested
 * in the background and the cache notifies as it grows. Everything is stored.
 */
export async function loadFirstSummaries(): Promise<readonly TransportMapSummary[]> {
    const startedIn = generation
    const task = continueCatalog()

    if (!liveCatalog().nextPage) {
        await new Promise<void>((resolve, reject) => {
            // If the cache is emptied while waiting, whoever asked has nothing left to wait for.
            const stop = subscribeMapCache(() => {
                if (catalog.nextPage || startedIn !== generation) {
                    stop()
                    resolve()
                }
            })

            task.catch((error: unknown) => {
                stop()
                reject(error instanceof Error ? error : new Error(String(error)))
            })
        })
    } else {
        // The errors of the following pages do not spoil what can already be shown.
        task.catch(() => undefined)
    }

    return catalogSnapshot()
}

/**
 * Finds the lines with those numeric identifiers and leaves their maps in the cache.
 *
 * PROVISIONAL scan: the API does not say which map a line belongs to, so the maps of the catalogue are scanned 3 at a
 * time, without repeating the ones already in memory, until all the lines are found or the maps run out. It can be
 * removed when the backend offers the map of each line (e.g. GET /lines/{id}).
 */
export async function resolveLines(ids: readonly number[]): Promise<void> {
    await scanLines(new Set(ids.filter(id => !cachedLine(id))), new Set())
}

/** The maps that have any of those lines, found with the same scan; the lines that are on no map are left out. */
export async function getMapsOfLines(ids: readonly number[]): Promise<TransportMap[]> {
    await resolveLines(ids)

    const mapIds = new Set(ids.flatMap(id => alive(linesById.get(id))?.mapId ?? []))

    return Promise.all([...mapIds].map(id => getMap(id)))
}

/** One step of the scan of `resolveLines`: looks at the next batch of maps and goes on until it finds every line or runs out of maps. */
async function scanLines(pending: Set<number>, visited: Set<string>): Promise<void> {
    if (!pending.size) return

    const batch = catalogSnapshot().filter(summary => !visited.has(summary.id)).slice(0, SCAN_BATCH)

    if (!batch.length) {
        if (catalogComplete()) return

        await fetchNextPage()
        return scanLines(pending, visited)
    }

    for (const summary of batch) visited.add(summary.id)

    await Promise.all(batch.map(summary => getMap(summary.id).catch(() => undefined)))

    for (const id of pending) if (cachedLine(id)) pending.delete(id)

    return scanLines(pending, visited)
}
