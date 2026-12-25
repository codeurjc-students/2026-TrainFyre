// @vitest-environment jsdom
import { act, cleanup, configure, fireEvent, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useEffect } from 'react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { clearMapCache } from '../../src/api'
import { loadGeometry, loadIncidences, loadMap, loadMapSummaryPage } from '../../src/api/client'
import { Home } from '../../src/pages/Home'
import { render } from './render'

import type { Incidence, LineFeatureCollection, NetworkLine, TransportMap } from '../../src/model'

vi.mock('../../src/api/client', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/client')>(),
    loadGeometry: vi.fn(),
    loadIncidences: vi.fn(),
    loadMap: vi.fn(),
    loadMapSummaryPage: vi.fn(),
}))

// The first test also loads the modules of the map, which takes longer on a busy machine.
configure({ asyncUtilTimeout: 5000 })

const created = vi.hoisted(() => vi.fn())

// MapLibre needs WebGL, which does not exist here: the map is replaced by a double that shows what it receives.
vi.mock('../../src/components/network/NetworkMap', () => ({
    default: function MapDouble(props: { geometry: LineFeatureCollection, selectedIds: readonly number[], neutral: boolean, sharesScroll: boolean, onSelect: (ids: readonly number[]) => void }) {
        useEffect(() => { created() }, [])

        return (
            <div data-testid="map" data-selected={props.selectedIds.join(',')} data-neutral={String(props.neutral)} data-shares-scroll={String(props.sharesScroll)}>
                {props.geometry.features.length} trazados
                {props.geometry.features.map(feature => (
                    <button key={feature.id} type="button" onClick={() => props.onSelect([feature.id])}>elegir la línea {feature.id} en el mapa</button>
                ))}
            </div>
        )
    },
}))

const NOW = new Date('2026-12-01T10:00:00Z')

function line(id: number, shortName: string, hasGeometry?: boolean): NetworkLine {
    return { id, externalId: `10${id}`, shortName, longName: `Línea ${shortName}: Norte - Sur`, type: 'METRO', color: 'ED1C24', textColor: 'FFFFFF', hasGeometry }
}

function network(lines: NetworkLine[]): TransportMap {
    return {
        id: '22222222-2222-4222-8222-222222222201',
        provider: 'seed',
        externalId: '1',
        name: 'Metro',
        timezone: 'Europe/Madrid',
        country: 'ES',
        website: null,
        lastUpdatedAt: '2026-10-02T00:00:00Z',
        bounds: { south: 40, west: -4, north: 41, east: -3 },
        lines,
    }
}

const geometry: LineFeatureCollection = {
    type: 'FeatureCollection',
    features: [1, 2].map(id => ({
        type: 'Feature' as const,
        id,
        properties: { lineId: id, externalId: `10${id}`, shortName: `L${id}`, longName: 'A - B', type: 'METRO' as const, color: 'ED1C24', textColor: 'FFFFFF' },
        geometry: { type: 'MultiLineString' as const, coordinates: [[[-3.7, 40.4], [-3.6, 40.5]]] },
    })),
}

const delay: Incidence = {
    id: '00000000-0000-4000-8000-000000000a01',
    affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['102'] },
    occurrence: { timestamp: '2026-12-01T09:30:00Z', duration: 'PT2H' },
    description: { name: 'Retraso', summary: 'Resumen' },
    classification: { severity: 'MODERATE', cause: 'OTHER' },
}

const scrollIntoView = vi.fn()

function show(map: TransportMap, { wide }: { wide: boolean }) {
    Element.prototype.scrollIntoView = scrollIntoView
    vi.stubGlobal('matchMedia', (query: string) => ({
        matches: wide && query.includes('1200px'),
        addEventListener: vi.fn(),
        removeEventListener: vi.fn(),
    }))
    vi.mocked(loadMapSummaryPage).mockResolvedValue({ content: [map], page: 0, hasNext: false })
    vi.mocked(loadMap).mockResolvedValue(map)
    vi.mocked(loadIncidences).mockResolvedValue([delay])
    vi.mocked(loadGeometry).mockResolvedValue(geometry)

    return render(<Home />)
}

beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(NOW)
    sessionStorage.clear()
})

afterEach(() => {
    cleanup()
    clearMapCache()
    vi.resetAllMocks()
    vi.unstubAllGlobals()
    vi.useRealTimers()
})

describe('home with real paths on a wide screen', () => {
    it('draws the map in the background and marks the screen as floating', async () => {
        const { container } = show(network([line(1, 'L1', true), line(2, 'L2', true)]), { wide: true })

        const stage = await screen.findByRole('region', { name: 'Mapa de la red' })

        expect(await within(stage).findByTestId('map')).toHaveTextContent('2 trazados')
        expect(screen.getByTestId('map')).toHaveAttribute('data-shares-scroll', 'false')
        expect(container.querySelector('[data-stage="map"]')).not.toBeNull()
        expect(loadGeometry).toHaveBeenCalledWith('22222222-2222-4222-8222-222222222201', expect.any(AbortSignal))
    })

    it('"Ver en el mapa" chooses the line and its panel is marked as the current one', async () => {
        show(network([line(1, 'L1', true), line(2, 'L2', true)]), { wide: true })

        const panel = await screen.findByRole('article', { name: 'Moderada. Retraso. Línea L2' })

        await userEvent.setup({ advanceTimers: vi.advanceTimersByTime }).click(within(panel).getByRole('button', { name: /Ver en el mapa/ }))

        expect(panel).toHaveAttribute('aria-current', 'true')
        expect(await screen.findByTestId('map')).toHaveAttribute('data-selected', '2')
        expect(screen.getByRole('article', { name: 'Línea L1' })).not.toHaveAttribute('aria-current')
    })

    it('choosing on the map a line with an incidence marks its panel and brings it into view', async () => {
        show(network([line(1, 'L1', true), line(2, 'L2', true)]), { wide: true })
        const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime })

        await user.click(await screen.findByRole('button', { name: 'elegir la línea 2 en el mapa' }))

        expect(await screen.findByRole('article', { name: 'Moderada. Retraso. Línea L2' })).toHaveAttribute('aria-current', 'true')
        await waitFor(() => expect(scrollIntoView).toHaveBeenCalledWith({ block: 'nearest' }))
    })

    it('choosing on the map a line that runs well opens the group of lines without incidences to show its panel', async () => {
        show(network([line(1, 'L1', true), line(2, 'L2', true)]), { wide: true })
        const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime })
        const group = (await screen.findByText('1 línea sin incidencias')).closest('details')!

        expect(group).not.toHaveAttribute('open')

        await user.click(await screen.findByRole('button', { name: 'elegir la línea 1 en el mapa' }))

        await waitFor(() => expect(group).toHaveAttribute('open'))
        expect(screen.getByRole('article', { name: 'Línea L1' })).toHaveAttribute('aria-current', 'true')
    })

    it('if the geometry fails, says so with a button to retry and leaves the diagram', async () => {
        show(network([line(1, 'L1', true)]), { wide: true })
        vi.mocked(loadGeometry).mockRejectedValue(new Error('caído'))

        expect(await screen.findByRole('button', { name: 'Volver a cargar' })).toBeInTheDocument()
        expect(screen.getByRole('img', { name: /Esquema/ })).toBeInTheDocument()
    })
})

describe('the theme of the map', () => {
    it('is the one of the device: if it changes with the page open, the map is created again and keeps the chosen line', async () => {
        let dark = false
        const listeners = new Set<() => void>()

        show(network([line(1, 'L1', true), line(2, 'L2', true)]), { wide: true })
        vi.stubGlobal('matchMedia', (query: string) => ({
            matches: query.includes('1200px') || (dark && query.includes('dark')),
            addEventListener: (_type: string, listener: () => void) => listeners.add(listener),
            removeEventListener: (_type: string, listener: () => void) => listeners.delete(listener),
        }))
        await userEvent.setup({ advanceTimers: vi.advanceTimersByTime }).click(await screen.findByRole('button', { name: 'elegir la línea 2 en el mapa' }))
        created.mockClear()

        dark = true
        act(() => listeners.forEach(notify => notify()))

        expect(created).toHaveBeenCalledOnce()
        expect(screen.getByTestId('map')).toHaveAttribute('data-selected', '2')
    })
})

