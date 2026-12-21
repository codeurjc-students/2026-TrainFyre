import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { api, logout } from '../../src/api'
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
