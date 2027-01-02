import { afterEach, describe, expect, it, vi } from 'vitest'

import {
    api,
    ApiError,
    checkSession,
    getAuthState,
    loadIncidence,
    loadIncidences,
    logout,
    notify,
    request,
    subscribeAuth,
    updateCurrentUser,
    validateUser,
} from '../../src/api'
import { readIdentity, tokenDeadline } from '../../src/model/identity'
import { publishSession } from '../../src/api/session'
import { beginLogin, isCurrentLogin } from '../../src/api/session'

const ID = '00000000-0000-4000-8000-000000000001'
const OTHER_ID = '00000000-0000-4000-8000-000000000002'

const incidence = {
    id: ID,
    affectedNetwork: { provider: 'renfe', mapExternalId: 'map-1', lineExternalIds: ['C4'] },
    occurrence: { timestamp: '2026-11-03T12:00:00Z', duration: 'PT15M' },
    description: { name: 'Mantenimiento', summary: 'Trabajos' },
    classification: { severity: 'LOW' as const, cause: 'MAINTENANCE' as const },
}

function response(body: unknown, status = 200) {
    return new Response(body === undefined ? null : JSON.stringify(body), {
        status,
        headers: { 'Content-Type': 'application/json' },
    })
}

function jwt(subject = ID, roles: string[] = ['USER'], exp?: number) {
    const payload = btoa(JSON.stringify({ sub: subject, roles, exp }))

    return `header.${payload}.signature`
}

afterEach(() => {
    logout('')
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
})

describe('validation of identity and profiles', () => {
    it('rejects profiles and JWTs that do not meet the contract', () => {
        expect(() => validateUser(null as never)).toThrow(/perfil no válido/)
        expect(() => validateUser({
            email: 'user@trainfyre.test',
            alertSubscriptions: [],
            roles: 'ADMIN' as never,
        })).toThrow(/roles/)
        expect(() => readIdentity('no-es-un-jwt')).toThrow(/identificador/)
        expect(() => readIdentity(jwt('not-an-id'))).toThrow(/identificador/)
    })

    it('validates expiration, token type and limits of the JWT', () => {
        const now = 1_000_000
        const token = jwt(ID, ['ADMIN'], 1_100)

        expect(tokenDeadline({
            accessToken: token,
            tokenType: 'Bearer',
            expiresIn: 900,
        }, now)).toBe(1_100_000)

        expect(() => tokenDeadline({
            accessToken: token,
            tokenType: 'Basic',
            expiresIn: 900,
        })).toThrow(/autenticación/)

        expect(() => tokenDeadline({
            accessToken: token,
            tokenType: 'Bearer',
            expiresIn: 0,
        })).toThrow(/autenticación/)
    })
})

describe('pagination and incidences', () => {
    it('joins pages without repeating incidences, and asks only for the ones of a map or the current ones', async () => {
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(response({ content: [incidence], size: 1, totalElements: 2 }))
            .mockResolvedValueOnce(response({ content: [{ ...incidence, id: OTHER_ID }, incidence], size: 1, totalElements: 2 }))

        vi.stubGlobal('fetch', fetchMock)

        await expect(loadIncidences(new AbortController().signal, { provider: 'emt-madrid', mapExternalId: 'madrid', current: true })).resolves.toEqual([
            incidence,
            { ...incidence, id: OTHER_ID },
        ])

        const asked = fetchMock.mock.calls.map(([url]) => Object.fromEntries(new URL(url).searchParams))

        expect(asked).toEqual([
            { page: '0', size: '2', provider: 'emt-madrid', mapExternalId: 'madrid', current: 'true' },
            { page: '1', size: '2', provider: 'emt-madrid', mapExternalId: 'madrid', current: 'true' },
        ])
    })

    it('asks for every incidence without a scope', async () => {
        const fetchMock = vi.fn().mockResolvedValue(response({ content: [], size: 100, totalElements: 0 }))

        vi.stubGlobal('fetch', fetchMock)

        await expect(loadIncidences(new AbortController().signal)).resolves.toEqual([])
        expect(new URL(fetchMock.mock.calls[0][0]).search).toBe('?page=0&size=2')
    })

    it.each([
        ['without a list', { content: {}, size: 100, totalElements: 0 }],
        ['without the size of the page', { content: [incidence], totalElements: 2 }],
        ['with pages of no size', { content: [incidence], size: 0, totalElements: 2 }],
    ])('rejects a response %s', async (_name, body) => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(response(body)))

        await expect(loadIncidences(new AbortController().signal)).rejects.toThrow(/respuesta paginada/)
    })

    it('reads one incidence by its identifier, without a session, and validates the identifier', async () => {
        const fetchMock = vi.fn().mockResolvedValue(response(incidence))

        vi.stubGlobal('fetch', fetchMock)

        await expect(loadIncidence(ID, new AbortController().signal)).resolves.toEqual(incidence)
        expect(fetchMock).toHaveBeenCalledOnce()
        expect(fetchMock.mock.calls[0][0]).toMatch(new RegExp(`/incidences/${ID}$`))
        await expect(loadIncidence('invalid', new AbortController().signal)).rejects.toThrow(/UUID/)
    })

    it('rejects incomplete details or with external identifiers that are not valid', async () => {
        vi.stubGlobal('fetch', vi.fn()
            .mockResolvedValueOnce(response({ ...incidence, description: undefined }))
            .mockResolvedValueOnce(response({
                ...incidence,
                affectedNetwork: { ...incidence.affectedNetwork, lineExternalIds: [4] },
            })))

        await expect(loadIncidence(ID, new AbortController().signal))
            .rejects.toThrow(/incompleta/)
        await expect(loadIncidence(ID, new AbortController().signal))
            .rejects.toThrow(/identificadores externos/)
    })

    it('says that an incidence is no longer available, and keeps the message of any other failure', async () => {
        vi.stubGlobal('fetch', vi.fn()
            .mockResolvedValueOnce(new Response('{}', { status: 404 }))
            .mockResolvedValueOnce(new Response('{}', { status: 503 })))

        await expect(loadIncidence(ID, new AbortController().signal))
            .rejects.toMatchObject({ status: 404, message: 'La incidencia no existe o ya no está disponible.' })
        await expect(loadIncidence(ID, new AbortController().signal))
            .rejects.toMatchObject({ status: 503, message: 'Algo ha fallado de nuestro lado. Inténtalo de nuevo en unos minutos.' })
    })
})

