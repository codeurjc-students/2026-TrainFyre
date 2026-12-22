import { isUuid, normalizeIncidence, readAvatarBlob } from '../model'
import { avatarChanged } from './avatarSync'
import { PAGE_SIZE } from './config'
import { ApiError, request } from './http'
import { validateUser } from './auth'

import type {
    Created,
    Incidence,
    IncidenceDetails,
    LineFeatureCollection,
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
const HTTP_CONFLICT = 409

/** El conflicto de un alta o un cambio de correo solo puede ser uno: el correo ya es de otra cuenta. */
async function withEmailConflict<T>(pending: Promise<T>, message: string): Promise<T> {
    try {
        return await pending
    } catch (error) {
        if (error instanceof ApiError && error.status === HTTP_CONFLICT) {
            throw new ApiError(HTTP_CONFLICT, message, error.detail)
        }

        throw error
    }
}

export const api = {
    async register(email: string, password: string) {
        const created = await withEmailConflict(request<Created>(USERS_PATH, {
            method: 'POST',
            public: true,
            body: { email, password },
        }), 'Ya hay una cuenta con ese correo. Inicia sesión o usa otro correo.')

        return created.id
    },

    /** Confirma el correo con el token del enlace; no necesita sesión. */
    confirmEmail(token: string) {
        return request<void>(`${USERS_PATH}/email-confirmation`, {
            method: 'POST',
            public: true,
            body: { token },
        })
    },

    /** Vuelve a enviar el enlace del correo que espera confirmación en la cuenta `id` (UUID o `me`). */
    resendConfirmationEmail(id: string) {
        return request<void>(`${USERS_PATH}/${encode(id)}/confirmation-email`, {
            method: 'POST',
        })
    },

    async user(id: string, signal?: AbortSignal) {
        const user = await request<UserDetails>(`${USERS_PATH}/${encode(id)}`, { signal })

        return validateUser(user)
    },

    updateUser(id: string, body: UpdateUser) {
        return withEmailConflict(request<void>(`${USERS_PATH}/${encode(id)}`, {
            method: 'PUT',
            body,
        }), 'Ese correo ya lo usa otra cuenta. Escribe otro.')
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

/** Una página del listado de incidencias. */
export const loadIncidencePage = fetchPage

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

/** Una página del listado público de mapas (solo metadatos, sin líneas). */
export async function loadMapSummaryPage(page: number, signal: AbortSignal): Promise<Slice<TransportMapSummary>> {
    const slice = await request<Slice<TransportMapSummary>>(
        `${MAPS_PATH}?page=${page}&size=${PAGE_SIZE}`,
        { signal, public: true },
    )

    if (!slice || !Array.isArray(slice.content)) {
        throw new Error('La API devolvió un listado de mapas no válido.')
    }

    return slice
}

function validMap(map: TransportMap | undefined): TransportMap {
    if (!map || !Array.isArray(map.lines)) {
        throw new Error('La API devolvió un mapa sin líneas válidas.')
    }

    return map
}

/** Un mapa con sus líneas. Lectura pública. */
export async function loadMap(id: string, signal: AbortSignal): Promise<TransportMap> {
    return validMap(await request<TransportMap>(`${MAPS_PATH}/${encode(id)}`, { signal, public: true }))
}

/** Un mapa con sus líneas a partir de su origen (proveedor e id externo). Lectura pública. */
export async function loadMapBySource(provider: string, externalId: string, signal: AbortSignal): Promise<TransportMap> {
    return validMap(await request<TransportMap>(
        `${MAPS_PATH}/sources/${encode(provider)}/${encode(externalId)}`,
        { signal, public: true },
    ))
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

const GEO_JSON = 'application/geo+json'

/** El trazado real de las líneas de un mapa (solo las que lo tienen), como GeoJSON. Lectura pública. */
export async function loadGeometry(id: string, signal: AbortSignal): Promise<LineFeatureCollection> {
    const collection = await request<LineFeatureCollection>(
        `${MAPS_PATH}/${encode(id)}/geometry`,
        { signal, public: true, accept: GEO_JSON },
    )

    if (collection?.type !== 'FeatureCollection' || !Array.isArray(collection.features)) {
        throw new Error('La API devolvió un trazado no válido.')
    }

    return collection
}
