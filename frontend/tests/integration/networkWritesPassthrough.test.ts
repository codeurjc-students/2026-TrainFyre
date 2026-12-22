import { afterEach, describe, expect, it, vi } from 'vitest'

import { networkApi } from '../../src/api'
import { request } from '../../src/api/http'

vi.mock('../../src/api/http', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/http')>(),
    request: vi.fn(),
}))

afterEach(() => vi.resetAllMocks())

describe('errors that do not come from the API', () => {
    it('are propagated as they are, without translating or emptying the cache', async () => {
        const failure = new Error('algo inesperado')

        vi.mocked(request).mockRejectedValue(failure)

        await expect(networkApi.deleteMap('x')).rejects.toBe(failure)
    })
})
