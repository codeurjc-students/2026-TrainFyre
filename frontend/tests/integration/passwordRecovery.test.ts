import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { api } from '../../src/api'

const AUTH_URL = 'https://api.test/api/v2/auth'

let fetchMock: ReturnType<typeof vi.fn>

beforeEach(() => {
    fetchMock = vi.fn().mockResolvedValue(new Response(null, { status: 204 }))
    vi.stubGlobal('fetch', fetchMock)
})

afterEach(() => vi.unstubAllGlobals())

describe('password recovery', () => {
    it.each([
        ['the link to an address', () => api.requestPasswordRecovery('pablo@trainfyre.test'), 'password-recovery', { email: 'pablo@trainfyre.test' }],
        ['the change with the token of the link', () => api.resetPassword('abc_DEF-123', 'una-contraseña-larga'), 'password-reset', { token: 'abc_DEF-123', password: 'una-contraseña-larga' }],
    ])('asks for %s without credentials', async (_name, call, path, body) => {
        await call()

        const [url, options] = fetchMock.mock.calls[0] as [string, RequestInit & { headers: Record<string, string> }]
        expect(url).toBe(`${AUTH_URL}/${path}`)
        expect(options.method).toBe('POST')
        expect(JSON.parse(options.body as string)).toEqual(body)
        expect(options.headers.Authorization).toBeUndefined()
    })
})
