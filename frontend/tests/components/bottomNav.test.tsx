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

describe('navigation bar', () => {
    it.each([
        ['/', '0'],
        ['/incidencias', '1'],
        ['/incidencias/nueva', '1'],
        ['/estadisticas', '2'],
    ])('on %s the "you are here" block is placed at position %s', (route, index) => {
        render(<SiteHeader />, { route })

        expect(nav()).toHaveAttribute('data-active', 'true')
        expect(nav().style.getPropertyValue('--index')).toBe(index)
        expect(nav().style.getPropertyValue('--count')).toBe('3')
    })

    it.each(['/acceso', '/registro', '/no-existe'])('on %s no section is active and the block is not seen', route => {
        render(<SiteHeader />, { route })

        expect(nav()).toHaveAttribute('data-active', 'false')
        expect(nav().style.getPropertyValue('--index')).toBe('0')
    })

    it('has a drawn icon per section, which is not read: each section is named by its text', () => {
        render(<SiteHeader />, { route: '/' })

        const icons = nav().querySelectorAll('svg')

        expect(icons).toHaveLength(3)
        expect([...icons].every(icon => icon.getAttribute('aria-hidden') === 'true')).toBe(true)
        expect(screen.getByRole('link', { name: 'Mi red' })).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Incidencias' })).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Estadísticas' })).toBeInTheDocument()
    })

    it('starts in view', () => {
        render(<SiteHeader />, { route: '/' })

        expect(nav()).toHaveAttribute('data-hidden', 'false')
    })
})

describe('hide the bar on scrolling down', () => {
    function scrollTo(y: number) {
        Object.defineProperty(globalThis, 'scrollY', { value: y, configurable: true, writable: true })
        act(() => { globalThis.dispatchEvent(new Event('scroll')) })
    }

    beforeEach(() => {
        Object.defineProperty(globalThis, 'innerHeight', { value: 800, configurable: true, writable: true })
        Object.defineProperty(document.documentElement, 'scrollHeight', { value: 5000, configurable: true })
        scrollTo(0)
    })

    it('starts visible', () => {
        const { result } = renderHook(() => useScrollHidden())

        expect(result.current).toBe(false)
    })

    it('hides on scrolling down and reappears on scrolling up', () => {
        const { result } = renderHook(() => useScrollHidden())

        scrollTo(300)
        expect(result.current).toBe(true)

        scrollTo(250)
        expect(result.current).toBe(false)

        scrollTo(400)
        expect(result.current).toBe(true)
    })

    it('at the very top it is always seen', () => {
        const { result } = renderHook(() => useScrollHidden())

        scrollTo(300)
        expect(result.current).toBe(true)

        scrollTo(40)
        expect(result.current).toBe(false)
    })

    it('at the end of the page it is seen', () => {
        const { result } = renderHook(() => useScrollHidden())

        scrollTo(300)
        expect(result.current).toBe(true)

        scrollTo(4200)
        expect(result.current).toBe(false)
    })

    it('a small tremor does not move it, but a slow scroll adds up until it counts', () => {
        const { result } = renderHook(() => useScrollHidden())

        scrollTo(200)
        expect(result.current).toBe(true)

        scrollTo(196)
        scrollTo(192)
        expect(result.current).toBe(true)

        scrollTo(188)
        expect(result.current).toBe(false)
    })

    it('stops listening on unmount', () => {
        const remove = vi.spyOn(globalThis, 'removeEventListener')
        const { unmount } = renderHook(() => useScrollHidden())

        unmount()

        expect(remove).toHaveBeenCalledWith('scroll', expect.any(Function))
    })
})
