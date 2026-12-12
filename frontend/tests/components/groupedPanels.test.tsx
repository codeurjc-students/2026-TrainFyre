// @vitest-environment jsdom
import { act, cleanup, renderHook, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { IncidencePanel } from '../../src/components/network/IncidencePanel'
import { useRightInset } from '../../src/hooks/useRightInset'
import { render } from './render'

import type { IncidenceGroup } from '../../src/model'

const incidence = {
    id: '00000000-0000-4000-8000-000000000a01',
    affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['101', '102'] },
    occurrence: { timestamp: '2026-12-01T09:30:00Z', duration: 'PT2H' },
    description: { name: 'Manifestación', summary: 'Resumen' },
    classification: { severity: 'HIGH' as const, cause: 'OTHER' as const },
}

function line(id: number, hasGeometry?: boolean) {
    return { id, externalId: `10${id}`, shortName: `L${id}`, longName: `Línea ${id}: Norte - Sur`, type: 'METRO' as const, color: '2DBEF0', textColor: 'FFFFFF', hasGeometry }
}

const group = (lines = [line(1, true), line(2, true)], duration = 'PT2H'): IncidenceGroup => ({
    incidence: { ...incidence, occurrence: { ...incidence.occurrence, duration } },
    severity: 'HIGH',
    until: new Date('2026-12-01T11:30:00Z'),
    lines,
})

afterEach(() => {
    cleanup()
    vi.unstubAllGlobals()
})

describe('IncidencePanel', () => {
    it('es un solo aviso con su gravedad en palabras, cuántas líneas toca, hasta cuándo y las placas de cada una', () => {
        render(<IncidencePanel group={group()} selected={false} />)

        const panel = screen.getByRole('article', { name: 'Alta. Manifestación. 2 líneas' })

        expect(within(panel).getByRole('heading', { name: /Alta\. Manifestación/ })).toBeInTheDocument()
        expect(within(panel).getByText('2 líneas afectadas')).toBeInTheDocument()
        expect(within(panel).getByText(/Hasta las/)).toBeInTheDocument()
        expect(within(panel).getByRole('list', { name: 'Líneas afectadas' })).toHaveTextContent('L1L2')
        expect(within(panel).getByRole('link', { name: /Ver incidencia/ })).toHaveAttribute('href', `/incidencias/${incidence.id}`)
        expect(panel).toHaveAttribute('data-lines', '1 2')
        expect(panel).not.toHaveAttribute('aria-current')
    })

    it('con una sola línea dice su recorrido; un aviso instantáneo no dice hasta cuándo', () => {
        render(<IncidencePanel group={group([line(1)], 'PT0S')} selected />)

        expect(screen.getByText('Norte - Sur')).toBeInTheDocument()
        expect(screen.queryByText(/Hasta las/)).not.toBeInTheDocument()
        expect(screen.getByRole('article')).toHaveAttribute('aria-current', 'true')
    })

    it('ofrece enseñar en el mapa todas sus líneas si alguna tiene trazado y hay mapa que lo atienda', async () => {
        const onLocate = vi.fn()

        render(<IncidencePanel group={group()} selected={false} onLocate={onLocate} />)
        await userEvent.click(screen.getByRole('button', { name: /Ver en el mapa/ }))

        expect(onLocate).toHaveBeenCalledWith([1, 2])
    })

    it.each([
        ['sin mapa que lo atienda', group(), undefined],
        ['sin ninguna línea con trazado', group([line(1), line(2)]), vi.fn()],
    ])('no ofrece enseñarlo en el mapa %s', (_name, value, onLocate) => {
        render(<IncidencePanel group={value} selected={false} onLocate={onLocate} />)

        expect(screen.queryByRole('button', { name: /Ver en el mapa/ })).not.toBeInTheDocument()
    })
})

describe('useRightInset', () => {
    function mount(left: number) {
        const element = document.createElement('div')

        element.id = 'panel'
        element.getBoundingClientRect = () => ({ left } as DOMRect)
        document.body.append(element)

        return element
    }

    afterEach(() => document.getElementById('panel')?.remove())

    it('mide cuánto tapa el panel por la derecha y lo vuelve a medir cuando cambia el tamaño', () => {
        const observed = { callback: () => undefined as void, disconnect: vi.fn() }

        vi.stubGlobal('ResizeObserver', class {
            constructor(callback: () => void) { observed.callback = callback }
            observe() { /* sin efecto */ }
            disconnect() { observed.disconnect() }
        })
        vi.stubGlobal('innerWidth', 1440)
        const element = mount(1000)
        const { result, unmount } = renderHook(() => useRightInset('panel', true))

        expect(result.current.right).toBe(440)

        element.getBoundingClientRect = () => ({ left: 900 } as DOMRect)
        act(() => observed.callback())

        expect(result.current.right).toBe(540)

        unmount()

        expect(observed.disconnect).toHaveBeenCalled()
    })

    it('no tapa nada si está desactivado o el elemento no existe, y sin ResizeObserver mide una vez', () => {
        vi.stubGlobal('innerWidth', 1440)
        mount(1000)

        expect(renderHook(() => useRightInset('panel', false)).result.current.right).toBe(0)
        expect(renderHook(() => useRightInset('otro', true)).result.current.right).toBe(0)

        vi.stubGlobal('ResizeObserver', undefined)

        expect(renderHook(() => useRightInset('panel', true)).result.current.right).toBe(440)
    })
})

describe('IncidencePanel: nombres y variante compacta', () => {
    it('el nombre accesible incluye la línea o cuántas son, para que dos avisos con el mismo título se distingan', () => {
        render(<><IncidencePanel group={group([line(1)])} selected={false} /><IncidencePanel group={group([line(2)])} selected={false} /><IncidencePanel group={group()} selected={false} /></>)

        expect(screen.getByRole('article', { name: 'Alta. Manifestación. Línea L1' })).toBeInTheDocument()
        expect(screen.getByRole('article', { name: 'Alta. Manifestación. Línea L2' })).toBeInTheDocument()
        expect(screen.getByRole('article', { name: 'Alta. Manifestación. 2 líneas' })).toBeInTheDocument()
    })

    it('los textos para lectores dicen "la línea L1" o "las 2 líneas" y no llevan dos puntos sueltos', async () => {
        render(<><IncidencePanel group={group([line(1, true)])} selected={false} onLocate={vi.fn()} /><IncidencePanel group={group()} selected={false} onLocate={vi.fn()} /></>)

        expect(screen.getByRole('button', { name: 'Ver en el mapa la línea L1' })).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Ver en el mapa las 2 líneas de esta incidencia' })).toBeInTheDocument()
        expect(screen.getAllByRole('link', { name: 'Ver incidencia Manifestación' })).toHaveLength(2)
    })

    it('una sola línea usa la variante compacta y varias, la larga', () => {
        const { container } = render(<><IncidencePanel group={group([line(1)])} selected={false} /><IncidencePanel group={group()} selected={false} /></>)
        const [single, several] = Array.from(container.querySelectorAll('article'))

        expect(single.className).toMatch(/compact/)
        expect(several.className).not.toMatch(/compact/)
    })
})
