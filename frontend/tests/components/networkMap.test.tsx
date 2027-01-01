// @vitest-environment jsdom
import * as maplibre from 'maplibre-gl'
import { act, cleanup, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import NetworkMap from '../../src/components/network/NetworkMap'
import { MapPlate } from '../../src/components/network/MapPlate'
import { useMediaQuery } from '../../src/hooks/useMediaQuery'

import { SPAIN_COVERAGE } from '../../src/model'
import type { LineView } from '../../src/hooks/useLineView'
import type { LineFeatureCollection, LineStatus, LineStop, NetworkLine, Train, TransportMap } from '../../src/model'

// A fake map library that remembers what is asked of it: there is no WebGL here.
const lib = vi.hoisted(() => {
    const handlers = new Map<string, (event?: unknown) => void>()
    const source = { setData: vi.fn() }
    const stops = { setData: vi.fn() }
    const container = document.createElement('div')

    Object.defineProperties(container, { clientWidth: { value: 1000 }, clientHeight: { value: 800 } })
    container.getBoundingClientRect = () => ({ left: 0, top: 0 }) as DOMRect

    const map = {
        on: vi.fn((type: string, ...rest: unknown[]) => { handlers.set(`${type}:${typeof rest[0] === 'string' ? rest[0] : ''}`, rest.at(-1) as () => void) }),
        once: vi.fn((type: string, handler: () => void) => { handlers.set(`once:${type}`, handler) }),
        addControl: vi.fn(),
        getSource: vi.fn((id: string) => (id === 'stops' ? stops : source)),
        setFilter: vi.fn(),
        fitBounds: vi.fn(),
        setMaxBounds: vi.fn(),
        getCanvas: vi.fn(() => ({ style: { cursor: '' }, setAttribute: vi.fn() })),
        getContainer: vi.fn(() => container),
        getZoom: vi.fn(() => 10),
        project: vi.fn(([lng, lat]: [number, number]) => ({ x: (lng + 10) * 100, y: (lat - 40) * 1000 })),
        remove: vi.fn(),
        touchZoomRotate: { disableRotation: vi.fn() },
        cooperativeGestures: { enable: vi.fn(), disable: vi.fn() },
    }
    const marker = { element: undefined as HTMLElement | undefined, setLngLat: vi.fn(), addTo: vi.fn(), remove: vi.fn() }

    marker.setLngLat.mockReturnValue(marker)
    marker.addTo.mockImplementation(() => { document.body.append(marker.element!); return marker })

    return { handlers, source, stops, container, map, marker, Map: vi.fn(function Map() { return map }), setWorkerUrl: vi.fn(), Marker: vi.fn(function Marker(options: { element: HTMLElement, rotation?: number }) { marker.element = options.element; return marker }), addProtocol: vi.fn() }
})

vi.mock('maplibre-gl', () => ({
    Map: lib.Map,
    Marker: lib.Marker,
    NavigationControl: vi.fn(),
    AttributionControl: vi.fn(),
    addProtocol: lib.addProtocol,
    setWorkerUrl: lib.setWorkerUrl,
}))
vi.mock('maplibre-gl/dist/maplibre-gl.css', () => ({}))
vi.mock('maplibre-gl/dist/maplibre-gl-worker.mjs?worker&url', () => ({ default: '/assets/worker.js' }))
vi.mock('pmtiles', () => ({ Protocol: class { tile = vi.fn() } }))

function networkLine(id: number): NetworkLine {
    return { id, externalId: `L${id}`, shortName: `L${id}`, longName: 'A - B', type: 'METRO', color: '2DBEF0', textColor: 'FFFFFF' }
}

const geometry: LineFeatureCollection = {
    type: 'FeatureCollection',
    features: [1, 2].map(id => ({
        type: 'Feature' as const,
        id,
        properties: { lineId: id, externalId: `L${id}`, shortName: `L${id}`, longName: 'A - B', type: 'METRO' as const, color: '2DBEF0', textColor: 'FFFFFF' },
        geometry: { type: 'MultiLineString' as const, coordinates: [[[-4 + id, 40.4], [-3.5 + id, 40.45], [-3 + id, 40.5]]] },
    })),
}
const map = { id: 'm' } as TransportMap
const statuses: LineStatus[] = [{ line: networkLine(1), map }, { line: networkLine(2), map, severity: 'HIGH' }]

function renderMap(props: Partial<React.ComponentProps<typeof NetworkMap>> = {}) {
    const onOpen = vi.fn()
    const view = render(
        <NetworkMap name="Metro" geometry={geometry} statuses={statuses} mine={new Set([1])} neutral={false} selectedIds={[]} onOpen={onOpen} sharesScroll={false} {...props} />,
    )

    return { ...view, onOpen }
}

/** The map says that it has loaded its style. */
async function load() {
    await act(async () => lib.handlers.get('once:load')?.())
}

beforeEach(() => {
    vi.stubGlobal('matchMedia', (query: string) => ({ matches: query.includes('reduce'), addEventListener: vi.fn(), removeEventListener: vi.fn() }))
})

afterEach(() => {
    cleanup()
    lib.handlers.clear()
    vi.clearAllMocks()
    lib.marker.setLngLat.mockReturnValue(lib.marker)
    lib.marker.addTo.mockImplementation(() => { document.body.append(lib.marker.element!); return lib.marker })
    vi.unstubAllGlobals()
})

describe('NetworkMap', () => {
    it('creates the map with the style of the server itself, without rotation and with the controls in Spanish', () => {
        renderMap()

        const options = lib.Map.mock.calls[0][0]

        expect(options.style.sources.spain.url).toBe(`pmtiles://${globalThis.location.origin}/basemap/spain.pmtiles`)
        expect(options).toMatchObject({ attributionControl: false, dragRotate: false, touchPitch: false })
        expect(options.locale['NavigationControl.ZoomIn']).toBe('Acercar')
        expect(lib.addProtocol).toHaveBeenCalledWith('pmtiles', expect.any(Function))
        expect(lib.setWorkerUrl).toHaveBeenCalledWith('/assets/worker.js')
        expect(lib.map.addControl).toHaveBeenCalledTimes(2)
        // The attribution goes in the control, not in the sources: with the city zoom the TileJSON of the PMTiles left
        // it empty.
        expect(vi.mocked(maplibre.AttributionControl)).toHaveBeenCalledWith({ compact: true, customAttribution: expect.stringContaining('OpenStreetMap') })
        expect(screen.getByRole('region', { name: /Mapa de Metro/ })).toBeInTheDocument()
    })

    it('creates the map with the dark palette when the device prefers the dark theme', () => {
        vi.stubGlobal('matchMedia', (query: string) => ({ matches: query === '(prefers-color-scheme: dark)', media: query, addEventListener: vi.fn(), removeEventListener: vi.fn() }))

        renderMap()

        expect(lib.Map.mock.calls[0][0].style.layers[0].paint['background-color']).toBe('#0f1c27')
    })

    it('leaves one finger to the page where the map is part of it, and says in Spanish how to move the map', () => {
        renderMap({ sharesScroll: true })

        expect(lib.map.cooperativeGestures.enable).toHaveBeenCalled()
        expect(lib.map.cooperativeGestures.disable).not.toHaveBeenCalled()
        expect(lib.Map.mock.calls[0][0].locale).toMatchObject({
            'CooperativeGesturesHandler.MobileHelpText': 'Usa dos dedos para mover el mapa',
            'CooperativeGesturesHandler.WindowsHelpText': 'Usa Ctrl y la rueda para acercar el mapa',
            'CooperativeGesturesHandler.MacHelpText': 'Usa ⌘ y la rueda para acercar el mapa',
        })
    })

    it('takes every gesture where the map is the background of the screen', () => {
        renderMap({ sharesScroll: false })

        expect(lib.map.cooperativeGestures.disable).toHaveBeenCalled()
        expect(lib.map.cooperativeGestures.enable).not.toHaveBeenCalled()
    })

    it('pressing a plate chooses its line, and the map does not hear it to choose the one that passes under it', async () => {
        const { onOpen } = renderMap()
        const heardByTheMap = vi.fn()

        await load()
        document.body.addEventListener('click', heardByTheMap)
        await userEvent.click(screen.getAllByRole('button', { name: /Ver su panel/ })[0])
        document.body.removeEventListener('click', heardByTheMap)

        expect(onOpen).toHaveBeenCalledOnce()
        expect(heardByTheMap).not.toHaveBeenCalled()
    })

    it('registers the PMTiles protocol only once even if the map is created several times', () => {
        renderMap()
        cleanup()
        renderMap()

        expect(lib.addProtocol.mock.calls.length).toBeLessThanOrEqual(1)
    })

    it('on load, paints the decorated paths and frames the map without animation if reduced motion was requested', async () => {
        renderMap({ bounds: { south: 40, west: -4, north: 41, east: -3 } })
        await load()

        const data = lib.source.setData.mock.calls.at(-1)?.[0]

        expect(data.features.map((feature: { properties: { emphasis: string } }) => feature.properties.emphasis)).toEqual(['mine', 'affected'])
        expect(lib.map.fitBounds).toHaveBeenCalledWith([[-4, 40], [-3, 41]], expect.objectContaining({ duration: 0, maxZoom: 15 }))
    })

    it('frames with animation and leaves free the space covered by the panels', async () => {
        vi.stubGlobal('matchMedia', () => ({ matches: false, addEventListener: vi.fn(), removeEventListener: vi.fn() }))
        renderMap({ inset: { top: 0, right: 448, bottom: 0, left: 0 } })
        await load()

        expect(lib.map.fitBounds).toHaveBeenCalledWith(expect.anything(), expect.objectContaining({
            duration: 600,
            padding: { top: 32, right: 480, bottom: 32, left: 32 },
        }))
    })

    it('without matchMedia it animates the framing and without paths it frames nothing', async () => {
        vi.stubGlobal('matchMedia', undefined)
        renderMap({ geometry: { type: 'FeatureCollection', features: [] } })
        await load()

        expect(lib.map.fitBounds).not.toHaveBeenCalled()
    })

    it('does not touch the map until it loads', () => {
        renderMap()

        expect(lib.source.setData).not.toHaveBeenCalled()
        expect(lib.Marker).not.toHaveBeenCalled()
    })

    it('puts a plate on each line that stands out, with its severity, and none on the rest', async () => {
        renderMap()
        await load()

        expect(lib.Marker).toHaveBeenCalledTimes(2)
        expect(lib.marker.setLngLat).toHaveBeenCalledWith([-2.5, 40.45])
        expect(await screen.findByRole('button', { name: 'Línea L2, alta. Ver su panel' })).toBeInTheDocument()
    })

    it('choosing a line highlights it and frames the map on it', async () => {
        const { rerender, onOpen } = renderMap()
        await load()
        lib.map.fitBounds.mockClear()

        rerender(<NetworkMap name="Metro" geometry={geometry} statuses={statuses} mine={new Set([1])} neutral={false} selectedIds={[2]} onOpen={onOpen} />)

        expect(lib.map.setFilter).toHaveBeenCalledWith('lines-selected', ['in', ['get', 'lineId'], ['literal', [2]]])
        expect(lib.map.fitBounds).toHaveBeenCalledWith([[-2, 40.4], [-1, 40.5]], expect.anything())
    })

    it('choosing a line that is not in the geometry frames the whole network', async () => {
        const { rerender, onOpen } = renderMap()
        await load()
        lib.map.fitBounds.mockClear()

        rerender(<NetworkMap name="Metro" geometry={geometry} statuses={statuses} mine={new Set([1])} neutral={false} selectedIds={[99]} onOpen={onOpen} />)

        expect(lib.map.setFilter).toHaveBeenCalledWith('lines-selected', ['in', ['get', 'lineId'], ['literal', [99]]])
        expect(lib.map.fitBounds).toHaveBeenCalledWith([[-3, 40.4], [-1, 40.5]], expect.anything())
    })

    it('pressing a line on the map chooses it; a press without a line is ignored', () => {
        const { onOpen } = renderMap()
        const click = lib.handlers.get('click:lines-hit')!

        click({ features: [{ properties: { lineId: 2 } }] })
        click({ features: [] })

        expect(onOpen).toHaveBeenCalledOnce()
        expect(onOpen).toHaveBeenCalledWith(2)
    })

    it('pressing the plate of a line chooses it', async () => {
        const { onOpen } = renderMap()
        await load()

        await userEvent.click(await screen.findByRole('button', { name: /Línea L2/ }))

        expect(onOpen).toHaveBeenCalledWith(2)
    })

    it('the pointer changes over the lines, highlights the one below and the failures of missing tiles are ignored', () => {
        renderMap()
        const canvas = { style: { cursor: '' }, setAttribute: vi.fn() }

        lib.map.getCanvas.mockReturnValue(canvas)
        lib.handlers.get('mousemove:lines-hit')!({ features: [{ properties: { lineId: 2 } }] })
        expect(canvas.style.cursor).toBe('pointer')
        expect(lib.map.setFilter).toHaveBeenCalledWith('lines-hover', ['==', ['get', 'lineId'], 2])
        expect(lib.map.setFilter).toHaveBeenCalledWith('lines-hover-casing', ['==', ['get', 'lineId'], 2])

        lib.map.setFilter.mockClear()
        lib.handlers.get('mousemove:lines-hit')!({ features: [{ properties: { lineId: 2 } }] })
        expect(lib.map.setFilter).not.toHaveBeenCalled()

        lib.handlers.get('mouseleave:lines-hit')!()
        expect(canvas.style.cursor).toBe('')
        expect(lib.map.setFilter).toHaveBeenCalledWith('lines-hover', ['==', ['get', 'lineId'], -1])
        expect(() => lib.handlers.get('error:')!()).not.toThrow()
    })

    it('a movement without a line removes the highlight', () => {
        renderMap()
        lib.handlers.get('mousemove:lines-hit')!({ features: [{ properties: { lineId: 2 } }] })
        lib.map.setFilter.mockClear()

        lib.handlers.get('mousemove:lines-hit')!({ features: [] })

        expect(lib.map.setFilter).toHaveBeenCalledWith('lines-hover', ['==', ['get', 'lineId'], -1])
    })

    it('on unmount it removes the map and the plates', async () => {
        const { unmount } = renderMap()
        await load()

        unmount()

        expect(lib.map.remove).toHaveBeenCalledOnce()
        expect(lib.marker.remove).toHaveBeenCalled()
    })
})

describe('MapPlate', () => {
    const plate = { lineId: 7, shortName: 'L7', anchor: [0, 0] as const, colors: { background: '#fff', color: '#000' }, severity: '' as const, mine: false }

    it('is a button with the code of the line that chooses it when pressed', async () => {
        const onSelect = vi.fn()

        render(<MapPlate plate={plate} selected={false} onSelect={onSelect} />)
        await userEvent.click(screen.getByRole('button', { name: 'Línea L7. Ver su panel' }))

        expect(onSelect).toHaveBeenCalledWith(7)
        expect(screen.getByRole('button')).toHaveAttribute('aria-pressed', 'false')
    })

    it('with an incidence it has the mark and the word of its severity, and is marked if it is the chosen one', () => {
        const { container } = render(<MapPlate plate={{ ...plate, severity: 'CRITICAL' }} selected onSelect={vi.fn()} />)

        expect(screen.getByRole('button', { name: 'Línea L7, crítica. Ver su panel' })).toHaveAttribute('aria-pressed', 'true')
        expect(container.querySelector('svg')).not.toBeNull()
    })
})

describe('useMediaQuery', () => {
    function Probe() {
        return <p>{useMediaQuery('(min-width: 1000px)') ? 'ancho' : 'estrecho'}</p>
    }

    it('says whether it matches and hears of the changes', () => {
        let listener: () => void = () => undefined
        let matches = false

        vi.stubGlobal('matchMedia', () => ({
            get matches() { return matches },
            addEventListener: (_type: string, handler: () => void) => { listener = handler },
            removeEventListener: vi.fn(),
        }))

        render(<Probe />)
        expect(screen.getByText('estrecho')).toBeInTheDocument()

        matches = true
        act(() => listener())

        expect(screen.getByText('ancho')).toBeInTheDocument()
    })

    it('without matchMedia it never matches', () => {
        vi.stubGlobal('matchMedia', undefined)

        render(<Probe />)

        expect(screen.getByText('estrecho')).toBeInTheDocument()
    })
})

describe('plates that cover each other', () => {
    it('only the one of the most important line is placed when two fall in the same spot, recalculated when the map moves', async () => {
        renderMap()
        lib.map.project.mockReturnValue({ x: 500, y: 400 })
        await load()

        expect(lib.Marker).toHaveBeenCalledTimes(1)
        expect(await screen.findByRole('button', { name: /Línea L1/ })).toBeInTheDocument()

        lib.map.project.mockImplementation(([lng, lat]: [number, number]) => ({ x: (lng + 10) * 100, y: (lat - 40) * 1000 }))
        await act(async () => lib.handlers.get('moveend:')?.())

        expect(await screen.findByRole('button', { name: /Línea L2/ })).toBeInTheDocument()
    })
})

describe('bounds of the map', () => {
    it('does not allow leaving what the base map covers when the network fits inside', async () => {
        renderMap({ bounds: { south: 40.6, west: 0.45, north: 42.46, east: 3.16 } })
        await load()

        expect(lib.map.setMaxBounds).toHaveBeenCalledWith(SPAIN_COVERAGE)
    })

    it('sets no bounds if the network goes beyond what the base map covers', async () => {
        renderMap({ bounds: { south: 36, west: -10, north: 43, east: -6 } })
        await load()

        expect(lib.map.setMaxBounds).toHaveBeenCalledWith(null)
    })
})

describe('plates out of view and hint', () => {
    it('puts no plates under the panel that floats on the right and says that more are seen on zooming in', async () => {
        // The panel covers the last 200 px of a map of 1000: line 1 falls at x = 750 (fits) and line 2 at x = 850 (does
        // not).
        renderMap({ inset: { top: 0, right: 200, bottom: 0, left: 0 } })
        await load()

        expect(await screen.findByRole('button', { name: /Línea L1/ })).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: /Línea L2/ })).not.toBeInTheDocument()
        expect(screen.getByText('Acerca el mapa para ver más placas de línea.')).toBeInTheDocument()
    })

    it('the hint goes away when the rider zooms in, not when the program frames the map', async () => {
        renderMap({ inset: { top: 0, right: 200, bottom: 0, left: 0 } })
        await load()

        await act(async () => lib.handlers.get('zoomstart:')?.({}))
        expect(screen.getByText(/Acerca el mapa/)).toBeInTheDocument()

        await act(async () => lib.handlers.get('zoomstart:')?.({ originalEvent: {} }))
        expect(screen.queryByText(/Acerca el mapa/)).not.toBeInTheDocument()
    })

    it('if all of them fit there is no hint', async () => {
        renderMap()
        await load()

        expect(await screen.findByRole('button', { name: /Línea L2/ })).toBeInTheDocument()
        expect(screen.queryByText(/Acerca el mapa/)).not.toBeInTheDocument()
    })

    it('frames every line of an incidence at once and highlights them', async () => {
        const { rerender, onOpen } = renderMap()
        await load()
        lib.map.fitBounds.mockClear()

        rerender(<NetworkMap name="Metro" geometry={geometry} statuses={statuses} mine={new Set([1])} neutral={false} selectedIds={[1, 2]} onOpen={onOpen} />)

        expect(lib.map.setFilter).toHaveBeenCalledWith('lines-selected', ['in', ['get', 'lineId'], ['literal', [1, 2]]])
        expect(lib.map.fitBounds).toHaveBeenCalledWith([[-3, 40.4], [-1, 40.5]], expect.anything())
    })

    it('the canvas has a label in Spanish that says how to move it', () => {
        const canvas = { style: { cursor: '' }, setAttribute: vi.fn() }

        lib.map.getCanvas.mockReturnValue(canvas)
        renderMap()

        expect(canvas.setAttribute).toHaveBeenCalledWith('aria-label', expect.stringContaining('Flechas'))
    })
})

