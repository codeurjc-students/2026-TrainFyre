// @vitest-environment jsdom
import { renderHook } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { RESTORE_TIMEOUT_MS, useScrollMemory } from '../../src/hooks/useScrollMemory'

interface Props {
    readonly path: string
    readonly entry: string
    readonly back: boolean
}

let height = 0
let observed: (() => void) | undefined
const scrollTo = vi.fn()
const disconnect = vi.fn()

function scrollBy(y: number) {
    vi.stubGlobal('scrollY', y)
    globalThis.dispatchEvent(new Event('scroll'))
}

function mount(initial: Props) {
    return renderHook(({ path, entry, back }: Props) => useScrollMemory(path, entry, back), { initialProps: initial })
}

beforeEach(() => {
    height = 0
    observed = undefined
    vi.stubGlobal('innerHeight', 800)
    vi.stubGlobal('scrollTo', scrollTo)
    vi.spyOn(document.documentElement, 'scrollHeight', 'get').mockImplementation(() => height)
    vi.stubGlobal('ResizeObserver', class {
        constructor(callback: () => void) { observed = callback }
        observe() {}
        disconnect() {
            observed = undefined
            disconnect()
        }
    })
})

afterEach(() => {
    vi.useRealTimers()
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
    scrollTo.mockReset()
    disconnect.mockReset()
})

describe('recuerdo del desplazamiento', () => {
    it('al ir a otra página empieza arriba y deja el desplazamiento en manos de la aplicación', () => {
        Object.defineProperty(history, 'scrollRestoration', { value: 'auto', writable: true, configurable: true })
        mount({ path: '/incidencias', entry: 'a', back: false })

        expect(scrollTo).toHaveBeenCalledWith({ top: 0 })
        expect(history.scrollRestoration).toBe('manual')
    })

    it('al volver atrás espera a que la página crezca y vuelve al punto en que se dejó', () => {
        const { rerender } = mount({ path: '/incidencias', entry: 'lista', back: false })

        scrollBy(1500)
        rerender({ path: '/incidencias/1', entry: 'detalle', back: false })
        scrollTo.mockClear()

        rerender({ path: '/incidencias', entry: 'lista', back: true })
        // Still loading: the page does not reach that point.
        expect(scrollTo).not.toHaveBeenCalled()

        height = 2400
        observed?.()

        expect(scrollTo).toHaveBeenCalledWith({ top: 1500 })
        expect(disconnect).toHaveBeenCalled()
    })

    it('si ya mide lo bastante, vuelve enseguida', () => {
        height = 5000
        const { rerender } = mount({ path: '/', entry: 'inicio', back: false })

        scrollBy(900)
        rerender({ path: '/estadisticas', entry: 'stats', back: false })
        rerender({ path: '/', entry: 'inicio', back: true })

        expect(scrollTo).toHaveBeenLastCalledWith({ top: 900 })
    })

    it('al volver a una entrada que se dejó arriba, o sin punto guardado, empieza arriba', () => {
        const { rerender } = mount({ path: '/', entry: 'inicio', back: false })

        rerender({ path: '/cuenta', entry: 'cuenta', back: false })
        rerender({ path: '/', entry: 'inicio', back: true })
        rerender({ path: '/acceso', entry: 'nueva', back: true })

        expect(scrollTo.mock.calls.every(([options]) => options.top === 0)).toBe(true)
    })

    it('ir hacia delante a una página ya visitada por un enlace también empieza arriba', () => {
        height = 5000
        const { rerender } = mount({ path: '/', entry: 'inicio', back: false })

        scrollBy(700)
        rerender({ path: '/cuenta', entry: 'cuenta', back: false })
        rerender({ path: '/', entry: 'inicio', back: false })

        expect(scrollTo).toHaveBeenLastCalledWith({ top: 0 })
    })

    it('cambiar solo los filtros de la dirección no mueve la vista', () => {
        const { rerender } = mount({ path: '/incidencias', entry: 'a', back: false })

        scrollTo.mockClear()
        rerender({ path: '/incidencias', entry: 'b', back: false })

        expect(scrollTo).not.toHaveBeenCalled()
    })

    it.each(['wheel', 'touchstart', 'keydown', 'pointerdown'])('si la persona se mueve antes (%s), deja de buscar el punto', type => {
        const { rerender } = mount({ path: '/incidencias', entry: 'lista', back: false })

        scrollBy(1500)
        rerender({ path: '/incidencias/1', entry: 'detalle', back: false })
        rerender({ path: '/incidencias', entry: 'lista', back: true })
        scrollTo.mockClear()

        globalThis.dispatchEvent(new Event(type))
        height = 2400
        observed?.()

        expect(scrollTo).not.toHaveBeenCalled()
    })

    it('se rinde si la página no llega a crecer a tiempo', () => {
        vi.useFakeTimers()
        const { rerender } = mount({ path: '/incidencias', entry: 'lista', back: false })

        scrollBy(1500)
        rerender({ path: '/incidencias/1', entry: 'detalle', back: false })
        rerender({ path: '/incidencias', entry: 'lista', back: true })
        scrollTo.mockClear()

        vi.advanceTimersByTime(RESTORE_TIMEOUT_MS)

        expect(disconnect).toHaveBeenCalled()
    })

    it('sin ResizeObserver lo intenta una vez y deja de escuchar al desmontar', () => {
        vi.stubGlobal('ResizeObserver', undefined)
        height = 5000
        const { rerender, unmount } = mount({ path: '/', entry: 'inicio', back: false })

        scrollBy(400)
        rerender({ path: '/x', entry: 'x', back: false })
        rerender({ path: '/', entry: 'inicio', back: true })

        expect(scrollTo).toHaveBeenLastCalledWith({ top: 400 })

        unmount()
        scrollBy(10)
    })
})
