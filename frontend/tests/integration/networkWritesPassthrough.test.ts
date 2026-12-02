import { afterEach, describe, expect, it, vi } from 'vitest'

import { networkApi } from '../../src/api'
import { request } from '../../src/api/http'

vi.mock('../../src/api/http', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/http')>(),
    request: vi.fn(),
}))

afterEach(() => vi.resetAllMocks())

describe('errores que no vienen de la API', () => {
    it('se propagan tal cual, sin traducir ni vaciar la caché', async () => {
        const failure = new Error('algo inesperado')

        vi.mocked(request).mockRejectedValue(failure)

        await expect(networkApi.deleteMap('x')).rejects.toBe(failure)
    })
})