describe('API operations', () => {
    it('builds the requests of users and incidences', async () => {
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(response({ id: OTHER_ID }, 201))
            .mockResolvedValueOnce(response(undefined, 204))
            .mockResolvedValueOnce(response(undefined, 204))
            .mockResolvedValueOnce(response({ id: ID }, 201))
            .mockResolvedValue(response(undefined, 204))

        vi.stubGlobal('fetch', fetchMock)
        publishSession({
            id: ID,
            token: jwt(),
            deadline: Date.now() + 60_000,
            user: { email: 'user@trainfyre.test', alertSubscriptions: [] },
        })

        await expect(api.register('new-user', 'password')).resolves.toBe(OTHER_ID)
        await api.updateUser(ID, { email: 'changed@trainfyre.test' })
        await api.deleteUser(ID, 'password')
        await expect(api.createIncidence(incidence)).resolves.toBe(ID)
        await api.updateIncidence(ID, incidence)
        await api.deleteIncidence(ID)

        expect(fetchMock).toHaveBeenCalledTimes(6)
        expect(fetchMock.mock.calls[0][1].method).toBe('POST')
        expect(fetchMock.mock.calls[1][1].method).toBe('PUT')
        expect(fetchMock.mock.calls[2][1].method).toBe('DELETE')
        expect(JSON.parse(fetchMock.mock.calls[2][1].body)).toEqual({ currentPassword: 'password' })
        expect(fetchMock.mock.calls[4][0]).toContain(`/incidences/${ID}`)
        expect(JSON.parse(fetchMock.mock.calls[4][1].body)).toEqual(incidence)
        expect(fetchMock.mock.calls[5][0]).toContain(`/incidences/${ID}`)
        expect(fetchMock.mock.calls[5][1].body).toBeUndefined()
    })
})

describe('HTTP and session', () => {
    it('maps HTTP errors, responses that are not JSON and network errors', async () => {
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(response('texto', 400))
            .mockResolvedValueOnce(response(undefined, 500))
            .mockRejectedValueOnce(new Error('offline'))

        vi.stubGlobal('fetch', fetchMock)

        await expect(request('/bad', { public: true })).rejects.toMatchObject({ status: 400 })
        await expect(request('/server', { public: true })).rejects.toThrow(/de nuestro lado/)
        await expect(request('/offline', { public: true })).rejects.toThrow(/Comprueba tu conexión/)
    })

    it.each([
        [403, 'Tu cuenta no tiene permiso para hacer esto.'],
        [404, 'No se ha encontrado el recurso.'],
        [418, 'Algo ha salido mal (código 418). Inténtalo de nuevo.'],
    ])('explains the error %i without jargon', async (status, message) => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValueOnce(response('{}', status)))

        await expect(request('/x', { public: true })).rejects.toThrow(message)
    })

    it('notifies changes, updates users and expires sessions', () => {
        const listener = vi.fn()
        const unsubscribe = subscribeAuth(listener)
        const user = { email: 'user@trainfyre.test', alertSubscriptions: [] }

        notify('aviso')
        expect(getAuthState().notice).toBe('aviso')
        updateCurrentUser(ID, user)
        expect(listener).toHaveBeenCalled()
        unsubscribe()

        checkSession()
        expect(getAuthState().session).toBeNull()
        expect(() => { throw new ApiError(409, 'conflicto') }).toThrow('conflicto')
    })

    it('invalidates earlier login attempts and updates only the right session', () => {
        const first = beginLogin()
        const second = beginLogin()
        const user = { email: 'updated@trainfyre.test', alertSubscriptions: [] }

        expect(isCurrentLogin(first)).toBe(false)
        expect(isCurrentLogin(second)).toBe(true)
        updateCurrentUser(OTHER_ID, user)
        expect(getAuthState().session).toBeNull()
    })
})
