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

describe('validación de identidad y perfiles', () => {
    it('rechaza perfiles y JWT que no cumplen el contrato', () => {
        expect(() => validateUser(null as never)).toThrow(/perfil no válido/)
        expect(() => validateUser({
            email: 'user@trainfyre.test',
            alertSubscriptions: [],
            roles: 'ADMIN' as never,
        })).toThrow(/roles/)
        expect(() => readIdentity('no-es-un-jwt')).toThrow(/identificador/)
        expect(() => readIdentity(jwt('not-an-id'))).toThrow(/identificador/)
    })

    it('valida expiración, tipo de token y límites del JWT', () => {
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

describe('paginación e incidencias', () => {
    it('combina páginas, elimina duplicados y detiene la búsqueda al encontrar el ID', async () => {
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(response({
                content: [incidence],
                totalElements: 2,
            }))
            .mockResolvedValueOnce(response({
                content: [{ ...incidence, id: OTHER_ID }, incidence],
                totalElements: 2,
            }))

        vi.stubGlobal('fetch', fetchMock)

        await expect(loadIncidences(new AbortController().signal)).resolves.toEqual([
            incidence,
            { ...incidence, id: OTHER_ID },
        ])

        fetchMock.mockReset()
        fetchMock.mockResolvedValueOnce(response({
            content: [incidence],
            totalElements: 2,
        }))

        await expect(loadIncidences(
            new AbortController().signal,
            ID,
        )).resolves.toEqual([incidence])
        expect(fetchMock).toHaveBeenCalledTimes(1)
    })

    it('rechaza páginas repetidas y respuestas inválidas', async () => {
        vi.stubGlobal('fetch', vi.fn().mockImplementation(() => Promise.resolve(response({
            content: [incidence],
            totalElements: 2,
        }))))

        await expect(loadIncidences(new AbortController().signal))
            .rejects.toThrow(/repitió una página/)

        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(response({
            content: {},
            totalElements: 0,
        })))

        await expect(loadIncidences(new AbortController().signal))
            .rejects.toThrow(/respuesta paginada/)
    })

    it('carga detalles administrativos y públicos y valida identificadores', async () => {
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(response(incidence))
            .mockResolvedValueOnce(response({
                content: [incidence],
                totalElements: 1,
            }))

        vi.stubGlobal('fetch', fetchMock)
        publishSession({
            id: ID,
            token: jwt(),
            deadline: Date.now() + 60_000,
            user: { email: 'user@trainfyre.test', alertSubscriptions: [] },
        })

        await expect(loadIncidence(ID, true, new AbortController().signal))
            .resolves.toEqual(incidence)
        await expect(loadIncidence(ID, false, new AbortController().signal))
            .resolves.toEqual(incidence)
        await expect(loadIncidence('invalid', false, new AbortController().signal))
            .rejects.toThrow(/UUID/)
    })

    it('rechaza detalles incompletos o con identificadores externos no válidos', async () => {
        vi.stubGlobal('fetch', vi.fn()
            .mockResolvedValueOnce(response({ ...incidence, description: undefined }))
            .mockResolvedValueOnce(response({
                ...incidence,
                affectedNetwork: { ...incidence.affectedNetwork, lineExternalIds: [4] },
            })))
        publishSession({
            id: ID,
            token: jwt(),
            deadline: Date.now() + 60_000,
            user: { email: 'user@trainfyre.test', alertSubscriptions: [] },
        })

        await expect(loadIncidence(ID, true, new AbortController().signal))
            .rejects.toThrow(/incompleta/)
        await expect(loadIncidence(ID, true, new AbortController().signal))
            .rejects.toThrow(/identificadores externos/)
    })

    it('devuelve 404 para incidencias públicas ausentes', async () => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(response({
            content: [],
            totalElements: 0,
        })))

        await expect(loadIncidence(ID, false, new AbortController().signal))
            .rejects.toMatchObject({ status: 404 })
    })
})

describe('operaciones de API', () => {
    it('construye las peticiones de usuarios e incidencias', async () => {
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
        await api.deleteUser(ID)
        await expect(api.createIncidence(incidence)).resolves.toBe(ID)
        await api.updateIncidence(ID, incidence)
        await api.deleteIncidence(ID)

        expect(fetchMock).toHaveBeenCalledTimes(6)
        expect(fetchMock.mock.calls[0][1].method).toBe('POST')
        expect(fetchMock.mock.calls[1][1].method).toBe('PUT')
        expect(fetchMock.mock.calls[2][1].method).toBe('DELETE')
        expect(fetchMock.mock.calls[4][0]).toContain(`/incidences/${ID}`)
        expect(JSON.parse(fetchMock.mock.calls[4][1].body)).toEqual(incidence)
        expect(fetchMock.mock.calls[5][0]).toContain(`/incidences/${ID}`)
        expect(fetchMock.mock.calls[5][1].body).toBeUndefined()
    })
})

describe('HTTP y sesión', () => {
    it('mapea errores HTTP, respuestas no JSON y errores de red', async () => {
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
    ])('explica el error %i sin jerga', async (status, message) => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValueOnce(response('{}', status)))

        await expect(request('/x', { public: true })).rejects.toThrow(message)
    })

    it('notifica cambios, actualiza usuarios y caduca sesiones', () => {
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

    it('invalida intentos de login anteriores y actualiza solo la sesión correcta', () => {
        const first = beginLogin()
        const second = beginLogin()
        const user = { email: 'updated@trainfyre.test', alertSubscriptions: [] }

        expect(isCurrentLogin(first)).toBe(false)
        expect(isCurrentLogin(second)).toBe(true)
        updateCurrentUser(OTHER_ID, user)
        expect(getAuthState().session).toBeNull()
    })
})
