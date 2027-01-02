import { EMPTY_STREAM, appendIncidencePage, isUuid, normalizeIncidence, readAvatarBlob } from '../model'
import { avatarChanged } from './avatarSync'
import { PAGE_SIZE } from './config'
import { ApiError, request } from './http'
import { validateUser } from './auth'

import type {
    Departure,
    Created,
    Incidence,
    IncidenceDetails,
    IncidenceScope,
    LineFeatureCollection,
    MapStops,
    NetworkLine,
    Page,
    RunningTrip,
    Slice,
    SourceStatus,
    TransportMap,
    TransportMapSummary,
    UpdateUser,
    UserDetails,
} from '../model'

const encode = encodeURIComponent
const INCIDENCE_PATH = '/incidences'
const USERS_PATH = '/users'
const AUTH_PATH = '/auth'
const AVATARS_PATH = '/avatars'
const MAPS_PATH = '/maps'
/** The maps are public, heavy and change rarely, so whoever already has one only asks whether it is still the same. */
const MAP_READ = { public: true, revalidate: true } as const
const SOURCES_PATH = '/sources'
const HTTP_FORBIDDEN = 403
const HTTP_NOT_FOUND = 404
const HTTP_CONFLICT = 409
/** What tells a wrong current password from an account that is not one's own: both are forbidden. */
const WRONG_CURRENT_PASSWORD = 'The current password is not correct'

/** The conflict of a sign-up or an email change can only be one: the email already belongs to another account. */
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

/** A wrong current password does not end the session: whoever is changing the account can type it again. */
function explainWrongPassword(error: unknown): never {
    if (error instanceof ApiError && error.status === HTTP_FORBIDDEN && error.detail === WRONG_CURRENT_PASSWORD) {
        throw new ApiError(HTTP_FORBIDDEN, 'La contraseña actual no es correcta.', error.detail)
    }

    throw error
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

    /** Confirms the email with the token of the link; it needs no session. */
    confirmEmail(token: string) {
        return request<void>(`${USERS_PATH}/email-confirmation`, {
            method: 'POST',
            public: true,
            body: { token },
        })
    },

    /** Sends again the link of the email that is waiting for confirmation in the account `id` (UUID or `me`). */
    resendConfirmationEmail(id: string) {
        return request<void>(`${USERS_PATH}/${encode(id)}/confirmation-email`, {
            method: 'POST',
        })
    },

    /** Asks for the link that changes a forgotten password. The answer is the same whether or not the account exists. */
    requestPasswordRecovery(email: string) {
        return request<void>(`${AUTH_PATH}/password-recovery`, {
            method: 'POST',
            public: true,
            body: { email },
        })
    },

    /** Changes the password with the token of the link; it needs no session. */
    resetPassword(token: string, password: string) {
        return request<void>(`${AUTH_PATH}/password-reset`, {
            method: 'POST',
            public: true,
            body: { token, password },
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
        }), 'Ese correo ya lo usa otra cuenta. Escribe otro.').catch(explainWrongPassword)
    },

    /** It cannot be undone, so an open session is not enough: it needs the password of the account. */
    deleteUser(id: string, currentPassword: string) {
        return request<void>(`${USERS_PATH}/${encode(id)}`, {
            method: 'DELETE',
            body: { currentPassword },
        }).catch(explainWrongPassword)
    },

    /** Downloads the avatar of `id` (UUID or `me`). Returns `null` if the user has none. */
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

/** A page of the incidence list. */
export const loadIncidencePage = fetchPage

async function fetchPage(
    page: number,
    signal: AbortSignal,
    scope: IncidenceScope = {},
): Promise<Page<Incidence>> {
    const params = new URLSearchParams({
        page: String(page),
        size: String(PAGE_SIZE),
        ...(scope.provider && scope.mapExternalId && { provider: scope.provider, mapExternalId: scope.mapExternalId }),
        ...(scope.current && { current: 'true' }),
    })
    const response = await request<Page<Incidence>>(`${INCIDENCE_PATH}?${params}`, { signal, public: true })

    if (
        !response ||
        !Array.isArray(response.content) ||
        !Number.isSafeInteger(response.size) ||
        response.size <= 0 ||
        !Number.isSafeInteger(response.totalElements) ||
        response.totalElements < 0
    ) {
        throw new Error('La API devolvió una respuesta paginada no válida.')
    }

    if (signal.aborted) throw new DOMException('Cancelado', 'AbortError')

    return response
}

