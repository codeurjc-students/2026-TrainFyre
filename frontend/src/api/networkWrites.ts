import { networkErrorMessage } from '../model'
import { ApiError, request } from './http'
import { clearMapCache } from './mapCache'

import type { LineChanges, LineInput, MapInput, NetworkOperation } from '../model'

const encode = encodeURIComponent
const MAPS_PATH = '/maps'

/** Runs a write: if it succeeds it empties the map cache, and if it fails it translates the error. */
async function write<T>(operation: NetworkOperation, send: () => Promise<T>): Promise<T> {
    try {
        const result = await send()

        clearMapCache()

        return result
    } catch (error) {
        if (!(error instanceof ApiError)) throw error

        throw new ApiError(
            error.status,
            networkErrorMessage(operation, error.status, error.detail, error.message),
            error.detail,
        )
    }
}

/** The writes of maps and lines (administrators only). Each one empties the cache when it ends. */
export const networkApi = {
    /** Creates a map, with its lines if they are given, and returns its identifier. */
    createMap(metadata: MapInput, lines: readonly LineInput[] = []) {
        return write('create-map', () => request<string>(MAPS_PATH, { method: 'POST', body: { metadata, lines } }))
    },

    updateMap(id: string, metadata: MapInput) {
        return write('update-map', () => request<void>(`${MAPS_PATH}/${encode(id)}`, { method: 'PUT', body: metadata }))
    },

    deleteMap(id: string) {
        return write('delete-map', () => request<void>(`${MAPS_PATH}/${encode(id)}`, { method: 'DELETE' }))
    },

    createLine(mapId: string, line: LineInput) {
        return write('create-line', () => request<void>(`${MAPS_PATH}/${encode(mapId)}/lines`, { method: 'POST', body: line }))
    },

    updateLine(mapId: string, lineId: number, changes: LineChanges) {
        return write('update-line', () => request<void>(
            `${MAPS_PATH}/${encode(mapId)}/lines/${lineId}`,
            { method: 'PATCH', body: changes },
        ))
    },

    deleteLine(mapId: string, lineId: number) {
        return write('delete-line', () => request<void>(
            `${MAPS_PATH}/${encode(mapId)}/lines/${lineId}`,
            { method: 'DELETE' },
        ))
    },
}
