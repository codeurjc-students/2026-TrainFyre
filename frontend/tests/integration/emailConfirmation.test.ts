import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { api, ApiError, getAuthState, logout } from '../../src/api'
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

describe('email confirmation', () => {
    it('sends the token of the link without credentials, even with a session', async () => {
        publishSession({ id: USER_ID, token: 'token', deadline: Date.now() + 60_000, user: { email: 'pablo@trainfyre.test', alertSubscriptions: [] } })

        await api.confirmEmail('abc_DEF-123')

        const [url, options] = lastCall(fetchMock)
        expect(url).toBe(`${USERS_URL}/email-confirmation`)
        expect(options.method).toBe('POST')
        expect(options.body).toBe(JSON.stringify({ token: 'abc_DEF-123' }))
        expect(options.headers.Authorization).toBeUndefined()
    })

    it('requests the link of the account again with the session', async () => {
        publishSession({ id: USER_ID, token: 'token', deadline: Date.now() + 60_000, user: { email: 'pablo@trainfyre.test', alertSubscriptions: [] } })

        await api.resendConfirmationEmail('me')

        const [url, options] = lastCall(fetchMock)
        expect(url).toBe(`${USERS_URL}/me/confirmation-email`)
        expect(options.method).toBe('POST')
        expect(options.headers.Authorization).toBe('Bearer token')
    })
})

describe('email conflicts', () => {
    function conflict() {
        return new Response(JSON.stringify({ detail: 'Email already registered' }), { status: 409, headers: { 'Content-Type': 'application/json' } })
    }

    it('on signing up it says that the email already has an account and what to do', async () => {
        fetchMock.mockResolvedValueOnce(conflict())

        await expect(api.register('pablo@trainfyre.test', 'una-contraseña-larga')).rejects.toMatchObject({
            status: 409,
            message: 'Ya hay una cuenta con ese correo. Inicia sesión o usa otro correo.',
            detail: 'Email already registered',
        })
    })

    it('on changing the email it says that another account already uses it', async () => {
        publishSession({ id: USER_ID, token: 'token', deadline: Date.now() + 60_000, user: { email: 'pablo@trainfyre.test', alertSubscriptions: [] } })
        fetchMock.mockResolvedValueOnce(conflict())

        await expect(api.updateUser(USER_ID, { email: 'otro@trainfyre.test' }))
            .rejects.toThrow('Ese correo ya lo usa otra cuenta. Escribe otro.')
    })

    it.each([
        ['the current password is wrong', 'The current password is not correct', 'La contraseña actual no es correcta.'],
        ['the account is of someone else', 'Access denied', 'Tu cuenta no tiene permiso para hacer esto.'],
    ])('explains that a change was refused because %s, and the session goes on', async (_reason, detail, message) => {
        publishSession({ id: USER_ID, token: 'token', deadline: Date.now() + 60_000, user: { email: 'pablo@trainfyre.test', alertSubscriptions: [] } })
        fetchMock.mockResolvedValueOnce(Response.json({ detail }, { status: 403 }))

        await expect(api.updateUser(USER_ID, { password: 'una-contraseña-larga', currentPassword: 'otra' })).rejects.toThrow(message)

        expect(getAuthState().session).not.toBeNull()
    })

    it('a server failure on signing up is not presented as a conflict', async () => {
        fetchMock.mockResolvedValueOnce(new Response(JSON.stringify({ detail: 'Unexpected error' }), { status: 500, headers: { 'Content-Type': 'application/json' } }))

        const failure = await api.register('pablo@trainfyre.test', 'una-contraseña-larga').catch((error: unknown) => error)

        expect(failure).toBeInstanceOf(ApiError)
        expect(failure).toMatchObject({ status: 500, message: 'Algo ha fallado de nuestro lado. Inténtalo de nuevo en unos minutos.' })
    })
})
