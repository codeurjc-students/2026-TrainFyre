// @vitest-environment jsdom
import { act, cleanup, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useLocation, useNavigate } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { clearMapCache } from '../../src/api'
import { loadDepartures, loadGeometry, loadIncidences, loadMap, loadMapBySource, loadMapStops, loadMapSummaryPage, loadRunningTrips } from '../../src/api/client'
import { Home } from '../../src/pages/Home'
import { render } from './render'

import type { LineView } from '../../src/hooks/useLineView'
import type { Departure, Incidence, MapStops, NetworkLine, RunningTrip, TransportMap } from '../../src/model'

vi.mock('../../src/api/client', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/client')>(),
    loadDepartures: vi.fn(),
    loadGeometry: vi.fn(),
    loadIncidences: vi.fn(),
    loadMap: vi.fn(),
    loadMapBySource: vi.fn(),
    loadMapStops: vi.fn(),
    loadMapSummaryPage: vi.fn(),
    loadRunningTrips: vi.fn(),
}))

// MapLibre needs WebGL: the map is replaced by a double that lets a stop be pressed.
vi.mock('../../src/components/network/NetworkMap', () => ({
    default: ({ openLine, onOpen }: { openLine?: LineView, onOpen: (lineId: number) => void }) => (
        <div data-testid="map" data-line={openLine?.line.shortName} data-stop={openLine?.stopId}>
            {[...openLine?.route?.stops ?? [], ...openLine?.itinerary?.apart ?? []].map(({ position, id, name }) => (
                <button key={`${position}${id}`} type="button" onClick={() => openLine?.onStop(id)}>{name} en el mapa</button>
            ))}
            <button type="button" onClick={() => onOpen(3)}>L3 en el mapa</button>
            <button type="button" onClick={() => onOpen(99)}>una que no existe</button>
        </div>
    ),
}))

function line(id: number, changes: Partial<NetworkLine> = {}): NetworkLine {
    return { id, externalId: `x${id}`, shortName: `L${id}`, longName: `Línea ${id}: Norte - Sur ${id}`, type: 'METRO', color: '004B8D', textColor: 'FFFFFF', hasGeometry: true, ...changes }
}