describe('home with real paths on phones', () => {
    it('has the map folded and does not download the geometry until it is unfolded', async () => {
        show(network([line(1, 'L1', true), line(2, 'L2', true)]), { wide: false })

        const fold = (await screen.findByText(/^Mapa de la red/)).closest('details')!

        expect(fold).not.toHaveAttribute('open')
        expect(screen.queryByTestId('map')).not.toBeInTheDocument()
        expect(loadGeometry).not.toHaveBeenCalled()

        fold.open = true
        fireEvent(fold, new Event('toggle'))

        expect(await screen.findByTestId('map')).toHaveAttribute('data-shares-scroll', 'true')
        expect(loadGeometry).toHaveBeenCalledOnce()
    })
})

describe('home with a map without paths', () => {
    it.each([true, false])('still shows the usual diagram and does not offer "Ver en el mapa" (width: %s)', async wide => {
        show(network([line(1, 'L1'), line(2, 'L2')]), { wide })

        expect(await screen.findByRole('img', { name: /Esquema/ })).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: /Ver en el mapa/ })).not.toBeInTheDocument()
        expect(screen.queryByTestId('map')).not.toBeInTheDocument()
        expect(loadGeometry).not.toHaveBeenCalled()
    })
})

describe('phones: "Ver en el mapa" unfolds the map', () => {
    it('pressing it in a panel opens the folded map, scrolls to it and downloads the geometry', async () => {
        show(network([line(1, 'L1', true), line(2, 'L2', true)]), { wide: false })
        const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime })
        const panel = await screen.findByRole('article', { name: 'Moderada. Retraso. Línea L2' })

        await user.click(within(panel).getByRole('button', { name: /Ver en el mapa/ }))

        expect(await screen.findByTestId('map')).toHaveAttribute('data-selected', '2')
        expect(document.getElementById('mapa-red')).toHaveAttribute('open')
        await waitFor(() => expect(scrollIntoView).toHaveBeenCalledWith({ block: 'start' }))
    })

    it('the heading of the map says how many lines have incidences', async () => {
        show(network([line(1, 'L1', true), line(2, 'L2', true)]), { wide: false })

        expect(await screen.findByText('Mapa de la red · 1 línea con incidencia')).toBeInTheDocument()
    })

    it('the heading of the map is a single element: the summary is flex and splitting the text lost the space after the period', async () => {
        show(network([line(1, 'L1', true), line(2, 'L2', true)]), { wide: false })

        const heading = await screen.findByText('Mapa de la red · 1 línea con incidencia')

        expect(heading.tagName).toBe('SPAN')
        expect(heading.parentElement?.tagName).toBe('SUMMARY')
    })
})

describe('wide home: keyboard and severity blocks', () => {
    it('offers to skip to the map and focuses the canvas', async () => {
        show(network([line(1, 'L1', true), line(2, 'L2', true)]), { wide: true })
        const canvas = document.createElement('canvas')

        canvas.setAttribute('aria-label', 'Mapa interactivo. Flechas.')
        canvas.tabIndex = 0
        document.body.append(canvas)
        const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime })

        await user.click(await screen.findByRole('link', { name: 'Saltar al mapa' }))

        expect(canvas).toHaveFocus()
        canvas.remove()
    })

    it('the incidences go in blocks by severity with their number, the most serious one open', async () => {
        show(network([line(1, 'L1', true), line(2, 'L2', true)]), { wide: true })

        expect(await screen.findByRole('heading', { name: 'Incidencias vigentes (1)' })).toBeInTheDocument()
        expect(screen.getByText('Moderada (1)').closest('details')).toHaveAttribute('open')
    })
})
