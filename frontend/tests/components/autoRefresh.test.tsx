// @vitest-environment jsdom
import { act, cleanup, renderHook } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { REFRESH_MS, STALE_MS, useAutoRefresh } from '../../src/hooks/useAutoRefresh'
import { useSteady } from '../../src/hooks/useSteady'

const refresh = vi.fn()

function show(state: 'visible' | 'hidden') {
    vi.spyOn(document, 'visibilityState', 'get').mockReturnValue(state)
    act(() => { document.dispatchEvent(new Event('visibilitychange')) })
}

const wait = (ms: number) => act(() => { vi.advanceTimersByTime(ms) })

beforeEach(() => vi.useFakeTimers())

afterEach(() => {
    cleanup()
    vi.useRealTimers()
    vi.restoreAllMocks()
    refresh.mockReset()
})

describe('a page left open', () => {
    it('refreshes every so often while it is in view, counting from the last data', () => {
        const { rerender } = renderHook(({ at }) => useAutoRefresh(at, refresh), { initialProps: { at: new Date() } })

        wait(REFRESH_MS - 1)
        expect(refresh).not.toHaveBeenCalled()
        // Someone pressed «Actualizar»: the count starts again.
        rerender({ at: new Date() })
        wait(REFRESH_MS - 1)
        expect(refresh).not.toHaveBeenCalled()
        wait(1)
        expect(refresh).toHaveBeenCalledOnce()
        // If it failed there is no new data, and it is tried again.
        wait(REFRESH_MS)
        expect(refresh).toHaveBeenCalledTimes(2)
    })

    it('asks for nothing while hidden, and on coming back it refreshes only if the data is old', () => {
        const at = new Date()

        renderHook(() => useAutoRefresh(at, refresh))
        show('hidden')
        wait(STALE_MS - 1)
        show('visible')
        expect(refresh).not.toHaveBeenCalled()

        show('hidden')
        wait(REFRESH_MS * 5)
        expect(refresh).not.toHaveBeenCalled()

        show('visible')
        expect(refresh).toHaveBeenCalledOnce()
    })

    it('can have its own pace, also on coming back', () => {
        const at = new Date()

        renderHook(() => useAutoRefresh(at, refresh, true, 5000))
        show('hidden')
        wait(5000)
        expect(refresh).not.toHaveBeenCalled()
        show('visible')
        expect(refresh).toHaveBeenCalledOnce()
        wait(5000)
        expect(refresh).toHaveBeenCalledTimes(2)
    })

    it.each([
        ['nothing has arrived yet', undefined, true],
        ['it is turned off', new Date(0), false],
    ])('does nothing if %s', (_name, at, enabled) => {
        renderHook(() => useAutoRefresh(at, refresh, enabled))
        show('visible')
        wait(REFRESH_MS * 2)

        expect(refresh).not.toHaveBeenCalled()
    })
})

describe('a value that is only replaced when it says something else', () => {
    it('keeps the first object while its key is the same', () => {
        const first = { n: 1 }
        const third = { n: 3 }
        const { result, rerender } = renderHook(({ value, id }) => useSteady(value, id), { initialProps: { value: first, id: 'a' } })

        rerender({ value: { n: 2 }, id: 'a' })
        expect(result.current).toBe(first)

        rerender({ value: third, id: 'b' })
        expect(result.current).toBe(third)
    })
})