function network(id: string, name: string, lines: NetworkLine[]): TransportMap {
    return { id, provider: 'seed', externalId: name, name, timezone: 'Europe/Madrid', country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z', lines }
}

const metro = network('22222222-2222-4222-8222-222222222201', 'Metro', [1, 2, 3, 4, 5, 6].map(id => line(id)))
const tram = network('22222222-2222-4222-8222-222222222202', 'Tranvía', [line(21, { externalId: 'x1', shortName: 'T1' })])

const stop = (externalId: string) => ({ externalId, name: `Parada ${externalId}`, latitude: 40, longitude: -3 })
const sequence = (ids: string, headsign?: string) => ({ headsign, stopExternalIds: [...ids] })
const stopsOf = (lineId: number, all: string, ...stopSequences: MapStops['lines'][number]['stopSequences']) => ({ lineId, externalId: `x${lineId}`, stopSequences, stopExternalIds: [...all] })

const stops: MapStops = {
    stops: [...'abcdez'].map(id => stop(id)),
    lines: [
        stopsOf(1, 'abcz', sequence('abc'), sequence('cba')),
        stopsOf(2, 'bd', sequence('bd')),
        stopsOf(3, 'be', sequence('beb', 'Anillo'), sequence('bb', 'Anillo'), sequence('eb', 'Otro')),
        stopsOf(4, 'b'),
        stopsOf(5, 'b'),
    ],
}

const delay: Incidence = {
    id: '00000000-0000-4000-8000-000000000a01',
    affectedNetwork: { provider: 'seed', mapExternalId: 'Metro', lineExternalIds: ['x2'] },
    occurrence: { timestamp: '2026-12-01T09:30:00Z', duration: 'PT2H' },
    description: { name: 'Retraso', summary: 'Resumen' },
    classification: { severity: 'MODERATE', cause: 'OTHER' },
}

const scrollIntoView = vi.fn()
const user = () => userEvent.setup({ advanceTimers: vi.advanceTimersByTime })
const L1 = '/?proveedor=seed&mapa=Metro&linea=x1'

/** Shows the address, and has the button to go back of the browser. */
function Browser() {
    const { search } = useLocation()
    const navigate = useNavigate()

    return (
        <>
            <output data-testid="address">{decodeURIComponent(search)}</output>
            <button type="button" data-testid="back" onClick={() => navigate(-1)}>Atrás</button>
        </>
    )
}

function show(route: string, { wide = true } = {}) {
    vi.stubGlobal('matchMedia', (query: string) => ({ matches: wide && query.includes('1200px'), addEventListener: vi.fn(), removeEventListener: vi.fn() }))

    return render(<><Home /><Browser /></>, { route })
}

// Without moving the focus, as the button of the browser does.
const back = () => act(async () => screen.getByTestId('back').click())

const title = (name: string) => screen.findByRole('heading', { level: 2, name })
const stopList = () => within(screen.getByRole('list', { name: /^Paradas\./ }))
const rows = () => stopList().getAllByRole('button').map(button => button.textContent)

beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'], now: new Date('2026-12-01T10:00:00Z') })
    vi.stubGlobal('scrollTo', vi.fn())
    Element.prototype.scrollIntoView = scrollIntoView
    localStorage.clear()
    vi.mocked(loadMapSummaryPage).mockResolvedValue({ content: [metro, tram], page: 0, hasNext: false })
    vi.mocked(loadMap).mockImplementation(async id => (id === tram.id ? tram : metro))
    vi.mocked(loadMapBySource).mockImplementation(async (_provider, id) => {
        const map = [metro, tram].find(({ externalId }) => externalId === id)

        if (!map) throw new Error('no existe')

        return map
    })
    vi.mocked(loadIncidences).mockResolvedValue([delay])
    vi.mocked(loadGeometry).mockResolvedValue({ type: 'FeatureCollection', features: [] })
    vi.mocked(loadMapStops).mockResolvedValue(stops)
    vi.mocked(loadRunningTrips).mockResolvedValue([])
    vi.mocked(loadDepartures).mockResolvedValue([])
})

afterEach(() => {
    cleanup()
    clearMapCache()
    vi.resetAllMocks()
    vi.unstubAllGlobals()
    vi.useRealTimers()
})

describe('opening a line', () => {
    it('from the list, its panel takes the place of the list, the address says it and the focus goes to its title', async () => {
        show('/')
        await user().click(await screen.findByText('5 líneas sin incidencias'))
        expect(loadMapStops).not.toHaveBeenCalled()

        await user().click(screen.getByRole('link', { name: 'Ver la línea L1' }))

        expect(await title('Línea L1: Norte - Sur 1')).toHaveFocus()
        expect(screen.getByTestId('address')).toHaveTextContent('?proveedor=seed&mapa=Metro&linea=x1')
        expect(document.title).toBe('Línea L1: Norte - Sur 1 · TrainFyre')
        expect(screen.getByRole('region', { name: 'Línea L1' })).toBeInTheDocument()
        expect(screen.queryByRole('heading', { name: /Incidencias vigentes/ })).not.toBeInTheDocument()
        expect(await screen.findByRole('heading', { name: 'Hacia Parada c' })).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Sin incidencias' })).toBeInTheDocument()
    })

    it('offers to put it in another web, with the line already chosen', async () => {
        show(L1)
        await title('Línea L1: Norte - Sur 1')

        expect(screen.getByRole('link', { name: 'Insertar en tu web' })).toHaveAttribute('href', '/insertar?proveedor=seed&mapa=Metro&linea=x1')
    })

    it.each([
        ['the way back of the panel', () => user().click(screen.getByRole('link', { name: 'Estado de la red' }))],
        ['the button of the browser', () => back()],
    ])('%s returns to the list as it was, with the focus where it was', async (_name, goBack) => {
        show('/')
        await user().click(await screen.findByText('5 líneas sin incidencias'))
        await user().click(screen.getByRole('link', { name: 'Ver la línea L1' }))
        await title('Línea L1: Norte - Sur 1')

        await goBack()

        expect(await screen.findByRole('link', { name: 'Ver la línea L1' })).toHaveFocus()
        expect(screen.getByText('5 líneas sin incidencias').closest('details')).toHaveAttribute('open')
        expect(screen.getByTestId('address')).toBeEmptyDOMElement()
        expect(document.title).toBe('Incidencias del transporte público hoy · TrainFyre')
    })

    it('from the map, the way back takes the focus to the title of the page', async () => {
        show('/')
        await user().click(await screen.findByRole('button', { name: 'L3 en el mapa' }))
        await title('Línea L3: Norte - Sur 3')
        // The plate that was pressed is no longer in the map.
        screen.getByRole('button', { name: 'L3 en el mapa' }).remove()

        await back()

        expect(await screen.findByRole('heading', { level: 1 })).toHaveFocus()
    })

    it('the map does not open a line that the network does not have', async () => {
        show('/')

        await user().click(await screen.findByRole('button', { name: 'una que no existe' }))

        expect(screen.getByTestId('address')).toBeEmptyDOMElement()
    })
})

