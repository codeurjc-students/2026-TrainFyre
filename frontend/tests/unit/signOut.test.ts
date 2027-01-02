import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import type { UserDetails } from '../../src/model'

type Tab = typeof import('../../src/api/session')

const ID = '00000000-0000-4000-8000-000000000001'
const OTHER_ID = '00000000-0000-4000-8000-000000000002'
const user: UserDetails = { email: 'pablo@trainfyre.test', roles: ['USER'], alertSubscriptions: [] }

/** Each tab of a browser has its own copy of the module, and so its own session. */
async function openTab(id: string, token: string): Promise<Tab> {
    vi.resetModules()
    const tab = await import('../../src/api/session')
    tab.publishSession({ id, token, deadline: Date.now() + 60_000, user })

    return tab
}

const messagesDelivered = () => new Promise(resolve => setTimeout(resolve, 50))

describe('signing out with several tabs open', () => {
    let first: Tab
    let second: Tab

    beforeEach(async () => {
        first = await openTab(ID, 'first')
        second = await openTab(ID, 'second')
    })

    afterEach(() => vi.unstubAllGlobals())

    it('closes the session of the same account in the other tabs', async () => {
        first.signOut()

        expect(first.getAuthState().session).toBeNull()
        await vi.waitFor(() => expect(second.getAuthState().session).toBeNull())
        expect(second.getAuthState().notice).toBe('Has cerrado la sesión.')
    })

    it('does not close the session of another account', async () => {
        const another = await openTab(OTHER_ID, 'another')

        first.signOut()

        await vi.waitFor(() => expect(second.getAuthState().session).toBeNull())
        expect(another.getAuthState().session?.id).toBe(OTHER_ID)
    })

    it('does not close the others when a session only expires', async () => {
        first.logout('Tu sesión ha caducado. Vuelve a iniciar sesión.')

        await messagesDelivered()
        expect(second.getAuthState().session?.id).toBe(ID)
    })

    it('still closes its own session in a browser that cannot tell the other tabs', async () => {
        vi.stubGlobal('BroadcastChannel', undefined)
        const alone = await openTab(ID, 'alone')

        alone.signOut()

        expect(alone.getAuthState().session).toBeNull()
    })
})
