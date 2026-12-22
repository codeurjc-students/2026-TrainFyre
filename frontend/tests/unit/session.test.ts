import { afterEach, describe, expect, it } from 'vitest'

import {
    getAuthState,
    logout,
    publishSession,
    updateCurrentUser,
} from '../../src/api/session'

import type { UserDetails } from '../../src/model'

const ID = '00000000-0000-4000-8000-000000000001'

const current: UserDetails = { email: 'pablo@trainfyre.test', roles: ['ADMIN'], alertSubscriptions: [] }

afterEach(() => {
    logout('')
})

describe('updateCurrentUser', () => {
    function login() {
        publishSession({ id: ID, token: 'token', deadline: Date.now() + 60_000, user: current })
    }

    it('replaces the user data of the current session', () => {
        login()

        updateCurrentUser(ID, { email: 'nuevo@trainfyre.test', roles: ['USER'], alertSubscriptions: [] })

        expect(getAuthState().session?.user).toEqual({
            email: 'nuevo@trainfyre.test',
            roles: ['USER'],
            alertSubscriptions: [],
        })
    })

    it('keeps the roles of the session if the response does not include them', () => {
        login()

        updateCurrentUser(ID, { email: 'nuevo@trainfyre.test', alertSubscriptions: [] })

        expect(getAuthState().session?.user.roles).toEqual(['ADMIN'])
    })

    it('ignores users other than the one of the session', () => {
        login()

        updateCurrentUser('otro', { email: 'nuevo@trainfyre.test', alertSubscriptions: [] })

        expect(getAuthState().session?.user.email).toBe('pablo@trainfyre.test')
    })

    it('ignores the update if there is no session', () => {
        updateCurrentUser(ID, { email: 'nuevo@trainfyre.test', alertSubscriptions: [] })

        expect(getAuthState().session).toBeNull()
    })
})