describe('a shared link', () => {
    it('opens the line of its map, although another one was the last seen, and moves nothing', async () => {
        localStorage.setItem('trainfyre.map', metro.id)
        show('/?proveedor=seed&mapa=Tranvía&linea=x1')

        await title('Línea T1: Norte - Sur 21')

        expect(loadMap).not.toHaveBeenCalled()
        expect(globalThis.scrollTo).not.toHaveBeenCalled()

        await user().click(screen.getByRole('link', { name: 'Estado de la red' }))

        // The network that is left is the one of the line, not the last seen.
        expect(await screen.findByRole('link', { name: 'Ver la línea T1' })).toBeInTheDocument()
    })

    it('opens a map that is not yet in the list', async () => {
        vi.mocked(loadMapSummaryPage).mockResolvedValue({ content: [metro], page: 0, hasNext: false })
        show('/?proveedor=seed&mapa=Tranvía&linea=x1')

        expect(await title('Línea T1: Norte - Sur 21')).toBeInTheDocument()
    })

    it.each([
        ['the line', '/?proveedor=seed&mapa=Metro&linea=nada'],
        ['the map', '/?proveedor=seed&mapa=Nada&linea=x1'],
    ])('shows the network if %s does not exist', async (_name, route) => {
        show(route)

        expect(await screen.findByRole('heading', { name: 'Incidencias vigentes (1)' })).toBeInTheDocument()
    })

    it('choosing another map leaves the line', async () => {
        show(L1)
        await title('Línea L1: Norte - Sur 1')

        await user().click(screen.getByRole('combobox', { name: 'Mapa' }))
        await user().click(await screen.findByRole('option', { name: /Tranvía/ }))

        expect(await screen.findByRole('link', { name: 'Ver la línea T1' })).toBeInTheDocument()
        expect(screen.getByTestId('address')).toBeEmptyDOMElement()
    })
})

