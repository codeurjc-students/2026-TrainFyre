// @vitest-environment jsdom
import * as maplibre from 'maplibre-gl'
import { act, cleanup, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import NetworkMap from '../../src/components/network/NetworkMap'
import { MapPlate } from '../../src/components/network/MapPlate'
import { useMediaQuery } from '../../src/hooks/useMediaQuery'

import type { LineFeatureCollection, LineStatus, NetworkLine, TransportMap } from '../../src/model'

// A fake map library that remembers what is asked of it: there is no WebGL here.
const lib = vi.hoisted(() => {
    const handlers = new Map<string, (event?: unknown) => void>()
    const source = { setData: vi.fn() }
    const map = {
        on: vi.fn((type: string, ...rest: unknown[]) => { handlers.set(`${type}:${typeof rest[0] === 'string' ? rest[0] : ''}`, rest.at(-1) as () => void) }),
        once: vi.fn((type: string, handler: () => void) => { handlers.set(`once:${type}`, handler) }),
        addControl: vi.fn(),
        getSource: vi.fn(() => source),
        setFilter: vi.fn(),
        fitBounds: vi.fn(),
        setMaxBounds: vi.fn(),
        getCanvas: vi.fn(() => ({ style: { cursor: '' }, setAttribute: vi.fn() })),
        getContainer: vi.fn(() => ({ clientWidth: 1000, clientHeight: 800, getBoundingClientRect: () => ({ left: 0, top: 0 }) })),
        getZoom: vi.fn(() => 10),
        project: vi.fn(([lng, lat]: [number, number]) => ({ x: (lng + 10) * 100, y: (lat - 40) * 1000 })),
        remove: vi.fn(),
        touchZoomRotate: { disableRotation: vi.fn() },
    }
    const marker = { element: undefined as HTMLElement | undefined, setLngLat: vi.fn(), addTo: vi.fn(), remove: vi.fn() }

    marker.setLngLat.mockReturnValue(marker)
    marker.addTo.mockImplementation(() => { document.body.append(marker.element!); return marker })

    return { handlers, source, map, marker, Map: vi.fn(function Map() { return map }), setWorkerUrl: vi.fn(), Marker: vi.fn(function Marker(options: { element: HTMLElement }) { marker.element = options.element; return marker }), addProtocol: vi.fn() }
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
    const onSelect = vi.fn()
    const view = render(
        <NetworkMap name="Metro" geometry={geometry} statuses={statuses} mine={new Set([1])} neutral={false} selectedIds={[]} onSelect={onSelect} {...props} />,
    )

    return { ...view, onSelect }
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
    it('crea el mapa con el estilo del propio servidor, sin giro y con los controles en español', () => {
        renderMap()

        const options = lib.Map.mock.calls[0][0]

        expect(options.style.sources.madrid.url).toBe(`pmtiles://${globalThis.location.origin}/basemap/madrid.pmtiles`)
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

    it('crea el mapa con la paleta oscura cuando el dispositivo prefiere el tema oscuro', () => {
        vi.stubGlobal('matchMedia', (query: string) => ({ matches: query === '(prefers-color-scheme: dark)', media: query, addEventListener: vi.fn(), removeEventListener: vi.fn() }))

        renderMap()

        expect(lib.Map.mock.calls[0][0].style.layers[0].paint['background-color']).toBe('#0f1c27')
    })

    it('registra el protocolo de los PMTiles una sola vez aunque se cree el mapa varias veces', () => {
        renderMap()
        cleanup()
        renderMap()

        expect(lib.addProtocol.mock.calls.length).toBeLessThanOrEqual(1)
    })

    it('al cargar, pinta los trazados decorados y encuadra el mapa sin animación si se pidió reducir el movimiento', async () => {
        renderMap({ bounds: { south: 40, west: -4, north: 41, east: -3 } })
        await load()

        const data = lib.source.setData.mock.calls.at(-1)?.[0]

        expect(data.features.map((feature: { properties: { emphasis: string } }) => feature.properties.emphasis)).toEqual(['mine', 'affected'])
        expect(lib.map.fitBounds).toHaveBeenCalledWith([[-4, 40], [-3, 41]], expect.objectContaining({ duration: 0, maxZoom: 15 }))
    })

    it('encuadra con animación y deja libre el espacio que tapan los paneles', async () => {
        vi.stubGlobal('matchMedia', () => ({ matches: false, addEventListener: vi.fn(), removeEventListener: vi.fn() }))
        renderMap({ inset: { top: 0, right: 448, bottom: 0, left: 0 } })
        await load()

        expect(lib.map.fitBounds).toHaveBeenCalledWith(expect.anything(), expect.objectContaining({
            duration: 600,
            padding: { top: 32, right: 480, bottom: 32, left: 32 },
        }))
    })

    it('sin matchMedia anima el encuadre y sin trazados no encuadra nada', async () => {
        vi.stubGlobal('matchMedia', undefined)
        renderMap({ geometry: { type: 'FeatureCollection', features: [] } })
        await load()

        expect(lib.map.fitBounds).not.toHaveBeenCalled()
    })

    it('no toca el mapa hasta que carga', () => {
        renderMap()

        expect(lib.source.setData).not.toHaveBeenCalled()
        expect(lib.Marker).not.toHaveBeenCalled()
    })

    it('pone una placa en cada línea que destaca, con su gravedad, y ninguna en el resto', async () => {
        renderMap()
        await load()

        expect(lib.Marker).toHaveBeenCalledTimes(2)
        expect(lib.marker.setLngLat).toHaveBeenCalledWith([-2.5, 40.45])
        expect(await screen.findByRole('button', { name: 'Línea L2, alta. Ver su panel' })).toBeInTheDocument()
    })

    it('elegir una línea la resalta y encuadra el mapa en ella', async () => {
        const { rerender, onSelect } = renderMap()
        await load()
        lib.map.fitBounds.mockClear()

        rerender(<NetworkMap name="Metro" geometry={geometry} statuses={statuses} mine={new Set([1])} neutral={false} selectedIds={[2]} onSelect={onSelect} />)

        expect(lib.map.setFilter).toHaveBeenCalledWith('lines-selected', ['in', ['get', 'lineId'], ['literal', [2]]])
        expect(lib.map.fitBounds).toHaveBeenCalledWith([[-2, 40.4], [-1, 40.5]], expect.anything())
    })

    it('elegir una línea que no está en el trazado solo cambia el filtro', async () => {
        const { rerender, onSelect } = renderMap()
        await load()
        lib.map.fitBounds.mockClear()

        rerender(<NetworkMap name="Metro" geometry={geometry} statuses={statuses} mine={new Set([1])} neutral={false} selectedIds={[99]} onSelect={onSelect} />)

        expect(lib.map.setFilter).toHaveBeenCalledWith('lines-selected', ['in', ['get', 'lineId'], ['literal', [99]]])
        expect(lib.map.fitBounds).not.toHaveBeenCalled()
    })

    it('pulsar una línea en el mapa la elige; una pulsación sin línea se ignora', () => {
        const { onSelect } = renderMap()
        const click = lib.handlers.get('click:lines-hit')!

        click({ features: [{ properties: { lineId: 2 } }] })
        click({ features: [] })

        expect(onSelect).toHaveBeenCalledOnce()
        expect(onSelect).toHaveBeenCalledWith([2])
    })

    it('pulsar la placa de una línea la elige', async () => {
        const { onSelect } = renderMap()
        await load()

        await userEvent.click(await screen.findByRole('button', { name: /Línea L2/ }))

        expect(onSelect).toHaveBeenCalledWith([2])
    })

    it('el puntero cambia sobre las líneas, resalta la que está debajo y se ignoran los fallos de teselas que faltan', () => {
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

    it('un movimiento sin línea quita el resaltado', () => {
        renderMap()
        lib.handlers.get('mousemove:lines-hit')!({ features: [{ properties: { lineId: 2 } }] })
        lib.map.setFilter.mockClear()

        lib.handlers.get('mousemove:lines-hit')!({ features: [] })

        expect(lib.map.setFilter).toHaveBeenCalledWith('lines-hover', ['==', ['get', 'lineId'], -1])
    })

    it('al desmontar quita el mapa y las placas', async () => {
        const { unmount } = renderMap()
        await load()

        unmount()

        expect(lib.map.remove).toHaveBeenCalledOnce()
        expect(lib.marker.remove).toHaveBeenCalled()
    })
})

describe('MapPlate', () => {
    const plate = { lineId: 7, shortName: 'L7', anchor: [0, 0] as const, colors: { background: '#fff', color: '#000' }, severity: '' as const, mine: false }

    it('es un botón con el código de la línea que la elige al pulsarla', async () => {
        const onSelect = vi.fn()

        render(<MapPlate plate={plate} selected={false} onSelect={onSelect} />)
        await userEvent.click(screen.getByRole('button', { name: 'Línea L7. Ver su panel' }))

        expect(onSelect).toHaveBeenCalledWith(7)
        expect(screen.getByRole('button')).toHaveAttribute('aria-pressed', 'false')
    })

    it('con incidencia lleva la marca y la palabra de su gravedad, y marcada si es la elegida', () => {
        const { container } = render(<MapPlate plate={{ ...plate, severity: 'CRITICAL' }} selected onSelect={vi.fn()} />)

        expect(screen.getByRole('button', { name: 'Línea L7, crítica. Ver su panel' })).toHaveAttribute('aria-pressed', 'true')
        expect(container.querySelector('svg')).not.toBeNull()
    })
})

describe('useMediaQuery', () => {
    function Probe() {
        return <p>{useMediaQuery('(min-width: 1000px)') ? 'ancho' : 'estrecho'}</p>
    }

    it('dice si se cumple y se entera de los cambios', () => {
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

    it('sin matchMedia no se cumple nunca', () => {
        vi.stubGlobal('matchMedia', undefined)

        render(<Probe />)

        expect(screen.getByText('estrecho')).toBeInTheDocument()
    })
})

describe('placas que se tapan', () => {
    it('solo se pone la de la línea más importante cuando dos caen en el mismo sitio, y al moverse el mapa se recalcula', async () => {
        renderMap()
        lib.map.project.mockReturnValue({ x: 500, y: 400 })
        await load()

        expect(lib.Marker).toHaveBeenCalledTimes(1)
        expect(await screen.findByRole('button', { name: /Línea L1/ })).toBeInTheDocument()

        lib.map.project.mockImplementation(([lng]: [number, number]) => ({ x: (lng + 10) * 100, y: 400 }))
        await act(async () => lib.handlers.get('moveend:')?.())

        expect(await screen.findByRole('button', { name: /Línea L2/ })).toBeInTheDocument()
    })
})

describe('límites del mapa', () => {
    it('no deja salir de lo que cubre el mapa base cuando la red cabe dentro', async () => {
        renderMap({ bounds: { south: 40, west: -4, north: 41, east: -3.5 } })
        await load()

        expect(lib.map.setMaxBounds).toHaveBeenCalledWith([[-4.6, 39.8], [-3, 41]])
    })

    it('no pone límites si la red sale de lo que cubre el mapa base', async () => {
        renderMap({ bounds: { south: 30, west: -10, north: 50, east: 5 } })
        await load()

        expect(lib.map.setMaxBounds).toHaveBeenCalledWith(null)
    })
})

describe('placas fuera de lo visible y pista', () => {
    it('no pone placas bajo el panel que flota a la derecha y avisa de que acercando se ven más', async () => {
        // The panel covers the last 200 px of a map of 1000: line 1 falls at x = 750 (fits) and line 2 at x = 850 (does
        // not).
        renderMap({ inset: { top: 0, right: 200, bottom: 0, left: 0 } })
        await load()

        expect(await screen.findByRole('button', { name: /Línea L1/ })).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: /Línea L2/ })).not.toBeInTheDocument()
        expect(screen.getByText('Acerca el mapa para ver más placas de línea.')).toBeInTheDocument()
    })

    it('la pista se va cuando el viajero acerca el mapa, no cuando lo encuadra el programa', async () => {
        renderMap({ inset: { top: 0, right: 200, bottom: 0, left: 0 } })
        await load()

        await act(async () => lib.handlers.get('zoomstart:')?.({}))
        expect(screen.getByText(/Acerca el mapa/)).toBeInTheDocument()

        await act(async () => lib.handlers.get('zoomstart:')?.({ originalEvent: {} }))
        expect(screen.queryByText(/Acerca el mapa/)).not.toBeInTheDocument()
    })

    it('si caben todas no hay pista', async () => {
        renderMap()
        await load()

        expect(await screen.findByRole('button', { name: /Línea L2/ })).toBeInTheDocument()
        expect(screen.queryByText(/Acerca el mapa/)).not.toBeInTheDocument()
    })

    it('encuadra todas las líneas de una incidencia a la vez y las resalta', async () => {
        const { rerender, onSelect } = renderMap()
        await load()
        lib.map.fitBounds.mockClear()

        rerender(<NetworkMap name="Metro" geometry={geometry} statuses={statuses} mine={new Set([1])} neutral={false} selectedIds={[1, 2]} onSelect={onSelect} />)

        expect(lib.map.setFilter).toHaveBeenCalledWith('lines-selected', ['in', ['get', 'lineId'], ['literal', [1, 2]]])
        expect(lib.map.fitBounds).toHaveBeenCalledWith([[-3, 40.4], [-1, 40.5]], expect.anything())
    })

    it('el lienzo lleva una etiqueta en español que dice cómo moverlo', () => {
        const canvas = { style: { cursor: '' }, setAttribute: vi.fn() }

        lib.map.getCanvas.mockReturnValue(canvas)
        renderMap()

        expect(canvas.setAttribute).toHaveBeenCalledWith('aria-label', expect.stringContaining('Flechas'))
    })
})

describe('pista de zoom y zonas tapadas', () => {
    it('la pista se anuncia como estado y desaparece al acercar el mapa', async () => {
        renderMap({ inset: { top: 0, right: 200, bottom: 0, left: 0 } })
        await load()

        expect(await screen.findByRole('status')).toHaveTextContent('Acerca el mapa')

        lib.map.getZoom.mockReturnValue(15)
        await act(async () => lib.handlers.get('moveend:')?.())

        expect(screen.queryByRole('status')).not.toBeInTheDocument()
    })

    it('no pone placas bajo una tarjeta que flota encima, medida en pantalla', async () => {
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

    it('resalta la línea elegida con su contorno y su color', async () => {
        const { rerender, onSelect } = renderMap()
        await load()

        rerender(<NetworkMap name="Metro" geometry={geometry} statuses={statuses} mine={new Set([1])} neutral={false} selectedIds={[2]} onSelect={onSelect} />)

        expect(lib.map.setFilter).toHaveBeenCalledWith('lines-selected-line', ['in', ['get', 'lineId'], ['literal', [2]]])
    })
})
