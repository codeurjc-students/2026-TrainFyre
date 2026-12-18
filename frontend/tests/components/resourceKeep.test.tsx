// @vitest-environment jsdom
import { act, cleanup, renderHook, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { useResource } from '../../src/hooks/useResource'

afterEach(cleanup)

type Loader = (signal: AbortSignal) => Promise<string>

const never = () => new Promise<string>(() => undefined)

describe('useResource conservando lo anterior', () => {
    it('sin pedirlo, al recargar no hay datos hasta que llega lo nuevo', async () => {
        const loader = vi.fn<Loader>().mockResolvedValueOnce('uno').mockImplementationOnce(never)
        const { result } = renderHook(() => useResource('k', loader))

        await waitFor(() => expect(result.current.data).toBe('uno'))
        act(() => result.current.reload())

        expect(result.current).toMatchObject({ data: undefined, loading: true, refreshing: false })
    })

    it('pidiéndolo, al recargar sigue dando lo anterior, dice que actualiza y apunta cuándo llegó', async () => {
        const loader = vi.fn<Loader>().mockResolvedValueOnce('uno').mockImplementationOnce(never)
        const { result } = renderHook(() => useResource('k', loader, { keepPrevious: true }))

        expect(result.current.updatedAt).toBeUndefined()
        await waitFor(() => expect(result.current.data).toBe('uno'))
        const first = result.current.updatedAt

        act(() => result.current.reload())

        expect(result.current).toMatchObject({ data: 'uno', loading: false, refreshing: true, error: '', refreshError: '' })
        expect(result.current.updatedAt).toBe(first)
    })

    it('al llegar lo nuevo lo sustituye y deja de decir que actualiza', async () => {
        const loader = vi.fn<Loader>().mockResolvedValueOnce('uno').mockResolvedValueOnce('dos')
        const { result } = renderHook(() => useResource('k', loader, { keepPrevious: true }))

        await waitFor(() => expect(result.current.data).toBe('uno'))
        act(() => result.current.reload())

        await waitFor(() => expect(result.current.data).toBe('dos'))
        expect(result.current).toMatchObject({ refreshing: false, refreshError: '', error: '' })
    })

    it('si la recarga falla conserva lo anterior y da el motivo aparte', async () => {
        const loader = vi.fn<Loader>().mockResolvedValueOnce('uno').mockRejectedValueOnce(new Error('sin red'))
        const { result } = renderHook(() => useResource('k', loader, { keepPrevious: true }))

        await waitFor(() => expect(result.current.data).toBe('uno'))
        act(() => result.current.reload())

        await waitFor(() => expect(result.current.refreshError).toBe('sin red'))
        expect(result.current).toMatchObject({ data: 'uno', error: '', loading: false, refreshing: false })
    })

    it('si falla la primera carga no hay nada que conservar y es un error completo', async () => {
        const loader = vi.fn<Loader>().mockRejectedValue(new Error('roto'))
        const { result } = renderHook(() => useResource('k', loader, { keepPrevious: true }))

        await waitFor(() => expect(result.current.error).toBe('roto'))
        expect(result.current).toMatchObject({ data: undefined, loading: false, refreshError: '' })
    })

    it('al cambiar de clave no enseña lo de la clave anterior', async () => {
        const loader = vi.fn<Loader>().mockResolvedValueOnce('uno').mockImplementationOnce(never)
        const { result, rerender } = renderHook(({ id }) => useResource(id, loader, { keepPrevious: true }), { initialProps: { id: 'a' } })

        await waitFor(() => expect(result.current.data).toBe('uno'))
        rerender({ id: 'b' })

        expect(result.current).toMatchObject({ data: undefined, loading: true, refreshing: false, updatedAt: undefined })
    })
})