describe('zoom hint and covered areas', () => {
    it('the hint is announced as a status and disappears on zooming in', async () => {
        renderMap({ inset: { top: 0, right: 200, bottom: 0, left: 0 } })
        await load()

        expect(await screen.findByRole('status')).toHaveTextContent('Acerca el mapa')

        lib.map.getZoom.mockReturnValue(15)
        await act(async () => lib.handlers.get('moveend:')?.())

        expect(screen.queryByRole('status')).not.toBeInTheDocument()
    })

    it('frames the network to the right of the card that floats on the left, so that it covers no line', async () => {
        const card = document.createElement('div')

        card.id = 'tarjeta'
        card.getBoundingClientRect = () => ({ left: 16, top: 16, right: 400, bottom: 360 } as DOMRect)
        document.body.append(card)
        renderMap({ coveredBy: ['tarjeta', 'no-existe'], inset: { top: 0, right: 448, bottom: 0, left: 0 } })
        await load()

        expect(lib.map.fitBounds).toHaveBeenCalledWith(expect.anything(), expect.objectContaining({
            padding: { top: 32, right: 480, bottom: 32, left: 432 },
        }))
        card.remove()
    })

    it('hears each zoom once', () => {
        renderMap()

        expect(lib.map.on.mock.calls.filter(([type]) => type === 'zoomstart')).toHaveLength(1)
    })

    it('puts no plates under a card that floats on top, measured on screen', async () => {
        const card = document.createElement('div')

        card.id = 'tarjeta'
        card.getBoundingClientRect = () => ({ left: 700, top: 0, right: 800, bottom: 800 } as DOMRect)
        document.body.append(card)
        renderMap({ coveredBy: ['tarjeta', 'no-existe'] })
        await load()

        // Line 1 falls at x = 750, under the card; line 2, at x = 850, is free.
        expect(screen.queryByRole('button', { name: /Línea L1/ })).not.toBeInTheDocument()
        expect(await screen.findByRole('button', { name: /Línea L2/ })).toBeInTheDocument()
        card.remove()
    })

    it('highlights the chosen line with its outline and its color', async () => {
        const { rerender, onOpen } = renderMap()
        await load()

        rerender(<NetworkMap name="Metro" geometry={geometry} statuses={statuses} mine={new Set([1])} neutral={false} selectedIds={[2]} onOpen={onOpen} />)

        expect(lib.map.setFilter).toHaveBeenCalledWith('lines-selected-line', ['in', ['get', 'lineId'], ['literal', [2]]])
    })
})