describe('the stops of a line', () => {
    it('go in order and name three transfers at most, and how many more there are', async () => {
        show(L1)
        await screen.findByRole('heading', { name: 'Hacia Parada c' })

        expect(rows()).toEqual(['Parada a', 'Parada b. Transbordo con L2 L3 L4 +1y 1 más', 'Parada c'])
    })

    it('change of direction', async () => {
        show(L1)

        await user().click(await screen.findByRole('button', { name: 'Cambiar sentido' }))

        expect(screen.getByRole('heading', { name: 'Hacia Parada a' })).toBeInTheDocument()
        expect(rows()[0]).toBe('Parada c')
    })

    it('are chosen by pressing them: the map marks them and each transfer leads to its line, where the stop is still chosen', async () => {
        show(L1)
        await screen.findByRole('heading', { name: 'Hacia Parada c' })

        await user().click(stopList().getByRole('button', { name: /Parada b/ }))

        expect(stopList().getByRole('button', { name: 'Parada b' })).toHaveAttribute('aria-pressed', 'true')
        expect(await screen.findByTestId('map')).toHaveAttribute('data-stop', 'b')

        const transfers = within(screen.getByRole('list', { name: 'Transbordos en Parada b' })).getAllByRole('link')

        expect(transfers.map(link => link.textContent)).toEqual(['L2', 'L3', 'L4', 'L5'])

        await user().click(transfers[0])
        await title('Línea L2: Norte - Sur 2')

        expect(stopList().getByRole('button', { name: 'Parada b' })).toHaveAttribute('aria-pressed', 'true')
        // Its only route has no direction to change.
        expect(screen.queryByRole('button', { name: 'Cambiar sentido' })).not.toBeInTheDocument()

        await user().click(stopList().getByRole('button', { name: 'Parada b' }))

        expect(stopList().getByRole('button', { name: /Parada b/ })).toHaveAttribute('aria-pressed', 'false')
    })

    it('are no longer chosen after closing the line', async () => {
        show(L1)
        await screen.findByRole('heading', { name: 'Hacia Parada c' })
        await user().click(stopList().getByRole('button', { name: 'Parada a' }))
        await user().click(screen.getByRole('link', { name: 'Estado de la red' }))
        await user().click(await screen.findByRole('button', { name: 'L3 en el mapa' }))
        await title('Línea L3: Norte - Sur 3')

        expect(screen.getByTestId('map')).not.toHaveAttribute('data-stop')
    })

    it.each([[true, 1], [false, 0]])('chosen on the map come into the view of the panel only if it is beside it (wide: %s)', async (wide, times) => {
        show(L1, { wide })
        await screen.findByRole('heading', { name: 'Hacia Parada c' })
        if (!wide) await user().click(screen.getByText('Mapa de la línea'))
        const press = await screen.findByRole('button', { name: 'Parada b en el mapa' })

        scrollIntoView.mockClear()
        await user().click(press)
        await act(() => new Promise(resolve => { requestAnimationFrame(resolve) }))

        expect(stopList().getByRole('button', { name: 'Parada b' })).toHaveAttribute('aria-pressed', 'true')
        expect(scrollIntoView).toHaveBeenCalledTimes(times)
    })

    it('where only some trips stop go apart, folded until one of them is chosen on the map', async () => {
        show(L1)

        const fold = (await screen.findByText('Algunos servicios paran en 1 parada más')).closest('details')

        expect(fold).not.toHaveAttribute('open')

        await user().click(await screen.findByRole('button', { name: 'Parada z en el mapa' }))

        expect(fold).toHaveAttribute('open')
        expect(within(screen.getByRole('list', { name: 'Paradas de solo algunos servicios' })).getByRole('button', { name: 'Parada z' })).toHaveAttribute('aria-pressed', 'true')
    })

    it('say how many are apart if there are several', async () => {
        vi.mocked(loadMapStops).mockResolvedValue({ ...stops, lines: [stopsOf(1, 'abcdz', sequence('abc'))] })
        show(L1)

        expect(await screen.findByText('Algunos servicios paran en 2 paradas más')).toBeInTheDocument()
    })

    it('of a line with more than two routes are chosen by the name of the route', async () => {
        show('/?proveedor=seed&mapa=Metro&linea=x3')

        const choice = await screen.findByRole('combobox', { name: 'Recorrido' })

        expect(within(choice).getAllByRole('option')).toHaveLength(3)
        // A ring starts and ends in the same stop.
        expect(rows().map(text => text?.slice(0, 8))).toEqual(['Parada b', 'Parada e', 'Parada b'])

        await user().selectOptions(choice, '2')

        expect(rows().map(text => text?.slice(0, 8))).toEqual(['Parada e', 'Parada b'])
    })
})