/** Every incidence of the scope, page by page. */
export async function loadIncidences(signal: AbortSignal, scope?: IncidenceScope): Promise<Incidence[]> {
    let stream = EMPTY_STREAM

    while (!stream.complete) {
        stream = appendIncidencePage(stream, await fetchPage(stream.nextPage, signal, scope))
    }

    return [...stream.rows]
}

/** A page of the public list of maps (only metadata, without lines); with `lineIds`, only the maps that have any of them. */
export async function loadMapSummaryPage(page: number, signal: AbortSignal, lineIds: readonly number[] = []): Promise<Slice<TransportMapSummary>> {
    const lines = lineIds.map(id => `&lineId=${id}`).join('')
    const slice = await request<Slice<TransportMapSummary>>(
        `${MAPS_PATH}?page=${page}&size=${PAGE_SIZE}${lines}`,
        { ...MAP_READ, signal },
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

/** A map with its lines. Public read. */
export async function loadMap(id: string, signal: AbortSignal): Promise<TransportMap> {
    return validMap(await request<TransportMap>(`${MAPS_PATH}/${encode(id)}`, { ...MAP_READ, signal }))
}

/** A map with its lines from its source (provider and external id). Public read. */
export async function loadMapBySource(provider: string, externalId: string, signal: AbortSignal): Promise<TransportMap> {
    return validMap(await request<TransportMap>(
        `${MAPS_PATH}/sources/${encode(provider)}/${encode(externalId)}`,
        { ...MAP_READ, signal },
    ))
}

/** An incidence. Public read. */
export async function loadIncidence(id: string, signal: AbortSignal): Promise<Incidence> {
    if (!isUuid(id)) throw new Error('El UUID de la incidencia no es válido.')

    try {
        return normalizeIncidence(await request<Incidence>(`${INCIDENCE_PATH}/${encode(id)}`, { signal, public: true }))
    } catch (reason) {
        if (!(reason instanceof ApiError) || reason.status !== HTTP_NOT_FOUND) throw reason

        throw new ApiError(HTTP_NOT_FOUND, 'La incidencia no existe o ya no está disponible.')
    }
}

const GEO_JSON = 'application/geo+json'

/** The real path of the lines of a map (only the ones that have it), as GeoJSON. Public read. */
export async function loadGeometry(id: string, signal: AbortSignal): Promise<LineFeatureCollection> {
    const collection = await request<LineFeatureCollection>(
        `${MAPS_PATH}/${encode(id)}/geometry`,
        { ...MAP_READ, signal, accept: GEO_JSON },
    )

    if (collection?.type !== 'FeatureCollection' || !Array.isArray(collection.features)) {
        throw new Error('La API devolvió un trazado no válido.')
    }

    return collection
}

type MapSource = Pick<TransportMap, 'provider' | 'externalId'>
type LineSource = Pick<NetworkLine, 'externalId'>

/** Some trips of a line, with all their stops. */
async function loadTrips<T extends { stopExternalIds: string[] }>(path: string, map: MapSource, line: LineSource, signal: AbortSignal, more: Readonly<Record<string, string>> = {}): Promise<T[]> {
    const params = new URLSearchParams({ provider: map.provider, mapExternalId: map.externalId, lineExternalId: line.externalId, ...more })
    const trips = await request<T[]>(`${path}?${params}`, { signal, public: true })

    if (!Array.isArray(trips) || trips.some(trip => !Array.isArray(trip?.stopExternalIds))) {
        throw new TypeError('La API devolvió unos viajes no válidos.')
    }

    return trips
}

/** The trips of a line whose vehicles are on their way now. Public read. */
export function loadRunningTrips(map: MapSource, line: LineSource, signal: AbortSignal): Promise<RunningTrip[]> {
    return loadTrips('/trips/running', map, line, signal)
}

/** What leaves a stop of a line next, in order. Public read. */
export function loadDepartures(map: MapSource, line: LineSource, stopId: string, signal: AbortSignal): Promise<Departure[]> {
    return loadTrips('/trips/departures', map, line, signal, { stopExternalId: stopId })
}

/** The stops of a map and of each of its lines, in order. Public read. */
export async function loadMapStops(id: string, signal: AbortSignal): Promise<MapStops> {
    const network = await request<MapStops>(`${MAPS_PATH}/${encode(id)}/stops`, { ...MAP_READ, signal })

    if (!Array.isArray(network?.stops) || !Array.isArray(network.lines)) {
        throw new TypeError('La API devolvió unas paradas no válidas.')
    }

    return network
}

/** Whether the sources of the providers are up to date; only for administrators. */
export function loadSources(signal?: AbortSignal): Promise<SourceStatus[]> {
    return request<SourceStatus[]>(SOURCES_PATH, { signal })
}