describe('the stops of the line that is open', () => {
    const stop = (id: string, longitude: number, latitude = 40.4): LineStop => ({ position: 0, id, name: `Parada ${id}`, place: [longitude, latitude], transfers: [] })
    const route = { title: 'Hacia Parada c', stops: [stop('a', -7), stop('b', -5), stop('c', -4)] }
    const onStop = vi.fn()

    function openLine(changes: Partial<LineView> = {}): LineView {
        return { line: { ...networkLine(2), hasGeometry: true }, itinerary: { routes: [route], apart: [] }, route, routeIndex: 0, onRoute: vi.fn(), onStop, trains: [], error: '', reload: vi.fn(), ...changes }
    }

    const names = () => lib.Marker.mock.calls.map(([{ element }]) => element.textContent)
    const points = () => lib.stops.setData.mock.calls.at(-1)?.[0].features.map(({ properties }: { properties: object }) => properties)

    it('are drawn with the chosen one marked; only that line stands out, without plates', async () => {
        renderMap({ openLine: openLine({ stopId: 'b' }), selectedIds: [2] })
        await load()

        expect(points()).toEqual([{ stopId: 'a', chosen: false }, { stopId: 'b', chosen: true }, { stopId: 'c', chosen: false }])
        expect(lib.source.setData.mock.calls.at(-1)?.[0].features.map((feature: { properties: { emphasis: string } }) => feature.properties.emphasis)).toEqual(['quiet', 'mine'])
        expect(screen.queryByRole('button', { name: /Ver su panel/ })).not.toBeInTheDocument()
        expect(names()).toEqual(['Parada b', 'Parada a', 'Parada c'])
    })

    it('have their name hidden from screen readers, because the list has all of them, and it goes away with the line', async () => {
        const { rerender, onOpen } = renderMap({ openLine: openLine() })
        await load()

        expect(lib.marker.element).toHaveAttribute('aria-hidden', 'true')

        lib.marker.remove.mockClear()
        rerender(<NetworkMap name="Metro" geometry={geometry} statuses={statuses} mine={new Set([1])} neutral={false} selectedIds={[]} onOpen={onOpen} sharesScroll={false} />)

        expect(lib.marker.remove).toHaveBeenCalledTimes(2)
        expect(points()).toEqual([])
    })

    it('draw the line without its stops until they arrive', async () => {
        renderMap({ openLine: openLine({ itinerary: undefined, route: undefined }) })
        await load()

        expect(points()).toEqual([])
        expect(names()).toEqual([])
    })

    it('leave the network as always if the line has no path', async () => {
        renderMap({ openLine: openLine({ line: networkLine(3), itinerary: { routes: [], apart: [] }, route: undefined }), selectedIds: [3] })
        await load()

        expect(await screen.findByRole('button', { name: /Línea L2/ })).toBeInTheDocument()
    })

    it('are chosen by pressing them, the closest one to the finger, and the line under them does not hear it', () => {
        const { onOpen } = renderMap({ openLine: openLine() })
        const event = {
            features: [stop('a', -7), stop('b', -5)].map(({ id, place }) => ({ geometry: { coordinates: place }, properties: { stopId: id, lineId: 1 } })),
            point: { x: 490, y: 400 },
            defaultPrevented: false,
            preventDefault() { this.defaultPrevented = true },
        }

        lib.handlers.get('click:stops-hit')!(event)
        lib.handlers.get('click:lines-hit')!(event)

        expect(onStop).toHaveBeenCalledExactlyOnceWith('b')
        expect(onOpen).not.toHaveBeenCalled()
    })

    it('ignore a press without a stop', () => {
        renderMap({ openLine: openLine() })
        const preventDefault = vi.fn()

        lib.handlers.get('click:stops-hit')!({ preventDefault, point: { x: 0, y: 0 } })

        expect(onStop).not.toHaveBeenCalled()
        expect(preventDefault).not.toHaveBeenCalled()
    })

    it('show the hand under the pointer and do not highlight the line that passes under them', () => {
        const canvas = { style: { cursor: '' }, setAttribute: vi.fn() }

        lib.map.getCanvas.mockReturnValue(canvas)
        renderMap({ openLine: openLine() })
        const event = { features: [{ properties: { lineId: 1 } }], defaultPrevented: false, preventDefault() { this.defaultPrevented = true } }

        lib.handlers.get('mousemove:stops-hit')!(event)
        lib.handlers.get('mousemove:lines-hit')!(event)

        expect(canvas.style.cursor).toBe('pointer')
        expect(lib.map.setFilter).not.toHaveBeenCalledWith('lines-hover', expect.anything())

        lib.handlers.get('mouseleave:stops-hit')!()

        expect(canvas.style.cursor).toBe('')
    })

    describe('and its vehicles', () => {
        const train = (changes: Partial<Train> = {}): Train => ({ id: 't', status: 'IN_TRANSIT', stop: route.stops[1], place: [-2.5, 40.45], towards: [-3, 40.4], seenAt: '2026-12-31T10:00:00Z', ...changes })
        const vehicles = () => lib.Marker.mock.calls.map(([options]) => options).filter(({ element }) => element.querySelector('svg') && !element.querySelector('button'))
        const drawings = () => vehicles().map(({ element }) => element.querySelectorAll('svg').length - 1)
        const zoomTo = (zoom: number) => act(async () => {
            lib.map.getZoom.mockReturnValue(zoom)
            lib.handlers.get('zoom:')?.()
        })

        afterEach(() => { lib.map.getZoom.mockReturnValue(10) })

        it('are over their line, hidden from screen readers because their stop says them; the ones without a place are not drawn', async () => {
            renderMap({ openLine: openLine({ trains: [train(), train({ id: 'u', place: undefined })] }), selectedIds: [2] })
            await load()

            expect(vehicles()).toHaveLength(1)
            expect(vehicles()[0].element).toHaveAttribute('aria-hidden', 'true')
            expect(lib.marker.setLngLat).toHaveBeenCalledWith([-2.5, 40.45])
        })

        it.each(['RAIL', 'METRO', 'TRAM', 'BUS', 'FERRY', 'OTHER'] as const)('have a sign and a drawing that looks where it goes along the path: %s', async type => {
            renderMap({ openLine: openLine({ line: { ...networkLine(2), hasGeometry: true, type }, trains: [train()] }), selectedIds: [2] })
            await load()

            const [sign, drawing] = vehicles()[0].element.querySelectorAll('svg')
            const bearing = Number.parseFloat(drawing.parentElement!.style.getPropertyValue('--bearing'))

            // The path goes to the north east, and the vehicle comes back.
            expect(bearing).toBeGreaterThan(180)
            expect(bearing).toBeLessThan(270)
            expect(sign).toHaveAttribute('width', '18')
            expect(Number(drawing.getAttribute('height'))).toBeGreaterThan(40)
        })

        it('change with the zoom while it moves, without being created again', async () => {
            renderMap({ openLine: openLine({ trains: [train()] }), selectedIds: [2] })
            await load()

            const created = lib.Marker.mock.calls.length
            const seen: [boolean, number][] = []

            for (const zoom of [12.9, 13, 15, 12]) {
                await zoomTo(zoom)
                seen.push([lib.container.hasAttribute('data-near'), Number(lib.container.style.getPropertyValue('--vehicle-scale'))])
            }

            expect(seen).toEqual([[false, 0.8], [true, 0.8], [true, 1.3], [false, 0.8]])
            expect(lib.Marker).toHaveBeenCalledTimes(created)
        })

        describe('when new ones arrive', () => {
            const animate = vi.fn()
            const glides = (still: boolean) => vi.stubGlobal('matchMedia', () => ({ matches: still, addEventListener: vi.fn(), removeEventListener: vi.fn() }))

            beforeEach(() => { Element.prototype.animate = animate })
            afterEach(() => { Reflect.deleteProperty(Element.prototype, 'animate') })

            async function renew(before: Train[], after: Train[]) {
                const { rerender, onOpen } = renderMap({ openLine: openLine({ trains: before }), selectedIds: [2] })

                await load()
                const created = vehicles()

                lib.marker.setLngLat.mockClear()
                lib.marker.remove.mockClear()
                await act(async () => rerender(<NetworkMap name="Metro" geometry={geometry} statuses={statuses} mine={new Set([1])} neutral={false} selectedIds={[2]} onOpen={onOpen} sharesScroll={false} openLine={openLine({ trains: after })} />))

                return created
            }

            it('the one that moves glides to its new place, without being created again', async () => {
                glides(false)
                const created = await renew([train({ place: [-2.5, 40.5] })], [train({ place: [-2, 40.25] })])

                expect(vehicles()).toEqual(created)
                expect(lib.marker.setLngLat).toHaveBeenCalledWith([-2, 40.25])
                expect(animate).toHaveBeenCalledExactlyOnceWith([{ translate: '-50px 250px' }, { translate: '0px 0px' }], expect.objectContaining({ duration: 600 }))
                expect(animate.mock.contexts[0]).toBe(created[0].element)
            })

            it('the one that moves is there at once under reduced motion', async () => {
                glides(true)
                await renew([train({ place: [-2.5, 40.5] })], [train({ place: [-2, 40.25] })])

                expect(lib.marker.setLngLat).toHaveBeenCalledWith([-2, 40.25])
                expect(animate).not.toHaveBeenCalled()
            })

            it('the one that is still is not touched', async () => {
                glides(false)
                await renew([train()], [train({ seenAt: '2026-12-31T10:00:20Z' })])

                expect(lib.marker.setLngLat).not.toHaveBeenCalledWith([-2.5, 40.45])
                expect(animate).not.toHaveBeenCalled()
            })

            it('the one that is new appears in its place, and the one that is gone leaves', async () => {
                glides(false)
                const created = await renew([train()], [train({ id: 'u', place: [-2, 40.25] })])

                expect(vehicles()).toHaveLength(1)
                expect(vehicles()[0].element).not.toBe(created[0].element)
                expect(lib.marker.setLngLat).toHaveBeenCalledWith([-2, 40.25])
                expect(animate).not.toHaveBeenCalled()
            })

            it('the one that goes to another stop leads to that one', async () => {
                glides(false)
                const [{ element }] = await renew([train()], [train({ stop: route.stops[2] })])

                element.click()

                expect(onStop).toHaveBeenCalledExactlyOnceWith('c')
            })
        })

        it('are only a sign if nobody knows where they look', async () => {
            renderMap({ openLine: openLine({ line: networkLine(3), trains: [train({ towards: undefined })] }), selectedIds: [3] })
            await load()

            expect(drawings()).toEqual([0])
        })

        it.each([
            ['choose their stop', train(), undefined, 1],
            ['do not leave it if it is already chosen', train(), 'b', 0],
            ['do nothing if it is not known', train({ stop: undefined }), undefined, 0],
        ])('pressed %s', async (_name, pressed, stopId, times) => {
            renderMap({ openLine: openLine({ trains: [pressed], stopId }), selectedIds: [2] })
            await load()
            const heard = vi.fn()

            document.body.addEventListener('click', heard, { once: true })
            vehicles()[0].element.click()
            document.body.removeEventListener('click', heard)

            expect(onStop).toHaveBeenCalledTimes(times)
            if (times) expect(onStop).toHaveBeenCalledWith('b')
            // Neither the stop nor the line under it hears it.
            expect(heard).not.toHaveBeenCalled()
        })
    })

    it.each([
        ['moves without changing its scale if the chosen one is out of view', 'far', 1],
        ['stays if it is already seen', 'b', 0],
        ['stays if it is of another line', 'other', 0],
    ])('the map %s', async (_name, stopId, moves) => {
        const itinerary = { routes: [route], apart: [stop('far', 5)] }
        const { rerender, onOpen } = renderMap({ openLine: openLine({ itinerary }) })
        await load()
        lib.map.fitBounds.mockClear()
        lib.map.getZoom.mockReturnValue(12)

        rerender(<NetworkMap name="Metro" geometry={geometry} statuses={statuses} mine={new Set([1])} neutral={false} selectedIds={[]} onOpen={onOpen} openLine={openLine({ itinerary, stopId })} sharesScroll={false} />)

        expect(lib.map.fitBounds.mock.calls.filter(([extent]) => extent[0][0] === 5 && extent[1][0] === 5)).toHaveLength(moves)
        if (moves) expect(lib.map.fitBounds).toHaveBeenCalledWith([[5, 40.4], [5, 40.4]], expect.objectContaining({ maxZoom: 12 }))
    })
})
