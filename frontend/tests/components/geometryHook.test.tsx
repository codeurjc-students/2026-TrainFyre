// @vitest-environment jsdom
import { renderHook, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { clearMapCache } from '../../src/api'
import { loadGeometry } from '../../src/api/client'
import { useGeometry } from '../../src/hooks/useMapCatalog'

import type { LineFeatureCollection } from '../../src/model'

vi.mock('../../src/api/client', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/client')>(),
    loadGeometry: vi.fn(),
}))

const collection: LineFeatureCollection = { type: 'FeatureCollection', features: [] }

afterEach(() => {
    clearMapCache()
    vi.resetAllMocks()
})

describe('useGeometry', () => {
    it('no pide nada mientras el mapa esté plegado ni sin mapa elegido', async () => {
        const folded = renderHook(() => useGeometry('a', false))
        const none = renderHook(() => useGeometry(undefined, true))

        await waitFor(() => expect(folded.result.current.loading).toBe(false))
        await waitFor(() => expect(none.result.current.loading).toBe(false))
        expect(folded.result.current.data).toBeUndefined()
        expect(loadGeometry).not.toHaveBeenCalled()
    })

    it('lo pide al desplegarse y lo devuelve ya en el primer render la siguiente vez', async () => {
        vi.mocked(loadGeometry).mockResolvedValue(collection)

        const first = renderHook(() => useGeometry('a', true))

        await waitFor(() => expect(first.result.current.data).toBe(collection))

        const second = renderHook(() => useGeometry('a', true))

        expect(second.result.current.data).toBe(collection)
        expect(second.result.current.loading).toBe(false)
        expect(loadGeometry).toHaveBeenCalledOnce()
    })
})
