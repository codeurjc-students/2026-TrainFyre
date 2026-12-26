import { afterEach, describe, expect, it, vi } from 'vitest'

import { api, login } from '../../src/api'

function answer(status: number, retryAfter?: string) {
    const headers: Record<string, string> = retryAfter === undefined ? {} : { 'Retry-After': retryAfter }

    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json({ detail: 'x' }, { status, headers })))
}

afterEach(() => vi.unstubAllGlobals())

describe('when the server asks to wait', () => {
    it.each([
        ['30', 'Demasiados intentos. Vuelve a probar en un minuto.'],
        ['61', 'Demasiados intentos. Vuelve a probar en un minuto.'],
        ['62', 'Demasiados intentos. Vuelve a probar en 2 minutos.'],
        ['3601', 'Demasiados intentos. Vuelve a probar en 60 minutos.'],
        [undefined, 'Demasiados intentos. Espera un rato antes de volver a probar.'],
        ['Wed, 30 Dec 2026 10:00:00 GMT', 'Demasiados intentos. Espera un rato antes de volver a probar.'],
    ])('after too many attempts, with %s seconds left it says «%s»', async (retryAfter, message) => {
        answer(429, retryAfter)

        await expect(login('pablo@trainfyre.test', 'x')).rejects.toMatchObject({ status: 429, message })
    })

    it('with too many people signing in at once it asks for a few seconds', async () => {
        answer(503, '5')

        await expect(api.requestPasswordRecovery('pablo@trainfyre.test'))
            .rejects.toMatchObject({ status: 503, message: 'Hay mucha gente entrando ahora mismo. Vuelve a probar en unos segundos.' })
    })
})
