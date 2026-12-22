// @vitest-environment jsdom
import { act, cleanup, renderHook, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { ApiError } from '../../src/api'
import { useResource } from '../../src/hooks/useResource'

afterEach(cleanup)

type Loader = (signal: AbortSignal) => Promise<string>

const never = () => new Promise<string>(() => undefined)

describe('useResource keeping the previous data', () => {
    it('without requesting it, on reload there is no data until the new data arrives', async () => {
        const loader = vi.fn<Loader>().mockResolvedValueOnce('uno').mockImplementationOnce(never)
        const { result } = renderHook(() => useResource('k', loader))

        await waitFor(() => expect(result.current.data).toBe('uno'))
        act(() => result.current.reload())

        expect(result.current).toMatchObject({ data: undefined, loading: true, refreshing: false })
    })

    it('requesting it, on reload it still gives the previous data, says that it refreshes and notes when it arrived', async () => {
        const loader = vi.fn<Loader>().mockResolvedValueOnce('uno').mockImplementationOnce(never)
        const { result } = renderHook(() => useResource('k', loader, { keepPrevious: true }))

        expect(result.current.updatedAt).toBeUndefined()
        await waitFor(() => expect(result.current.data).toBe('uno'))
        const first = result.current.updatedAt

        act(() => result.current.reload())

        expect(result.current).toMatchObject({ data: 'uno', loading: false, refreshing: true, error: '', refreshError: '' })
        expect(result.current.updatedAt).toBe(first)
    })

    it('when the new data arrives it replaces it and stops saying that it refreshes', async () => {
        const loader = vi.fn<Loader>().mockResolvedValueOnce('uno').mockResolvedValueOnce('dos')
        const { result } = renderHook(() => useResource('k', loader, { keepPrevious: true }))

        await waitFor(() => expect(result.current.data).toBe('uno'))
        act(() => result.current.reload())

        await waitFor(() => expect(result.current.data).toBe('dos'))
        expect(result.current).toMatchObject({ refreshing: false, refreshError: '', error: '' })
    })

    it('if the reload fails it keeps the previous data and gives the reason apart', async () => {
        const loader = vi.fn<Loader>().mockResolvedValueOnce('uno').mockRejectedValueOnce(new Error('sin red'))
        const { result } = renderHook(() => useResource('k', loader, { keepPrevious: true }))

        await waitFor(() => expect(result.current.data).toBe('uno'))
        act(() => result.current.reload())

        await waitFor(() => expect(result.current.refreshError).toBe('sin red'))
        expect(result.current).toMatchObject({ data: 'uno', error: '', loading: false, refreshing: false })
    })

    it('if the first load fails there is nothing to keep and it is a complete error', async () => {
        const loader = vi.fn<Loader>().mockRejectedValue(new Error('roto'))
        const { result } = renderHook(() => useResource('k', loader, { keepPrevious: true }))

        await waitFor(() => expect(result.current.error).toBe('roto'))
        expect(result.current).toMatchObject({ data: undefined, loading: false, refreshError: '' })
    })

    it('on changing the key it does not show the data of the previous key', async () => {
        const loader = vi.fn<Loader>().mockResolvedValueOnce('uno').mockImplementationOnce(never)
        const { result, rerender } = renderHook(({ id }) => useResource(id, loader, { keepPrevious: true }), { initialProps: { id: 'a' } })

        await waitFor(() => expect(result.current.data).toBe('uno'))
        rerender({ id: 'b' })

        expect(result.current).toMatchObject({ data: undefined, loading: true, refreshing: false, updatedAt: undefined })
    })
})

describe('useResource with what does not exist', () => {
    it.each([
        ['a 404 says that it does not exist', new ApiError(404, 'No existe.'), true],
        ['another error allows retrying', new ApiError(503, 'Fuera de servicio.'), false],
        ['a network failure allows retrying', new TypeError('Failed to fetch'), false],
    ])('%s', async (_case, reason, missing) => {
        const loader = vi.fn<Loader>().mockRejectedValue(reason)
        const { result } = renderHook(() => useResource('k', loader))

        await waitFor(() => expect(result.current.error).not.toBe(''))
        expect(result.current.missing).toBe(missing)
    })

    it('if there was already something to show, a 404 on reload does not mark it as missing', async () => {
        const loader = vi.fn<Loader>().mockResolvedValueOnce('uno').mockRejectedValueOnce(new ApiError(404, 'No existe.'))
        const { result } = renderHook(() => useResource('k', loader, { keepPrevious: true }))

        await waitFor(() => expect(result.current.data).toBe('uno'))
        act(() => result.current.reload())

        await waitFor(() => expect(result.current.refreshError).toBe('No existe.'))
        expect(result.current.missing).toBe(false)
    })
})
