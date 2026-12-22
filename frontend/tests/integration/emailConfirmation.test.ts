import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { api, ApiError, logout } from '../../src/api'
import { publishSession } from '../../src/api/session'

const USER_ID = '00000000-0000-4000-8000-000000000001'
const USERS_URL = 'https://api.test/api/v2/users'

function lastCall(fetchMock: ReturnType<typeof vi.fn>) {
    return fetchMock.mock.calls.at(-1)! as [string, RequestInit & { headers: Record<string, string> }]
}

let fetchMock: ReturnType<typeof vi.fn>

beforeEach(() => {
    fetchMock = vi.fn().mockResolvedValue(new Response(null, { status: 204 }))
    vi.stubGlobal('fetch', fetchMock)
})

afterEach(() => {
    logout('')
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
})

describe('confirmación del correo', () => {
    it('envía el token del enlace sin credenciales, aunque haya sesión', async () => {
        publishSession({ id: USER_ID, token: 'token', deadline: Date.now() + 60_000, user: { email: 'pablo@trainfyre.test', alertSubscriptions: [] } })

        await api.confirmEmail('abc_DEF-123')

        const [url, options] = lastCall(fetchMock)
        expect(url).toBe(`${USERS_URL}/email-confirmation`)
        expect(options.method).toBe('POST')
        expect(options.body).toBe(JSON.stringify({ token: 'abc_DEF-123' }))
        expect(options.headers.Authorization).toBeUndefined()
    })

    it('pide reenviar el enlace de la cuenta con la sesión', async () => {
        publishSession({ id: USER_ID, token: 'token', deadline: Date.now() + 60_000, user: { email: 'pablo@trainfyre.test', alertSubscriptions: [] } })

        await api.resendConfirmationEmail('me')

        const [url, options] = lastCall(fetchMock)
        expect(url).toBe(`${USERS_URL}/me/confirmation-email`)
        expect(options.method).toBe('POST')
        expect(options.headers.Authorization).toBe('Bearer token')
    })
})

describe('conflictos de correo', () => {
    function conflict() {
        return new Response(JSON.stringify({ detail: 'Email already registered' }), { status: 409, headers: { 'Content-Type': 'application/json' } })
    }

    it('al registrarse dice que el correo ya tiene cuenta y qué hacer', async () => {
        fetchMock.mockResolvedValueOnce(conflict())

        await expect(api.register('pablo@trainfyre.test', 'una-contraseña-larga')).rejects.toMatchObject({
            status: 409,
            message: 'Ya hay una cuenta con ese correo. Inicia sesión o usa otro correo.',
            detail: 'Email already registered',
        })
    })

    it('al cambiar el correo dice que ya lo usa otra cuenta', async () => {
        publishSession({ id: USER_ID, token: 'token', deadline: Date.now() + 60_000, user: { email: 'pablo@trainfyre.test', alertSubscriptions: [] } })
        fetchMock.mockResolvedValueOnce(conflict())

        await expect(api.updateUser(USER_ID, { email: 'otro@trainfyre.test' }))
            .rejects.toThrow('Ese correo ya lo usa otra cuenta. Escribe otro.')
    })

    it('un fallo del servidor al registrarse no se presenta como conflicto', async () => {
        fetchMock.mockResolvedValueOnce(new Response(JSON.stringify({ detail: 'Unexpected error' }), { status: 500, headers: { 'Content-Type': 'application/json' } }))

        const failure = await api.register('pablo@trainfyre.test', 'una-contraseña-larga').catch((error: unknown) => error)

        expect(failure).toBeInstanceOf(ApiError)
        expect(failure).toMatchObject({ status: 500, message: 'Algo ha fallado de nuestro lado. Inténtalo de nuevo en unos minutos.' })
    })
})