describe('following a transfer', () => {
    const paint = () => act(() => new Promise(resolve => { requestAnimationFrame(resolve) }))

    async function follow(from: RegExp, to: string) {
        await screen.findByRole('heading', { name: 'Hacia Parada c' })
        await user().click(stopList().getByRole('button', { name: from }))
        scrollIntoView.mockClear()
        await user().click(within(screen.getByRole('list', { name: /^Transbordos/ })).getByRole('link', { name: to }))
        await paint()
    }

    it.each([
        ['in the direction that stops there', [stopsOf(2, 'dezbd', sequence('de', 'Ida'), sequence('zb', 'Vuelta'))], 'Hacia Vuelta', 'Parada b'],
        ['at the platform of the station where it stops', [stopsOf(2, 'de', sequence('de', 'Ida'))], 'Parada e', 'Parada e'],
    ])('opens the line %s, with the stop chosen and in view', async (_name, lines, heading, chosen) => {
        const inStation = stops.stops.map(each => (['b', 'e'].includes(each.externalId) ? { ...each, stationExternalId: 'S' } : each))
        vi.mocked(loadMapStops).mockResolvedValue({ stops: inStation, lines: [stopsOf(1, 'abc', sequence('abc')), ...lines] })
        show(L1)

        await follow(/Parada b/, 'Línea L2: Norte - Sur 2')

        expect(screen.getByText(heading)).toBeInTheDocument()
        expect(stopList().getByRole('button', { name: chosen })).toHaveAttribute('aria-pressed', 'true')
        expect(scrollIntoView).toHaveBeenCalledExactlyOnceWith({ block: 'center' })
        expect(scrollIntoView.mock.contexts[0]).toHaveTextContent(chosen)
    })

    it('without a stop chosen, a line opens at its top', async () => {
        show(L1)
        await screen.findByRole('heading', { name: 'Hacia Parada c' })
        scrollIntoView.mockClear()
        await user().click(await screen.findByRole('button', { name: 'L3 en el mapa' }))
        await paint()

        expect(scrollIntoView).not.toHaveBeenCalled()
    })
})

describe('the next departures of a stop', () => {
    // The hour of the place is the one of the device.
    beforeEach(() => { vi.stubEnv('TZ', 'Europe/Madrid') })

    afterEach(() => { vi.unstubAllEnvs() })

    const departure = (ids: string, time: string, changes: Partial<Departure> = {}): Departure => ({
        tripExternalId: ids + time, stopExternalIds: [...ids], stop: 1, plannedAt: `2026-12-01T${time}Z`, expectedAt: `2026-12-01T${time}Z`, status: 'SCHEDULED', ...changes,
    })
    const items = () => within(screen.getByRole('list', { name: /^Próximas salidas/ })).getAllByRole('listitem').map(item => item.textContent)

    async function choose(name: RegExp) {
        await screen.findByRole('heading', { name: 'Hacia Parada c' })
        await user().click(stopList().getByRole('button', { name }))
    }

    it('are shown once it is chosen, only the ones of the direction on screen', async () => {
        vi.mocked(loadDepartures).mockResolvedValue([
            departure('abc', '10:01:00', { status: 'EXPECTED', plannedAt: '2026-12-01T09:57:30Z' }),
            departure('abc', '10:05:00', { status: 'CANCELLED' }),
            departure('cba', '10:06:00'),
            departure('abz', '12:30:00'),
        ])
        show(L1)
        await screen.findByRole('heading', { name: 'Hacia Parada c' })
        expect(loadDepartures).not.toHaveBeenCalled()

        await choose(/Parada b/)

        expect(await screen.findByRole('list', { name: 'Próximas salidas' })).toBeInTheDocument()
        expect(items()).toEqual(['11:01 en 1 min 3 min de retraso', '11:05  Cancelado', '13:30  Según horario a Parada z'])
        expect(loadDepartures).toHaveBeenCalledWith(metro, metro.lines[0], 'b', expect.any(AbortSignal))

        await user().click(screen.getByRole('button', { name: 'Cambiar sentido' }))

        expect(items()).toEqual(['11:06 en 6 min'])
    })

    it('say once that they come from the timetable, if all of them do, and the day of the ones of tomorrow', async () => {
        vi.mocked(loadDepartures).mockResolvedValue([departure('abc', '10:01:00'), departure('abc', '10:01:00', { tripExternalId: 't', expectedAt: '2026-12-02T05:05:00Z' })])
        show(L1)
        await choose(/Parada b/)

        expect(await screen.findByRole('list', { name: 'Próximas salidas, según el horario' })).toBeInTheDocument()
        expect(items()).toEqual(['11:01 en 1 min', 'Mañana 06:05 '])
    })

    it.each([
        ['if the device has another one', 'America/New_York', 'hora de New York', '05:01 en 1 min'],
        ['if nobody knows the one of the place', 'Marte/Olimpo', 'hora de tu dispositivo', '11:01 en 1 min'],
    ])('say whose hour it is %s', async (_name, timezone, whose, expected) => {
        vi.mocked(loadMapBySource).mockResolvedValue({ ...metro, timezone })
        vi.mocked(loadMap).mockResolvedValue({ ...metro, timezone })
        vi.mocked(loadDepartures).mockResolvedValue([departure('abc', '10:01:00')])
        show(L1)
        await choose(/Parada b/)

        expect(await screen.findByRole('list', { name: `Próximas salidas, según el horario (${whose})` })).toBeInTheDocument()
        expect(items()).toEqual([expected])
    })

    it('are only in the first row of a stop where a ring passes twice', async () => {
        vi.mocked(loadDepartures).mockResolvedValue([departure('beb', '10:01:00')])
        show('/?proveedor=seed&mapa=Metro&linea=x3')
        await screen.findByRole('combobox', { name: 'Recorrido' })
        await user().click(stopList().getAllByRole('button', { name: /Parada b/ })[1])

        expect(await screen.findAllByRole('list', { name: /^Próximas salidas/ })).toHaveLength(1)
    })

    it('are not asked in a line that does not go to the stop that was chosen', async () => {
        show(L1)
        await choose(/Parada a/)
        vi.mocked(loadDepartures).mockClear()
        await user().click(await screen.findByRole('button', { name: 'L3 en el mapa' }))
        await title('Línea L3: Norte - Sur 3')

        expect(loadDepartures).not.toHaveBeenCalled()
    })

    it('leave the stop as it is if they cannot be known', async () => {
        vi.mocked(loadDepartures).mockRejectedValue(new Error('caído'))
        show(L1)
        await choose(/Parada b/)
        await act(async () => {})

        expect(screen.queryByText(/Próximas salidas/)).not.toBeInTheDocument()
        expect(screen.queryByText('caído')).not.toBeInTheDocument()
    })
})

