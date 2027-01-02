import { afterAll, beforeAll, describe, expect, it } from 'vitest'

import { api, getAuthState, loadSources, login, logout, renewSession } from '../../src/api'
import { ADMIN, unique } from './accounts'

const PASSWORD = 'a-long-password'
const PNG = Uint8Array.from(atob('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=='), char => char.codePointAt(0)!)

describe('an account in the real server', () => {
    const email = `${unique('rider')}@trainfyre.test`

    let id: string

    beforeAll(async () => {
        id = await api.register(email, PASSWORD)
        await login(email, PASSWORD)
    })

    afterAll(async () => {
        if (!getAuthState().session) await login(email, PASSWORD)
        await api.deleteUser(id, PASSWORD)
        logout()
    })

    it('signs in as a user whose email is waiting for confirmation', () => {
        expect(getAuthState().session?.user).toMatchObject({ email, emailConfirmed: false, alertSubscriptions: [], roles: ['USER'] })
    })

    it('goes on with another token', async () => {
        await renewSession(getAuthState().session!)

        await expect(api.user('me')).resolves.toMatchObject({ email })
    })

    it('cannot sign up twice with the same email', async () => {
        await expect(api.register(email, PASSWORD)).rejects.toMatchObject({
            status: 409, message: 'Ya hay una cuenta con ese correo. Inicia sesión o usa otro correo.',
        })
    })

    it('has to write its password to change it', async () => {
        await expect(api.updateUser('me', { password: 'another-long-password', currentPassword: 'wrong-password' })).rejects.toMatchObject({
            status: 403, message: 'La contraseña actual no es correcta.',
        })
    })

    it('has to write its password to delete the account', async () => {
        await expect(api.deleteUser(id, 'wrong-password')).rejects.toMatchObject({
            status: 403, message: 'La contraseña actual no es correcta.',
        })
    })

    it('saves, shows and deletes its picture', async () => {
        expect(await api.avatar('me')).toBeNull()

        await api.uploadAvatar('me', new File([PNG], 'me.png', { type: 'image/png' }))
        expect((await api.avatar('me'))?.size).toBe(PNG.length)

        await api.deleteAvatar('me')
        expect(await api.avatar('me')).toBeNull()
    })

    it('cannot read the state of the sources, which an administrator can', async () => {
        await expect(loadSources()).rejects.toMatchObject({ status: 403 })

        await login(ADMIN.email, ADMIN.password)
        expect(Array.isArray(await loadSources())).toBe(true)
        logout()
    })
})

describe('a wrong sign-in in the real server', () => {
    it('explains it and opens no session', async () => {
        await expect(login(`${unique('nobody')}@trainfyre.test`, PASSWORD)).rejects.toMatchObject({ status: 401 })

        expect(getAuthState().session === null).toBe(true)
    })
})
