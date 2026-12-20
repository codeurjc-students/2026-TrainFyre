// @vitest-environment jsdom
import { act, cleanup, renderHook, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { SiteHeader } from '../../src/components/SiteHeader'
import { useScrollHidden } from '../../src/hooks/useScrollHidden'
import { render } from './render'

afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
})

const nav = () => screen.getByRole('navigation', { name: 'Navegación principal' })

describe('barra de navegación', () => {
    it.each([
        ['/', '0'],
        ['/incidencias', '1'],
        ['/incidencias/nueva', '1'],
        ['/estadisticas', '2'],
    ])('en %s el bloque de «estás aquí» se coloca en la posición %s', (route, index) => {
        render(<SiteHeader />, { route })

        expect(nav()).toHaveAttribute('data-active', 'true')
        expect(nav().style.getPropertyValue('--index')).toBe(index)
        expect(nav().style.getPropertyValue('--count')).toBe('3')
    })

    it.each(['/acceso', '/registro', '/no-existe'])('en %s ninguna sección está activa y el bloque no se ve', route => {
        render(<SiteHeader />, { route })

        expect(nav()).toHaveAttribute('data-active', 'false')
        expect(nav().style.getPropertyValue('--index')).toBe('0')
    })

    it('lleva un icono dibujado por sección, que no se lee: cada sección se nombra por su texto', () => {
        render(<SiteHeader />, { route: '/' })

        const icons = nav().querySelectorAll('svg')

        expect(icons).toHaveLength(3)
        expect([...icons].every(icon => icon.getAttribute('aria-hidden') === 'true')).toBe(true)
        expect(screen.getByRole('link', { name: 'Mi red' })).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Incidencias' })).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Estadísticas' })).toBeInTheDocument()
    })

    it('empieza a la vista', () => {
        render(<SiteHeader />, { route: '/' })

        expect(nav()).toHaveAttribute('data-hidden', 'false')
    })
})

describe('esconder la barra al bajar', () => {
    function scrollTo(y: number) {
        Object.defineProperty(globalThis, 'scrollY', { value: y, configurable: true, writable: true })
        act(() => { globalThis.dispatchEvent(new Event('scroll')) })
    }

    beforeEach(() => {
        Object.defineProperty(globalThis, 'innerHeight', { value: 800, configurable: true, writable: true })
        Object.defineProperty(document.documentElement, 'scrollHeight', { value: 5000, configurable: true })
        scrollTo(0)
    })

    it('empieza visible', () => {
        const { result } = renderHook(() => useScrollHidden())

        expect(result.current).toBe(false)
    })

    it('se esconde al bajar y reaparece al subir', () => {
        const { result } = renderHook(() => useScrollHidden())

        scrollTo(300)
        expect(result.current).toBe(true)

        scrollTo(250)
        expect(result.current).toBe(false)

        scrollTo(400)
        expect(result.current).toBe(true)
    })

    it('arriba del todo siempre se ve', () => {
        const { result } = renderHook(() => useScrollHidden())

        scrollTo(300)
        expect(result.current).toBe(true)

        scrollTo(40)
        expect(result.current).toBe(false)
    })

    it('al final de la página se ve', () => {
        const { result } = renderHook(() => useScrollHidden())

        scrollTo(300)
        expect(result.current).toBe(true)

        scrollTo(4200)
        expect(result.current).toBe(false)
    })

    it('un temblor pequeño no la mueve, pero un desplazamiento lento se va acumulando hasta contar', () => {
        const { result } = renderHook(() => useScrollHidden())

        scrollTo(200)
        expect(result.current).toBe(true)

        scrollTo(196)
        scrollTo(192)
        expect(result.current).toBe(true)

        scrollTo(188)
        expect(result.current).toBe(false)
    })

    it('deja de escuchar al desmontarse', () => {
        const remove = vi.spyOn(globalThis, 'removeEventListener')
        const { unmount } = renderHook(() => useScrollHidden())

        unmount()

        expect(remove).toHaveBeenCalledWith('scroll', expect.any(Function))
    })
})