describe('the vehicles of a line', () => {
    const trip = (ids: string, currentStop: number, changes: Partial<RunningTrip> = {}): RunningTrip => ({
        tripExternalId: `${ids}${currentStop}`, stopExternalIds: [...ids], currentStop, status: 'IN_TRANSIT', seenAt: '2026-12-01T10:00:00Z', ...changes,
    })

    it('are said in the row of the stop where they are or that they go to, only the ones of the direction on screen', async () => {
        vi.mocked(loadRunningTrips).mockResolvedValue([
            trip('abc', 1, { delaySeconds: 250 }),
            trip('abc', 2, { status: 'STOPPED', platform: '1', delaySeconds: 0 }),
            trip('bc', 1),
            trip('cba', 1, { delaySeconds: 60 }),
        ])
        show(L1)

        expect(await screen.findByText('3 trenes en marcha')).toBeInTheDocument()
        expect(screen.getByText(/en este sentido/)).toHaveTextContent('3 trenes en marcha en este sentido. Actualizado hace menos de 1 min.')
        expect(rows()).toEqual([
            'Parada a',
            'Parada b. Transbordo con L2 L3 L4 +1y 1 más. 4 min de retraso · En camino',
            'Parada c. En hora · Parado en la vía 1. En camino',
        ])

        await user().click(screen.getByRole('button', { name: 'Cambiar sentido' }))

        expect(screen.getByText('1 tren en marcha')).toBeInTheDocument()
        expect(rows()[1]).toContain('1 min de retraso')
    })

    it('that are in a stop of only some trips are told in its title, which is folded', async () => {
        vi.mocked(loadRunningTrips).mockResolvedValue([trip('abz', 2)])
        show(L1)

        expect(await screen.findByText('Algunos servicios paran en 1 parada más · 1 tren')).toBeInTheDocument()
        expect(within(screen.getByRole('list', { name: 'Paradas de solo algunos servicios', hidden: true })).getByText(/En camino · a Parada z/)).toBeInTheDocument()
    })

    it('that were seen a while ago say it, and a line with one way does not speak of directions', async () => {
        vi.mocked(loadRunningTrips).mockResolvedValue([trip('bd', 1, { seenAt: '2026-12-01T09:57:00Z' })])
        show('/?proveedor=seed&mapa=Metro&linea=x2')

        expect((await screen.findByText('1 tren en marcha')).parentElement).toHaveTextContent('1 tren en marcha. Actualizado hace menos de 4 min.')
        expect(rows()[1]).toBe('Parada d. En camino · visto hace 3 min')
    })

    it('leave the line as it is if they cannot be known', async () => {
        vi.mocked(loadRunningTrips).mockRejectedValue(new Error('caído'))
        show(L1)
        await screen.findByRole('heading', { name: 'Hacia Parada c' })

        expect(rows()).toHaveLength(3)
        expect(screen.queryByText(/en marcha/)).not.toBeInTheDocument()
        expect(screen.queryByText('caído')).not.toBeInTheDocument()
    })
})

