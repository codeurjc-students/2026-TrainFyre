import { readIdentity, tokenDeadline } from '../model'
import { request } from './http'
import { beginLogin, isCurrentLogin, publishSession, replaceToken } from './session'

import type { TokenResponse, UserDetails } from '../model'
import type { Session } from './session'

export function validateUser(user: UserDetails): UserDetails {
    if (
        !user ||
        typeof user.email !== 'string' ||
        !Array.isArray(user.alertSubscriptions)
    ) {
        throw new Error('El backend devolvió un perfil no válido.')
    }

    if (user.roles !== undefined && !Array.isArray(user.roles)) {
        throw new TypeError('El campo roles debe ser un array.')
    }

    return user
}

export async function login(email: string, password: string): Promise<void> {
    const attempt = beginLogin()

    const response = await request<TokenResponse>('/auth/login', {
        method: 'POST',
        public: true,
        body: { email, password },
    })

    const identity = readIdentity(response.accessToken)
    const deadline = tokenDeadline(response)

    // The session is not published until the profile has been retrieved correctly.
    const user = validateUser(await request<UserDetails>('/users/me', {
        token: response.accessToken,
    }))

    if (!isCurrentLogin(attempt)) {
        throw new Error('El inicio de sesión se ha cancelado.')
    }

    if (deadline <= Date.now()) {
        throw new Error('La sesión caducó durante el inicio de sesión. Inténtalo de nuevo.')
    }

    publishSession({
        id: identity.id,
        token: response.accessToken,
        deadline,
        user: { ...user, roles: user.roles ?? identity.roles },
    })
}

/** Asks the server for another token, so `session` goes on without asking for the password. */
export async function renewSession({ token }: Session): Promise<void> {
    const response = await request<TokenResponse>('/auth/refresh', { method: 'POST', token })

    replaceToken(token, response.accessToken, tokenDeadline(response))
}
