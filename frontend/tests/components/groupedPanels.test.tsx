// @vitest-environment jsdom
import { act, cleanup, renderHook, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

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

const map = {
    id: '22222222-2222-4222-8222-222222222201',
    provider: 'seed',
    externalId: '1',
    name: 'Metro',
    timezone: 'Europe/Madrid',
    country: 'ES',
    website: null,
    lastUpdatedAt: '2026-10-02T00:00:00Z',
    lines: [],
}

const group = (lines = [line(1, true), line(2, true)], duration = 'PT2H', others: IncidenceGroup['others'] = []): IncidenceGroup => ({
    incidence: { ...incidence, occurrence: { ...incidence.occurrence, duration } },
    severity: 'HIGH',
    until: new Date('2026-12-01T11:30:00Z'),
    lines,
    map,
    others,
})

// While the incidence is in progress.
beforeEach(() => vi.useFakeTimers({ now: new Date('2026-12-01T10:00:00Z'), toFake: ['Date'] }))

afterEach(() => {
    cleanup()
    vi.useRealTimers()
    vi.unstubAllGlobals()
})

describe('IncidencePanel', () => {
    it('keeps the less serious ones folded, and unfolded each one says its severity and leads to its incidence', async () => {
        const other = (n: number, severity: 'LOW' | 'INFORMATIONAL', name: string) => ({
            ...incidence, id: `00000000-0000-4000-8000-000000000b0${n}`, description: { name, summary: 'Resumen' }, classification: { severity, cause: 'OTHER' as const },
        })

        render(<IncidencePanel group={group(undefined, undefined, [other(1, 'LOW', 'Ascensor averiado'), other(2, 'INFORMATIONAL', 'Nuevos horarios')])} selected={false} />)

        const more = screen.getByText('Y 2 incidencias más')

        expect(more.closest('details')).not.toHaveAttribute('open')

        await userEvent.setup({ advanceTimers: vi.advanceTimersByTime }).click(more)

        expect(more.closest('details')).toHaveAttribute('open')
        expect(screen.getByRole('link', { name: 'Baja. Ascensor averiado' })).toHaveAttribute('href', '/incidencias/00000000-0000-4000-8000-000000000b01')
        expect(screen.getByRole('link', { name: 'Informativa. Nuevos horarios' })).toBeInTheDocument()
    })

    it('says it in the singular with only one more, and nothing if there are no more', () => {
        const { rerender } = render(<IncidencePanel group={group(undefined, undefined, [incidence])} selected={false} />)

        expect(screen.getByText('Y 1 incidencia más')).toBeInTheDocument()

        rerender(<IncidencePanel group={group()} selected={false} />)

        expect(screen.queryByText(/más$/)).not.toBeInTheDocument()
    })

    it('is a single notice with its severity in words, how many lines it touches, until when and the plates of each one', () => {
        render(<IncidencePanel group={group()} selected={false} />)

        const panel = screen.getByRole('article', { name: 'Alta. Manifestación. 2 líneas' })

        expect(within(panel).getByRole('heading', { name: /Alta\. Manifestación/ })).toBeInTheDocument()
        expect(within(panel).getByText('2 líneas afectadas')).toBeInTheDocument()
        expect(within(panel).getByText(/^Hasta /)).toBeInTheDocument()
        expect(within(panel).getByRole('list', { name: 'Líneas afectadas' })).toHaveTextContent('L1L2')
        expect(within(panel).getByRole('link', { name: /Ver incidencia/ })).toHaveAttribute('href', `/incidencias/${incidence.id}`)
        expect(panel).toHaveAttribute('data-lines', '1 2')
        expect(panel).not.toHaveAttribute('aria-current')
    })

    it('with a single line it says its route; an instant notice does not say until when', () => {
        render(<IncidencePanel group={group([line(1)], 'PT0S')} selected />)

        expect(screen.getByText('Norte - Sur')).toBeInTheDocument()
        expect(screen.queryByText(/^Hasta /)).not.toBeInTheDocument()
        expect(screen.getByRole('article')).toHaveAttribute('aria-current', 'true')
    })

    it('offers to show all its lines on the map if one has geometry and there is a map to handle it', async () => {
        const onLocate = vi.fn()

        render(<IncidencePanel group={group()} selected={false} onLocate={onLocate} />)
        await userEvent.click(screen.getByRole('button', { name: /Ver en el mapa/ }))

        expect(onLocate).toHaveBeenCalledWith([1, 2])
    })

    it.each([
        ['without a map to handle it', group(), undefined],
        ['without any line with geometry', group([line(1), line(2)]), vi.fn()],
        ['with a single line, which has its own link', group([line(1, true)]), vi.fn()],
    ])('does not offer to show it on the map %s', (_name, value, onLocate) => {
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

    it('measures how much the panel covers on the right and measures it again when the size changes', () => {
        const observed = { callback: () => undefined as void, disconnect: vi.fn() }

        vi.stubGlobal('ResizeObserver', class {
            constructor(callback: () => void) { observed.callback = callback }
            observe() { /* no effect */ }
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

    it('covers nothing if disabled or without the element, and without ResizeObserver measures once', () => {
        vi.stubGlobal('innerWidth', 1440)
        mount(1000)

        expect(renderHook(() => useRightInset('panel', false)).result.current.right).toBe(0)
        expect(renderHook(() => useRightInset('otro', true)).result.current.right).toBe(0)

        vi.stubGlobal('ResizeObserver', undefined)

        expect(renderHook(() => useRightInset('panel', true)).result.current.right).toBe(440)
    })
})

describe('IncidencePanel: names and compact version', () => {
    it('the accessible name includes the line or how many there are, so that two notices with the same title differ', () => {
        render(<><IncidencePanel group={group([line(1)])} selected={false} /><IncidencePanel group={group([line(2)])} selected={false} /><IncidencePanel group={group()} selected={false} /></>)

        expect(screen.getByRole('article', { name: 'Alta. Manifestación. Línea L1' })).toBeInTheDocument()
        expect(screen.getByRole('article', { name: 'Alta. Manifestación. Línea L2' })).toBeInTheDocument()
        expect(screen.getByRole('article', { name: 'Alta. Manifestación. 2 líneas' })).toBeInTheDocument()
    })

    it('each line leads to its page, from its plate or, with a single one, also from the row of actions', () => {
        render(<><IncidencePanel group={group([line(1)])} selected={false} /><IncidencePanel group={group([line(2), line(3)])} selected={false} /></>)
        const hrefs = screen.getAllByRole('link', { name: /Ver la línea/ }).map(link => link.getAttribute('href'))

        expect(hrefs).toEqual(['101', '101', '102', '103'].map(id => `/?proveedor=seed&mapa=1&linea=${id}`))
    })

    it('the texts for screen readers say which lines and have no double periods', () => {
        render(<><IncidencePanel group={group([line(1, true)])} selected={false} onLocate={vi.fn()} /><IncidencePanel group={group()} selected={false} onLocate={vi.fn()} /></>)

        expect(screen.getByRole('button', { name: 'Ver en el mapa las 2 líneas de Manifestación' })).toBeInTheDocument()
        expect(screen.getAllByRole('link', { name: 'Ver incidencia Manifestación' })).toHaveLength(2)
    })

    it('a single line uses the compact version and several, the long one', () => {
        const { container } = render(<><IncidencePanel group={group([line(1)])} selected={false} /><IncidencePanel group={group()} selected={false} /></>)
        const [single, several] = Array.from(container.querySelectorAll('article'))

        expect(single.className).toMatch(/compact/)
        expect(several.className).not.toMatch(/compact/)
    })
})
