// @vitest-environment jsdom
import { act, cleanup, fireEvent, renderHook } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { getAuthState, logout } from '../../src/api'
import { publishSession, updateCurrentUser } from '../../src/api/session'
import { useSessionWatch } from '../../src/hooks/useSessionWatch'

import type { UserDetails } from '../../src/model'

const ID = '00000000-0000-4000-8000-000000000001'
const MINUTE = 60_000
const LIFETIME = 15 * MINUTE
const user: UserDetails = { email: 'pablo@trainfyre.test', roles: ['USER'], alertSubscriptions: [] }

const wait = (ms: number) => act(() => vi.advanceTimersByTimeAsync(ms))

function tokenFor(number: number) {
    return `header.${btoa(JSON.stringify({ sub: ID, roles: ['USER'], number }))}.signature`
}

/** The server renews the session each time with another token, numbered. */
function renewing() {
    let number = 0

    return vi.fn(async () => {
        number++
        return Response.json({ accessToken: tokenFor(number), tokenType: 'Bearer', expiresIn: LIFETIME / 1000 })
    })
}

function signIn() {
    publishSession({ id: ID, token: 'first', deadline: Date.now() + LIFETIME, user })
}

let fetchMock: ReturnType<typeof vi.fn>

beforeEach(() => {
    vi.useFakeTimers({ now: new Date('2026-12-26T10:00:00Z') })
    fetchMock = renewing()
    vi.stubGlobal('fetch', fetchMock)
    signIn()
})

afterEach(() => {
    cleanup()
    logout('')
    vi.unstubAllGlobals()
    vi.useRealTimers()
})

describe('watch of the session', () => {
    it.each([
        ['pressing', () => fireEvent.pointerDown(document.body)],
        ['typing', () => fireEvent.keyDown(document.body)],
        ['scrolling', () => fireEvent.wheel(document.body)],
    ])('renews the session before it expires if the page has been used by %s', async (_name, use) => {
        renderHook(useSessionWatch)
        use()

        await wait(LIFETIME)

        expect(fetchMock).toHaveBeenCalledTimes(1)
        expect(fetchMock).toHaveBeenCalledWith('https://api.test/api/v2/auth/refresh', expect.objectContaining({
            method: 'POST',
            headers: expect.objectContaining({ Authorization: 'Bearer first' }),
        }))
        expect(getAuthState().session).toMatchObject({ id: ID, token: tokenFor(1), user })
    })

    it('goes on as long as the page is used, and keeps the new token after reloading', async () => {
        renderHook(useSessionWatch)

        for (let minute = 0; minute < 60; minute += 5) {
            fireEvent.keyDown(document.body)
            await wait(5 * MINUTE)
        }

        const { session } = getAuthState()
        expect(session?.token).toBe(tokenFor(4))
        expect(JSON.parse(sessionStorage.getItem('trainfyre.session')!)).toEqual(session)
    })

    it('ends the session that nobody uses when it expires, without renewing it', async () => {
        renderHook(useSessionWatch)

        await wait(LIFETIME - MINUTE)
        expect(getAuthState().session).not.toBeNull()

        await wait(MINUTE)
        expect(getAuthState()).toMatchObject({ session: null, notice: 'Tu sesión ha caducado. Vuelve a iniciar sesión.' })
        expect(fetchMock).not.toHaveBeenCalled()
    })

    it('tries again when there is no connection for a moment', async () => {
        fetchMock.mockRejectedValueOnce(new TypeError('no connection'))
        renderHook(useSessionWatch)
        fireEvent.keyDown(document.body)

        await wait(LIFETIME)

        expect(getAuthState().session?.token).toBe(tokenFor(1))
    })

    it('does not ask twice while the server answers', async () => {
        fetchMock.mockReturnValue(new Promise(() => {}))
        renderHook(useSessionWatch)
        fireEvent.keyDown(document.body)

        await wait(LIFETIME - 2 * MINUTE + 20_000)
        fireEvent.keyDown(document.body)
        document.dispatchEvent(new Event('visibilitychange'))

        expect(fetchMock).toHaveBeenCalledTimes(1)
    })

    it('ends the session when the server does not renew it', async () => {
        fetchMock.mockResolvedValue(Response.json({ detail: 'The session can no longer be renewed' }, { status: 401 }))
        renderHook(useSessionWatch)
        fireEvent.keyDown(document.body)

        await wait(LIFETIME - MINUTE)

        expect(getAuthState()).toMatchObject({ session: null, notice: 'Tu sesión ya no es válida. Vuelve a iniciar sesión.' })
    })

    it('does not bring back the session that is closed while the server answers', async () => {
        let answer: (response: Response) => void = () => {}
        fetchMock.mockReturnValue(new Promise<Response>(resolve => { answer = resolve }))
        renderHook(useSessionWatch)
        fireEvent.keyDown(document.body)
        await wait(LIFETIME - 2 * MINUTE)

        logout('')
        answer(Response.json({ accessToken: tokenFor(1), tokenType: 'Bearer', expiresIn: 900 }))
        await wait(0)

        expect(getAuthState().session).toBeNull()
        expect(sessionStorage.getItem('trainfyre.session')).toBeNull()
    })

    it('ends an expired session on coming back to the tab, without waiting', () => {
        renderHook(useSessionWatch)
        vi.setSystemTime(Date.now() + LIFETIME)

        act(() => { globalThis.dispatchEvent(new Event('focus')) })

        expect(getAuthState().session).toBeNull()
    })

    it('leaves nothing running when it is taken away', async () => {
        const { unmount } = renderHook(useSessionWatch)
        fireEvent.keyDown(document.body)
        unmount()

        await wait(LIFETIME)

        expect(fetchMock).not.toHaveBeenCalled()
    })
})

describe('session after reloading the page', () => {
    /** What the page finds when it loads: the module of the session is read again. */
    async function reload() {
        vi.resetModules()

        return (await import('../../src/api/session')).getAuthState().session
    }

    it('is the same one', async () => {
        expect(await reload()).toEqual(getAuthState().session)
    })

    it.each([
        ['it expired meanwhile', () => vi.setSystemTime(Date.now() + LIFETIME)],
        ['there was none', () => sessionStorage.clear()],
        ['what was stored cannot be read', () => sessionStorage.setItem('trainfyre.session', '{')],
    ])('is not there if %s', async (_reason, happen) => {
        happen()

        expect(await reload()).toBeNull()
    })

    it('remembers the lines followed since it signed in', () => {
        const alert = { lines: [1], startTime: '08:00', endTime: '09:00', zone: 'Europe/Madrid', daysOfTheWeek: ['MONDAY' as const], expiration: '2027-01-01T00:00:00Z' }

        updateCurrentUser(ID, { ...user, alertSubscriptions: [alert] })

        expect(JSON.parse(sessionStorage.getItem('trainfyre.session')!).user.alertSubscriptions).toEqual([alert])
    })
})