describe('what is not known of a line', () => {
    it('says that there is no route', async () => {
        show('/?proveedor=seed&mapa=Metro&linea=x6')

        expect(await screen.findByText('No tenemos el recorrido de esta línea.')).toBeInTheDocument()
    })

    it('says that the stops could not be loaded and tries again', async () => {
        vi.mocked(loadMapStops).mockRejectedValueOnce(new Error('caído'))
        show(L1)

        await user().click(await screen.findByRole('button', { name: 'Volver a cargar' }))

        expect(await screen.findByRole('heading', { name: 'Hacia Parada c' })).toBeInTheDocument()
    })

    it('says nothing of its state until the incidences arrive, but already shows its stops', async () => {
        vi.mocked(loadIncidences).mockReturnValue(new Promise(() => {}))
        show(L1)

        expect(await screen.findByRole('heading', { name: 'Hacia Parada c' })).toBeInTheDocument()
        expect(screen.getByText('Cargando el estado de la línea…')).toBeInTheDocument()
        expect(screen.queryByText('Sin incidencias')).not.toBeInTheDocument()
    })

    it('says that its state could not be loaded, and shows its stops', async () => {
        vi.mocked(loadIncidences).mockRejectedValue(new Error('caído'))
        show(L1)

        expect(await screen.findByRole('heading', { name: 'Hacia Parada c' })).toBeInTheDocument()
        expect(await screen.findByRole('button', { name: 'Volver a cargar' })).toBeInTheDocument()
        expect(screen.queryByText('Sin incidencias')).not.toBeInTheDocument()
    })
})

describe('the state of a line', () => {
    it('is its incidence, with the link to it and without repeating which line it is', async () => {
        show('/?proveedor=seed&mapa=Metro&linea=x2')
        await title('Línea L2: Norte - Sur 2')

        const panel = await screen.findByRole('article', { name: 'Línea L2' })

        expect(within(panel).getByRole('heading', { name: 'Moderada. Retraso' })).toBeInTheDocument()
        expect(within(panel).getByRole('link', { name: /Ver incidencia/ })).toHaveAttribute('href', `/incidencias/${delay.id}`)
        expect(within(panel).queryByRole('link', { name: /Ver la línea/ })).not.toBeInTheDocument()
        expect(within(panel).queryByText('Norte - Sur 2')).not.toBeInTheDocument()
    })
})

describe('a line on a phone', () => {
    it('keeps its map folded, and its title says of what it is', async () => {
        show(L1, { wide: false })
        await title('Línea L1: Norte - Sur 1')

        expect(screen.getByText('Mapa de la línea').closest('details')).not.toHaveAttribute('open')
        await waitFor(() => expect(loadMapStops).toHaveBeenCalledOnce())
        expect(loadGeometry).not.toHaveBeenCalled()
    })

    it('does not promise a map of a line without a path', async () => {
        vi.mocked(loadMapBySource).mockResolvedValue({ ...metro, lines: [line(1, { hasGeometry: false }), line(2)] })
        show(L1, { wide: false })
        await title('Línea L1: Norte - Sur 1')

        expect(await screen.findByText(/^Mapa de la red/)).toBeInTheDocument()
    })
})
