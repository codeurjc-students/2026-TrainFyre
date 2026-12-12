import { loadGeometry, loadMap, loadMapBySource, loadMapSummaryPage } from './client'

import type { LineFeatureCollection, NetworkLine, TransportMap, TransportMapSummary } from '../model'

/** Cuánto vive en memoria lo que se descarga de un mapa antes de volver a pedirlo. */
export const CACHE_TTL_MS = 10 * 60_000

/** Cuántos mapas se piden a la vez al buscar líneas por su identificador numérico. */
const SCAN_BATCH = 3

/** Las peticiones compartidas no se cancelan: una consumidora que se va no debe romper a las demás. */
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
let geometries = new Map<string, Entry<LineFeatureCollection>>()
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

/** Para `useSyncExternalStore`: avisa cada vez que la caché gana o pierde datos. */
export function subscribeMapCache(listener: () => void): () => void {
    listeners.add(listener)

    return () => listeners.delete(listener)
}

export function mapCacheVersion(): number {
    return version
}

/** Vacía toda la caché. Se llama al pulsar "Actualizar" y cuando un administrador cambia mapas o líneas. */
export function clearMapCache(): void {
    generation++
    maps = new Map()
    geometries = new Map()
    sources = new Map()
    linesById = new Map()
    linesBySource = new Map()
    catalog = EMPTY_CATALOG
    catalogTask = undefined
    inflight.clear()
    notify()
}

/** Una sola petición por clave aunque la pidan varias a la vez; si falla, no se recuerda. */
function shared<T>(key: string, task: () => Promise<T>): Promise<T> {
    const running = inflight.get(key)

    if (running) return running as Promise<T>

    const promise = task().finally(() => {
        if (inflight.get(key) === promise) inflight.delete(key)
    })

    inflight.set(key, promise)

    return promise
}

function storeMap(map: TransportMap, startedIn: number): TransportMap {
    // Una descarga iniciada antes de vaciar la caché puede traer datos ya obsoletos: se entrega pero no se guarda.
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

/** El mapa completo si está en memoria y no ha caducado. */
export function cachedMap(id: string): TransportMap | undefined {
    return alive(maps.get(id))
}

/** El mapa completo de ese origen (proveedor e id externo) si está en memoria y no ha caducado. */
export function cachedMapBySource(provider: string, externalId: string): TransportMap | undefined {
    const id = alive(sources.get(sourceKey(provider, externalId)))

    return id ? cachedMap(id) : undefined
}

/** La línea con ese identificador numérico, si alguno de sus mapas está en memoria. */
export function cachedLine(id: number): NetworkLine | undefined {
    return alive(linesById.get(id))?.line
}

/** La línea con ese origen (proveedor, id externo del mapa e id externo de la línea), si está en memoria. */
export function cachedLineBySource(provider: string, mapExternalId: string, externalId: string): NetworkLine | undefined {
    return alive(linesBySource.get(lineKey(provider, mapExternalId, externalId)))?.line
}

/** Un mapa completo: de la caché si lo tiene y, si no, se descarga una vez y se guarda. */
export function getMap(id: string): Promise<TransportMap> {
    const hit = cachedMap(id)

    if (hit) return Promise.resolve(hit)

    const startedIn = generation

    return shared(`map:${id}`, async () => storeMap(await loadMap(id, NEVER_ABORTED), startedIn))
}

/** Lo mismo, a partir del origen del mapa (lo que llevan las incidencias). */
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
    // Un listado a medias que aún se está descargando no se tira: solo caduca lo completo o lo parado.
    if (catalog.expires && catalog.expires <= Date.now() && (catalog.complete || !catalogTask)) catalog = EMPTY_CATALOG

    return catalog
}

/** Los metadatos de mapas descargados hasta ahora; la referencia solo cambia cuando llega una página. */
export function catalogSnapshot(): readonly TransportMapSummary[] {
    return liveCatalog().maps.length ? catalog.maps : NO_MAPS
}

/** Si ya se descargaron todas las páginas del listado. */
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

/** Pide las páginas que faltan una tras otra, mientras no cambie la caché ni se complete el catálogo. */
async function pullCatalog(startedIn: number): Promise<void> {
    if (startedIn !== generation || catalog.complete) return

    await fetchNextPage()
    await pullCatalog(startedIn)
}

/** Sigue pidiendo páginas en segundo plano; si una falla, lo ya descargado se conserva y se reanuda desde ahí. */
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
 * Devuelve los metadatos en cuanto llega la primera página, sin esperar al resto: las demás páginas se
 * piden en segundo plano y la caché avisa al crecer. Todo queda guardado.
 */
export async function loadFirstSummaries(): Promise<readonly TransportMapSummary[]> {
    const startedIn = generation
    const task = continueCatalog()

    if (!liveCatalog().nextPage) {
        await new Promise<void>((resolve, reject) => {
            // Si se vacía la caché mientras se espera, quien pedía ya no tiene nada que esperar.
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
        // Los errores de las páginas siguientes no estropean lo que ya se puede mostrar.
        task.catch(() => undefined)
    }

    return catalogSnapshot()
}

/**
 * Busca las líneas con esos identificadores numéricos y deja sus mapas en la caché.
 *
 * Recorrido PROVISIONAL: la API no dice de qué mapa es una línea, así que se recorren los mapas del
 * catálogo de 3 en 3, sin repetir los que ya están en memoria, hasta encontrar todas o agotarlos. Se
 * puede quitar cuando el backend ofrezca el mapa de cada línea (p. ej. GET /lines/{id}).
 */
export async function resolveLines(ids: readonly number[]): Promise<void> {
    await scanLines(new Set(ids.filter(id => !cachedLine(id))), new Set())
}

/** Un paso del recorrido de `resolveLines`: mira el siguiente lote de mapas y sigue hasta encontrar todas o agotarlos. */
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

/** El trazado de un mapa si está en memoria y no ha caducado. */
export function cachedGeometry(id: string): LineFeatureCollection | undefined {
    return alive(geometries.get(id))
}

/** El trazado de un mapa: de la caché si lo tiene y, si no, se descarga una vez (puede pesar más de 1 MB) y se guarda. */
export function getGeometry(id: string): Promise<LineFeatureCollection> {
    const hit = cachedGeometry(id)

    if (hit) return Promise.resolve(hit)

    const startedIn = generation

    return shared(`geometry:${id}`, async () => {
        const collection = await loadGeometry(id, NEVER_ABORTED)

        if (startedIn === generation) geometries.set(id, { value: collection, expires: Date.now() + CACHE_TTL_MS })

        return collection
    })
}
