import {
    afterEach,
    describe,
    expect,
    it,
    vi,
} from 'vitest'

import {
    api,
    getAuthState,
    loadIncidences,
    login,
    logout,
    request,
} from '../../src/api'

const USER_ID = '00000000-0000-4000-8000-000000000001'

function token() {
    const payload = btoa(JSON.stringify({
        sub: USER_ID,
        roles: ['USER'],
        exp: Math.floor(Date.now() / 1000) + 900,
    }))

    // Fictitious token: only used with a simulated fetch.
    return `header.${payload}.signature`
}

async function authenticate(
    fetchMock: ReturnType<typeof vi.fn>,
) {
    fetchMock
        .mockResolvedValueOnce(
            new Response(JSON.stringify({
                accessToken: token(),
                tokenType: 'Bearer',
                expiresIn: 900,
            })),
        )
        .mockResolvedValueOnce(
            new Response(JSON.stringify({
                email: 'pablo@trainfyre.test',
                roles: ['USER'],
                alertSubscriptions: [],
            })),
        )

    await login('pablo', 'contraseña-de-prueba')
}

afterEach(() => {
    logout('')
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
})

describe('HTTP client', () => {
    it('signs in and sends the DELETE of an incidence with the id in the URL', async () => {
        const fetchMock = vi.fn()
        vi.stubGlobal('fetch', fetchMock)

        await authenticate(fetchMock)

        fetchMock.mockResolvedValueOnce(
            new Response(null, { status: 204 }),
        )

        await api.deleteIncidence(USER_ID)

        const [url, options] = fetchMock.mock.calls.at(-1)!

        expect(url).toBe(`https://api.test/api/v2/incidences/${USER_ID}`)
        expect(options.method).toBe('DELETE')

        expect(options.body).toBeUndefined()

        expect(
            options.headers.Authorization,
        ).toMatch(/^Bearer /)
    })

    it('does not send the token when reading a public resource', async () => {
        const fetchMock = vi.fn()
        vi.stubGlobal('fetch', fetchMock)

        await authenticate(fetchMock)

        fetchMock.mockResolvedValueOnce(
            new Response('{}'),
        )

        await request('/incidences?page=0&size=2', {
            public: true,
        })

        const options = fetchMock.mock.calls.at(-1)![1]

        expect(
            options.headers.Authorization,
        ).toBeUndefined()
    })

    it('removes the session when the backend answers 401', async () => {
        const fetchMock = vi.fn()
        vi.stubGlobal('fetch', fetchMock)

        await authenticate(fetchMock)

        fetchMock.mockResolvedValueOnce(
            new Response('{}', { status: 401 }),
        )

        await expect(
            api.user('me'),
        ).rejects.toThrow()

        expect(getAuthState().session).toBeNull()
    })

    it('rejects premature empty pages', async () => {
        const fetchMock = vi.fn().mockResolvedValue(
            new Response(JSON.stringify({
                content: [],
                page: 0,
                size: 2,
                totalElements: 1,
            })),
        )

        vi.stubGlobal('fetch', fetchMock)

        await expect(
            loadIncidences(new AbortController().signal),
        ).rejects.toThrow('paginación es inconsistente')
    })

    it('does not keep a session if getting the profile fails', async () => {
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(
                new Response(JSON.stringify({
                    accessToken: token(),
                    tokenType: 'Bearer',
                    expiresIn: 900,
                })),
            )
            .mockResolvedValueOnce(
                new Response('{}', { status: 403 }),
            )

        vi.stubGlobal('fetch', fetchMock)

        await expect(
            login('pablo', 'contraseña-de-prueba'),
        ).rejects.toThrow()

        expect(getAuthState().session).toBeNull()
    })
})
