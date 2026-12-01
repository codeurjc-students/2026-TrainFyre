import { isUuid, normalizeIncidence, readAvatarBlob } from '../model'
import { avatarChanged } from './avatarSync'
import { PAGE_SIZE } from './config'
import { ApiError, request } from './http'
import { validateUser } from './auth'

import type {
    Created,
    Incidence,
    IncidenceDetails,
    Page,
    Slice,
    TransportMap,
    TransportMapSummary,
    UpdateUser,
    UserDetails,
} from '../model'

const encode = encodeURIComponent
const INCIDENCE_PATH = '/incidences'
const USERS_PATH = '/users'
const AVATARS_PATH = '/avatars'
const MAPS_PATH = '/maps'
const HTTP_NOT_FOUND = 404

export const api = {
    async register(username: string, password: string) {
        const created = await request<Created>(USERS_PATH, {
            method: 'POST',
            public: true,
            body: { username, password },
        })

        return created.id
    },

    async user(id: string, signal?: AbortSignal) {
        const user = await request<UserDetails>(`${USERS_PATH}/${encode(id)}`, { signal })

        return validateUser(user)
    },

    updateUser(id: string, body: UpdateUser) {
        return request<void>(`${USERS_PATH}/${encode(id)}`, {
            method: 'PUT',
            body,
        })
    },

    deleteUser(id: string) {
        return request<void>(`${USERS_PATH}/${encode(id)}`, {
            method: 'DELETE',
        })
    },

    /** Descarga el avatar de `id` (UUID o `me`). Devuelve `null` si el usuario no tiene. */
    async avatar(id: string, signal?: AbortSignal): Promise<Blob | null> {
        try {
            const blob = await request<Blob>(`${AVATARS_PATH}/${encode(id)}`, {
                signal,
                responseType: 'blob',
            })

            return await readAvatarBlob(blob)
        } catch (error) {
            if (error instanceof ApiError && error.status === HTTP_NOT_FOUND) return null

            throw error
        }
    },

    async uploadAvatar(id: string, file: File) {
        const body = new FormData()

        body.append('file', file)

        await request<void>(`${AVATARS_PATH}/${encode(id)}`, { method: 'PUT', body })
        avatarChanged()
    },

    async deleteAvatar(id: string) {
        await request<void>(`${AVATARS_PATH}/${encode(id)}`, { method: 'DELETE' })
        avatarChanged()
    },

    async createIncidence(body: IncidenceDetails) {
        const created = await request<Created>(INCIDENCE_PATH, {
            method: 'POST',
            body,
        })

        return created.id
    },

    updateIncidence(id: string, body: IncidenceDetails) {
        return request<void>(`${INCIDENCE_PATH}/${encode(id)}`, {
            method: 'PUT',
            body,
        })
    },

    deleteIncidence(id: string) {
        return request<void>(`${INCIDENCE_PATH}/${encode(id)}`, {
            method: 'DELETE',
        })
    },
}

async function fetchPage(
    page: number,
    signal: AbortSignal,
): Promise<Page<Incidence>> {
    const response = await request<Page<Incidence>>(
        `${INCIDENCE_PATH}?page=${page}&size=${PAGE_SIZE}`,
        { signal, public: true },
    )

    if (
        !response ||
        !Array.isArray(response.content) ||
        !Number.isSafeInteger(response.totalElements) ||
        response.totalElements < 0
    ) {
        throw new Error('La API devolvió una respuesta paginada no válida.')
    }

    if (signal.aborted) throw new DOMException('Cancelado', 'AbortError')

    return response
}

/** Añade los elementos nuevos a `rows` y devuelve cuántos se añadieron. */
function appendNew(
    rows: Incidence[],
    seen: Set<string>,
    content: Incidence[],
): number {
    let added = 0

    for (const raw of content) {
        const item = normalizeIncidence(raw)

        if (!seen.has(item.id)) {
            rows.push(item)
            seen.add(item.id)
            added++
        }
    }

    return added
}

export async function loadIncidences(
    signal: AbortSignal,
    findId?: string,
): Promise<Incidence[]> {
    const rows: Incidence[] = []
    const seen = new Set<string>()

    for (let page = 0; ; page++) {
        const response = await fetchPage(page, signal)

        if (!response.content.length) {
            if (rows.length < response.totalElements) {
                throw new Error(
                    'El listado cambió durante la descarga o la paginación es inconsistente. Actualiza la consulta.',
                )
            }

            return rows
        }

        const added = appendNew(rows, seen, response.content)

        if (findId && seen.has(findId)) return rows
        if (rows.length >= response.totalElements) return rows

        if (!added) {
            throw new Error(
                'El backend repitió una página. Se ha detenido la descarga para evitar un bucle.',
            )
        }
    }
}

/** Descarga todas las páginas del listado público de mapas. */
async function loadMapSummaries(signal: AbortSignal): Promise<TransportMapSummary[]> {
    const maps: TransportMapSummary[] = []

    for (let page = 0; ; page++) {
        const slice = await request<Slice<TransportMapSummary>>(
            `${MAPS_PATH}?page=${page}&size=${PAGE_SIZE}`,
            { signal, public: true },
        )

        if (!slice || !Array.isArray(slice.content)) {
            throw new Error('La API devolvió un listado de mapas no válido.')
        }

        maps.push(...slice.content)

        if (!slice.hasNext || !slice.content.length) return maps
    }
}

/** Mapas con sus líneas: el catálogo de la red. Lecturas públicas. */
export async function loadNetwork(signal: AbortSignal): Promise<TransportMap[]> {
    const summaries = await loadMapSummaries(signal)

    return Promise.all(summaries.map(async summary => {
        const map = await request<TransportMap>(
            `${MAPS_PATH}/${encode(summary.id)}`,
            { signal, public: true },
        )

        if (!map || !Array.isArray(map.lines)) {
            throw new Error('La API devolvió un mapa sin líneas válidas.')
        }

        return map
    }))
}

export async function loadIncidence(
    id: string,
    admin: boolean,
    signal: AbortSignal,
): Promise<Incidence> {
    if (!isUuid(id)) throw new Error('El UUID de la incidencia no es válido.')

    if (admin) {
        const details = await request<IncidenceDetails>(
            `${INCIDENCE_PATH}/${encode(id)}`,
            { signal },
        )

        return normalizeIncidence({ ...details, id })
    }

    // El backend actual protege GET /incidences/{id}.
    // El detalle público se obtiene del listado público, que ya contiene sus datos.
    const rows = await loadIncidences(signal, id)
    const result = rows.find(row => row.id === id)

    if (!result) throw new ApiError(404, 'La incidencia no existe o ya no está disponible.')

    return result
}
