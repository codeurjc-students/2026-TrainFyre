// @vitest-environment jsdom
import { cleanup, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { logout } from '../../src/api'
import { publishSession } from '../../src/api/session'
import { LinePanel } from '../../src/components/network/LinePanel'
import { NetworkDiagram } from '../../src/components/network/NetworkDiagram'
import { SeverityMark } from '../../src/components/network/SeverityMark'
import { useIncidences } from '../../src/hooks/useIncidences'
import { useResource } from '../../src/hooks/useResource'
import { Home } from '../../src/pages/Home'
import { lineStatuses, severityOrder } from '../../src/model'
import { render } from './render'
import { incidenceStream } from './resources'

import type { MarkKind } from '../../src/components/network/SeverityMark'
import type { Incidence, NetworkLine, Severity, Subscription, TransportMap } from '../../src/model'

vi.mock('../../src/hooks/useResource', () => ({ useResource: vi.fn() }))
vi.mock('../../src/hooks/useIncidences', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/hooks/useIncidences')>(),
    useIncidences: vi.fn(),
}))

const NOW = new Date('2026-12-01T10:00:00Z')
const resource = vi.mocked(useResource)
const reload = vi.fn()

function line(id: number, externalId: string, shortName: string, longName: string): NetworkLine {
    return { id, externalId, shortName, longName, type: 'METRO', color: 'ED1C24', textColor: 'FFFFFF' }
}

function map(id: string, name: string, externalId: string, lines: NetworkLine[]): TransportMap {
    return {
        id,
        provider: 'seed',
        externalId,
        name,
        timezone: 'Europe/Madrid',
        country: 'ES',
        website: null,
        lastUpdatedAt: '2026-10-02T00:00:00Z',
        lines,
    }
}

const metro = map('22222222-2222-4222-8222-222222222201', 'Metro', '1', [
    line(1, '101', 'L1', 'Línea 1: Norte - Sur'),
    line(6, '106', 'L6', 'Línea 6: Circular'),
    line(3, '103', 'L3', 'Línea 3: Centro - Sur'),
])
const buses = map('22222222-2222-4222-8222-222222222202', 'Autobuses', '2', [
    line(9, '201', '27', 'Línea 27: Embajadores - Plaza de Castilla'),
])

function incidence(
    id: string,
    lines: string[],
    severity: Severity,
    duration = 'PT2H',
    mapExternalId = '1',
): Incidence {
    return {
        id,
        affectedNetwork: { provider: 'seed', mapExternalId, lineExternalIds: lines },
        occurrence: { timestamp: '2026-12-01T09:30:00Z', duration },
        description: { name: `Aviso ${id.slice(-2)}`, summary: 'Resumen' },
        classification: { severity, cause: 'OTHER' },
    }
}

const delay = incidence('00000000-0000-4000-8000-000000000a01', ['106'], 'MODERATE')
const notice = incidence('00000000-0000-4000-8000-000000000a02', ['103'], 'INFORMATIONAL', 'PT0S')

const subscription: Subscription = {
    lines: [6],
    startTime: '07:00',
    endTime: '09:00',
    zone: 'Europe/Madrid',
    daysOfTheWeek: ['MONDAY'],
    expiration: '2099-12-03T10:00:00Z',
}

function withoutLines({ lines: _lines, ...summary }: TransportMap) {
    return summary
}

interface Overrides {
    /** State of the detail of the open map, instead of the data. */
    readonly detail?: { loading?: boolean, error?: string }
}

function loaded(maps: TransportMap[] | undefined, incidences: Incidence[] | undefined, error = '', { detail }: Overrides = {}) {
    resource.mockImplementation(((key: string) => {
        if (key === 'map-summaries') return { data: maps?.map(item => withoutLines(item)), error, loading: false, reload }
        if (key.startsWith('incidences:')) return { data: incidences, error: '', loading: false, reload }
        if (key.startsWith('map:') && detail) {
            return { data: undefined, error: detail.error ?? '', loading: detail.loading ?? false, reload }
        }

        return { data: maps?.find(item => key === `map:${item.id}`), error: '', loading: false, reload }
    }) as typeof useResource)
}

/** Answers each resource by its key, with a fixed value. */
function provide(table: Record<string, unknown>) {
    resource.mockImplementation(((key: string) => ({
        data: table[key],
        error: '',
        loading: false,
        reload,
    })) as typeof useResource)
}

function signIn(subscriptions: Subscription[]) {
    publishSession({
        id: '00000000-0000-4000-8000-000000000001',
        token: 'token',
        deadline: Date.now() + 60_000,
        user: { email: 'pablo@trainfyre.test', roles: ['USER'], alertSubscriptions: subscriptions },
    })
}

beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(NOW)
})

afterEach(() => {
    cleanup()
    localStorage.clear()
    logout('')
    resource.mockReset()
    reload.mockReset()
    vi.useRealTimers()
})

describe('network status screen', () => {
    it('shows a visitor the lines with incidences and invites them to create an account', () => {
        loaded([metro, buses], [delay, notice])

        render(<Home />)

        expect(screen.getByRole('heading', { name: 'Estado de la red', level: 1 })).toBeInTheDocument()
        expect(screen.getByText('2 líneas de la red tienen una incidencia vigente.')).toBeInTheDocument()
        const invite = screen.getByRole('region', { name: 'Sigue tus líneas' })

        expect(within(invite).getByRole('link', { name: 'Crear cuenta' })).toHaveAttribute('href', '/registro')
        expect(within(invite).getByRole('link', { name: 'Ya tengo cuenta' })).toHaveAttribute('href', '/acceso')
        expect(screen.queryByRole('heading', { name: 'Mis líneas' })).not.toBeInTheDocument()
    })

    it('writes the verdict of each incidence in words, with its lines, and links to it', () => {
        loaded([metro], [delay, notice])

        render(<Home />)

        const l6 = screen.getByRole('article', { name: 'Moderada. Aviso 01. Línea L6' })

        expect(within(l6).getByText(/Moderada\./)).toBeInTheDocument()
        expect(within(l6).getByRole('heading', { name: /Aviso 01/ })).toBeInTheDocument()
        expect(within(l6).getByRole('list', { name: 'Líneas afectadas' })).toHaveTextContent('L6')
        expect(within(l6).getByText(/^Hasta /)).toBeInTheDocument()
        expect(within(l6).getByRole('link', { name: /Ver incidencia/ }))
            .toHaveAttribute('href', `/incidencias/${delay.id}`)

        const l3 = screen.getByRole('article', { name: 'Informativa. Aviso 02. Línea L3' })

        expect(within(l3).getByText(/Informativa\./)).toBeInTheDocument()
        expect(within(l3).queryByText(/^Hasta /)).not.toBeInTheDocument()
        expect(within(screen.getByRole('article', { name: 'Línea L1' })).getByText('Sin incidencias')).toBeInTheDocument()
    })

    it('puts the most serious incidence first and leaves the lines without incidences in compact rows', () => {
        loaded([metro], [delay, notice])

        render(<Home />)

        const names = screen.getAllByRole('article').map(article => article.getAttribute('aria-label'))

        expect(names).toEqual(['Moderada. Aviso 01. Línea L6', 'Informativa. Aviso 02. Línea L3', 'Línea L1'])
    })

    it('separates the lines of the user and summarizes their status', () => {
        signIn([subscription])
        loaded([metro, buses], [delay, notice])

        render(<Home />)

        expect(screen.getByRole('heading', { name: 'Tus líneas hoy', level: 1 })).toBeInTheDocument()
        expect(screen.getByText('1 línea de tus líneas tiene una incidencia vigente.')).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Mis líneas' })).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: /^Otras incidencias/ })).toBeInTheDocument()
        expect(screen.queryByRole('region', { name: 'Sigue tus líneas' })).not.toBeInTheDocument()
    })

    it('says that all is well when the lines of the user have no incidences', () => {
        signIn([{ ...subscription, lines: [1] }])
        loaded([metro], [delay])

        render(<Home />)

        expect(screen.getByText('Ninguna incidencia vigente en tus líneas.')).toBeInTheDocument()
    })

    it('invites a user without subscriptions to create an alert and says that they will be told by email', () => {
        signIn([])
        loaded([metro], [])

        render(<Home />)

        // Without followed lines, the title does not promise «tus líneas»: it says the same as the summary of the
        // network.
        expect(screen.getByRole('heading', { name: 'Estado de la red', level: 1 })).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Todavía no sigues ninguna línea' })).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Crear una alerta' })).toHaveAttribute('href', '/cuenta')
        expect(screen.getByText(/te escribiremos si una incidencia les afecta en tu horario/)).toBeInTheDocument()
    })

    it('opens the first map, lets another be searched and remembers the choice', async () => {
        const events = userEvent.setup()
        loaded([metro, buses], [])

        render(<Home />)

        const search = screen.getByRole('combobox', { name: 'Mapa' })

        expect(search).toHaveValue('Metro')
        expect(screen.getByRole('article', { name: 'Línea L1' })).toBeInTheDocument()

        await events.clear(search)
        await events.type(search, 'autobus')
        await events.click(screen.getByRole('option', { name: /Autobuses/ }))

        expect(screen.getByRole('combobox', { name: 'Mapa' })).toHaveValue('Autobuses')
        expect(screen.getByRole('article', { name: 'Línea 27' })).toBeInTheDocument()
        expect(screen.queryByRole('article', { name: 'Línea L1' })).not.toBeInTheDocument()
        expect(localStorage.getItem('trainfyre.map')).toBe(buses.id)
    })

    it('opens the last chosen map and goes back to the first if it no longer exists', () => {
        loaded([metro, buses], [])
        localStorage.setItem('trainfyre.map', buses.id)

        const { unmount } = render(<Home />)

        expect(screen.getByRole('combobox', { name: 'Mapa' })).toHaveValue('Autobuses')
        unmount()

        localStorage.setItem('trainfyre.map', 'desaparecido')
        render(<Home />)

        expect(screen.getByRole('combobox', { name: 'Mapa' })).toHaveValue('Metro')
    })

    it('opens the remembered map even if it is not among the first pages of the list', () => {
        localStorage.setItem('trainfyre.map', buses.id)
        resource.mockImplementation(((key: string) => ({
            data: {
                'map-summaries': [withoutLines(metro)],
                [`incidences:${buses.id}`]: [],
                [`map:${buses.id}`]: buses,
            }[key],
            error: '',
            loading: false,
            reload,
        })) as typeof useResource)

        render(<Home />)

        expect(screen.getByRole('combobox', { name: 'Mapa' })).toHaveValue('Autobuses')
        expect(screen.getByRole('article', { name: 'Línea 27' })).toBeInTheDocument()
    })

    it('waits for the remembered map before choosing another', () => {
        localStorage.setItem('trainfyre.map', buses.id)
        const table: Record<string, unknown> = { 'map-summaries': [withoutLines(metro)], [`incidences:${buses.id}`]: [] }

        resource.mockImplementation(((key: string) => ({
            data: table[key],
            error: '',
            loading: key === `map:${buses.id}`,
            reload,
        })) as typeof useResource)

        render(<Home />)

        expect(screen.getByRole('heading', { name: 'Estado de la red', level: 1 })).toBeInTheDocument()
        expect(screen.getByText('Cargando las líneas…')).toBeInTheDocument()
        expect(screen.queryByRole('combobox')).not.toBeInTheDocument()
    })

    it('does not offer to search a network when there is only one', () => {
        loaded([metro], [])

        render(<Home />)

        expect(screen.queryByRole('combobox')).not.toBeInTheDocument()
    })

    it('keeps the header while the lines of the map load', () => {
        loaded([metro, buses], [], '', { detail: { loading: true } })

        render(<Home />)

        expect(screen.getByRole('heading', { name: 'Estado de la red', level: 1 })).toBeInTheDocument()
        expect(screen.getByText('Cargando las líneas…')).toBeInTheDocument()
    })

    it('shows the error of the map and allows retrying without losing the header', async () => {
        const events = userEvent.setup()
        loaded([metro, buses], [], '', { detail: { error: 'Sin conexión' } })

        render(<Home />)

        expect(screen.getByText('Sin conexión')).toBeInTheDocument()
        expect(screen.getByRole('combobox', { name: 'Mapa' })).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalledOnce()
    })

    describe('how old what is seen is', () => {
        function withFreshness(extra: { refreshing?: boolean, refreshError?: string }, minutesAgo = 4) {
            const updatedAt = new Date(Date.now() - minutesAgo * 60_000)

            resource.mockImplementation(((key: string) => {
                if (key === 'map-summaries') return { data: [withoutLines(metro)], error: '', loading: false, reload }
                if (key.startsWith('incidences:')) return { data: [], error: '', loading: false, reload, updatedAt, ...extra }

                return { data: key === `map:${metro.id}` ? metro : undefined, error: '', loading: false, reload }
            }) as typeof useResource)
        }

        it('says the real time of the data and how long ago it was, not the time «Actualizar» was pressed', () => {
            withFreshness({})

            render(<Home />)

            expect(screen.getByText(/^Datos de las \d\d:\d\d \(hace 4 min\)$/)).toBeInTheDocument()
        })

        it('claims no time while nothing has arrived', () => {
            loaded([metro], undefined)

            render(<Home />)

            expect(screen.queryByText(/^Datos de las/)).not.toBeInTheDocument()
        })

        it('says that it is refreshing while the previous data is still seen', () => {
            withFreshness({ refreshing: true })

            render(<Home />)

            expect(screen.getByText(/· Actualizando…$/)).toBeInTheDocument()
        })

        it('if the refresh fails it says so with the time of what is seen and allows retrying', async () => {
            const events = userEvent.setup()
            withFreshness({ refreshError: 'sin red' }, 12)

            render(<Home />)

            expect(screen.getByRole('alert')).toHaveTextContent(/No se pudo actualizar\. Lo que ves es de las \d\d:\d\d \(hace 12 min\)\./)

            await events.click(screen.getByRole('button', { name: 'Reintentar' }))

            expect(reload).toHaveBeenCalled()
        })
    })

    it('reloads the data on refresh', async () => {
        const events = userEvent.setup()
        loaded([metro], [])

        render(<Home />)
        await events.click(screen.getByRole('button', { name: 'Actualizar' }))

        expect(reload).toHaveBeenCalledTimes(3)
    })

    it('keeps the header and tells the load in each area while nothing arrives', () => {
        resource.mockReturnValue({ data: undefined, error: '', loading: true, reload })

        render(<Home />)

        expect(screen.getByRole('heading', { name: 'Estado de la red', level: 1 })).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Actualizar' })).toBeInTheDocument()
        expect(screen.getByText('Cargando los mapas…')).toBeInTheDocument()
        expect(screen.getByText('Cargando las líneas…')).toBeInTheDocument()
        expect(screen.getByText('Cargando el mapa…')).toBeInTheDocument()
        expect(screen.queryByText(/líneas de la red tienen/)).not.toBeInTheDocument()
        // While the status is not known, the summary says what is being waited for.
        expect(screen.getByText('Comprobando el estado de las líneas…')).toBeInTheDocument()
    })

    it('if the list of maps fails, only that area fails and it can be retried', async () => {
        const events = userEvent.setup()
        loaded(undefined, [], 'No se pudo cargar')

        render(<Home />)

        expect(screen.getByText('No se pudo cargar')).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Estado de la red', level: 1 })).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalledOnce()
    })

    it('if the chosen map fails, shows the error of that area with the header and the selector', async () => {
        const events = userEvent.setup()
        loaded([metro, buses], [], '', { detail: { error: 'Sin conexión' } })

        render(<Home />)
        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(screen.getByText('Sin conexión')).toBeInTheDocument()
        expect(screen.getByRole('combobox', { name: 'Mapa' })).toBeInTheDocument()
    })

    it('with the map but without incidences it draws the diagram in gray and claims nothing about the status', () => {
        resource.mockImplementation(((key: string) => {
            if (key === 'map-summaries') return { data: [withoutLines(metro)], error: '', loading: false, reload }
            if (key.startsWith('incidences:')) return { data: undefined, error: '', loading: true, reload }

            return { data: key === `map:${metro.id}` ? metro : undefined, error: '', loading: false, reload }
        }) as typeof useResource)

        const { container } = render(<Home />)

        expect(screen.getByRole('img', { name: /Todavía se está cargando el estado de las líneas/ })).toBeInTheDocument()
        expect(screen.getByText('Cargando el estado de las líneas…')).toBeInTheDocument()
        expect(screen.queryByRole('article')).not.toBeInTheDocument()
        expect(screen.queryByText(/Ninguna incidencia vigente/)).not.toBeInTheDocument()
        expect(container.querySelectorAll('[class*="casing"]')).toHaveLength(0)
        expect(container.querySelector('[class*="mark"]')).toBeNull()
    })

    it('if the status of the lines fails, offers to retry in the panels and keeps the diagram', async () => {
        const events = userEvent.setup()

        resource.mockImplementation(((key: string) => {
            if (key === 'map-summaries') return { data: [withoutLines(metro)], error: '', loading: false, reload }
            if (key.startsWith('incidences:')) return { data: undefined, error: 'Sin respuesta', loading: false, reload }

            return { data: key === `map:${metro.id}` ? metro : undefined, error: '', loading: false, reload }
        }) as typeof useResource)

        render(<Home />)

        expect(screen.getByText('Sin respuesta')).toBeInTheDocument()
        expect(screen.getByRole('img', { name: /Todavía se está cargando/ })).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalledOnce()
    })

    it('when the incidences arrive, the diagram is colored and the marks appear without waiting for the drawing', () => {
        let incidences: Incidence[] | undefined

        resource.mockImplementation(((key: string) => {
            if (key === 'map-summaries') return { data: [withoutLines(metro)], error: '', loading: false, reload }
            if (key.startsWith('incidences:')) return { data: incidences, error: '', loading: !incidences, reload }

            return { data: key === `map:${metro.id}` ? metro : undefined, error: '', loading: false, reload }
        }) as typeof useResource)

        const { container, rerender } = render(<Home />)

        expect(container.querySelector('svg[role="img"]')?.getAttribute('class')).not.toMatch(/late/)

        incidences = [delay]
        rerender(<Home />)

        expect(screen.getByRole('img', { name: /Con incidencia: L6/ })).toBeInTheDocument()
        expect(container.querySelector('svg[role="img"]')?.getAttribute('class')).toMatch(/late/)
        expect(screen.getByRole('article', { name: 'Moderada. Aviso 01. Línea L6' })).toBeInTheDocument()
    })

    it('shows the empty state when there are no maps', () => {
        loaded([], [])

        render(<Home />)

        expect(screen.getByRole('heading', { name: 'Todavía no hay redes' })).toBeInTheDocument()
    })
})

describe('parts of the diagram', () => {
    it.each<MarkKind>(['OK', ...severityOrder])('draws the mark of %s', kind => {
        const { container } = render(<SeverityMark kind={kind} size={20} />)
        const svg = container.querySelector('svg')

        expect(svg).toHaveAttribute('aria-hidden', 'true')
        expect(svg).toHaveAttribute('width', '20')
        expect(svg?.querySelectorAll('path, circle').length).toBeGreaterThan(0)
    })

    it('repeats the plate of each line at both ends of the track, without labels to clip', () => {
        const long = line(1, '101', 'L1', 'Línea 1: Estación de Chamartín-Clara Campoamor - Aeropuerto Adolfo Suárez')
        const circular = line(2, '102', 'L2', 'Circular')
        const statuses = lineStatuses({ ...metro, lines: [long, circular] }, [], NOW)

        const { container } = render(<NetworkDiagram name="Metro" statuses={statuses} mine={new Set()} />)
        const labels = [...container.querySelectorAll('text')].map(text => text.textContent)

        expect(labels).toEqual(['L1', 'L1', 'L2', 'L2'])
    })

    it('covers the whole track of the affected line with the severity', () => {
        const { container } = render(
            <NetworkDiagram name="Metro" statuses={lineStatuses(metro, [delay], NOW)} mine={new Set()} />,
        )
        const casing = container.querySelector('path[class*="casing"]')

        expect(casing?.getAttribute('d')).toMatch(/^M84 /)
        expect(casing?.getAttribute('d')).toMatch(/L516 /)
    })

    it('summarizes in the diagram which lines have incidences', () => {
        render(<NetworkDiagram name="Metro" statuses={lineStatuses(metro, [delay], NOW)} mine={new Set()} />)

        expect(screen.getByRole('img', { name: /3 líneas de Metro\. Con incidencia: L6 \(moderada\)/ })).toBeInTheDocument()
    })

    it('a network with one line is told in singular', () => {
        render(<NetworkDiagram name="Metro" statuses={lineStatuses({ ...metro, lines: metro.lines.slice(0, 1) }, [], NOW)} mine={new Set()} />)

        expect(screen.getByRole('img', { name: /^Esquema de 1 línea de Metro\./ })).toBeInTheDocument()
    })

    it('says in the diagram when no line has incidences', () => {
        render(<NetworkDiagram name="Metro" statuses={lineStatuses(metro, [], NOW)} mine={new Set()} />)

        expect(screen.getByRole('img', { name: /Ninguna línea tiene incidencias vigentes/ })).toBeInTheDocument()
    })

    it('draws the lines of the user thick and dims the rest', () => {
        const statuses = lineStatuses(metro, [], NOW)
        const { container } = render(<NetworkDiagram name="Metro" statuses={statuses} mine={new Set([6])} />)
        const widths = [...container.querySelectorAll('path[stroke-width]')].map(path => path.getAttribute('stroke-width'))

        expect(widths).toEqual(['6', '14', '6'])
    })

    it('shows the panel of a compact line without a link even if it has an incidence', () => {
        const [status] = lineStatuses({ ...metro, lines: [metro.lines[1]] }, [delay], NOW)

        render(<LinePanel status={status} compact />)

        expect(screen.getByRole('article', { name: 'Línea L6' })).toBeInTheDocument()
    })
})

describe('names in incidences', () => {
    it('shows in the table the name of the network and of the lines', async () => {
        const { IncidenceTable } = await import('../../src/pages/incidences/IncidenceTable')

        render(
            <IncidenceTable
                rows={[delay]}
                total={1}
                filteredCount={1}
                page={0}
                lastPage={0}
                onPageChange={() => {}}
                maps={[metro]}
            />,
        )

        expect(screen.getByText('Metro')).toBeInTheDocument()
        expect(screen.getByText('Línea L6')).toBeInTheDocument()
    })
})

describe('the table of incidences', () => {
    it('says since when and until when, and does not repeat the lines that the provider counts', async () => {
        const { IncidenceTable } = await import('../../src/pages/incidences/IncidenceTable')
        const counted = { ...delay, description: { ...delay.description, name: 'Obras: Marianistas. Afectadas 3 líneas de EMT.' } }

        render(<IncidenceTable title="Listado" rows={[counted]} total={1} filteredCount={1} onMore={() => {}} maps={[metro]} />)

        expect(screen.getAllByRole('columnheader').map(header => header.textContent))
            .toEqual(['Incidencia', 'Red afectada', 'Gravedad', 'Desde', 'Hasta'])
        expect(screen.getByRole('link', { name: 'Obras: Marianistas' })).toBeInTheDocument()
    })
})

describe('incidence detail with catalogue', () => {
    it('shows the affected network with the name of the map and the plates of the lines', async () => {
        const { IncidencePage } = await import('../../src/pages/incidences/IncidencePage')

        resource.mockImplementation(((key: string) => ({
            data: key.startsWith('network') ? [metro] : delay,
            error: '',
            loading: false,
            reload,
        })) as typeof useResource)

        render(<IncidencePage id={delay.id} />)

        expect(screen.getByText('Metro')).toBeInTheDocument()
        expect(screen.getByText('L6')).toBeInTheDocument()
    })
})

describe('incidence that affects many lines', () => {
    const externalIds = Array.from({ length: 30 }, (_, index) => String(index + 1))
    const network = map('22222222-2222-4222-8222-222222222203', 'EMT Madrid', '3', externalIds.map(id => line(Number(id), id, id, `Línea ${id}`)))

    async function detailOf(count: number) {
        const { IncidencePage } = await import('../../src/pages/incidences/IncidencePage')
        const item = incidence('00000000-0000-4000-8000-000000000a09', externalIds.slice(0, count), 'MODERATE', 'PT2H', '3')
        resource.mockImplementation(((key: string) => ({
            data: key.startsWith('network') ? [network] : item,
            error: '',
            loading: false,
            reload,
        })) as typeof useResource)

        render(<IncidencePage id={item.id} />)
        return screen.getByRole('list', { name: 'Líneas afectadas' })
    }

    it('shows the first ones in the detail and the rest on request', async () => {
        const user = userEvent.setup()
        const lines = await detailOf(30)

        expect(within(lines).getAllByRole('listitem')).toHaveLength(24)

        const toggle = screen.getByRole('button', { name: 'Ver las 30 líneas' })
        expect(toggle).toHaveAttribute('aria-expanded', 'false')
        await user.click(toggle)
        expect(within(lines).getAllByRole('listitem')).toHaveLength(30)

        await user.click(screen.getByRole('button', { name: 'Ver menos líneas' }))
        expect(within(lines).getAllByRole('listitem')).toHaveLength(24)
    })

    it('shows them all, without a button, when they fit', async () => {
        const lines = await detailOf(24)

        expect(within(lines).getAllByRole('listitem')).toHaveLength(24)
        expect(screen.queryByRole('button', { name: /líneas/ })).not.toBeInTheDocument()
    })

    it('summarises them in the table', async () => {
        const { IncidenceTable } = await import('../../src/pages/incidences/IncidenceTable')
        const item = incidence('00000000-0000-4000-8000-000000000a09', externalIds, 'MODERATE', 'PT2H', '3')

        render(<IncidenceTable title="Listado" rows={[item]} total={1} filteredCount={1} page={0} lastPage={0} onPageChange={() => {}} maps={[network]} />)

        expect(screen.getByText('Líneas 1, 2, 3, 4, 5, 6, 7, 8 y 22 más')).toBeInTheDocument()
    })
})

describe('a line with several incidences', () => {
    const lift = { ...incidence('00000000-0000-4000-8000-000000000c01', ['106', '101'], 'LOW'), description: { name: 'Ascensor averiado', summary: 'Resumen' } }

    it('the summary and the title count all of them, although only the worst one of each line has a panel', () => {
        loaded([metro], [delay, lift])
        render(<Home />)

        expect(screen.getByText('2 incidencias afectan a 2 líneas de la red.')).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Incidencias vigentes (2)' })).toBeInTheDocument()
        expect(screen.getByText('Y 1 incidencia más')).toBeInTheDocument()
    })

    it('the summary of a single line says how many it has', () => {
        loaded([metro], [delay, { ...lift, affectedNetwork: { ...lift.affectedNetwork, lineExternalIds: ['106'] } }])
        render(<Home />)

        expect(screen.getByText('1 línea de la red tiene 2 incidencias vigentes.')).toBeInTheDocument()
    })

    it('in my lines the others are also in its panel', () => {
        signIn([subscription])
        loaded([metro], [delay, lift])
        render(<Home />)

        const mine = screen.getByRole('article', { name: 'Línea L6' })

        expect(within(mine).getByRole('heading', { name: /Moderada/ })).toBeInTheDocument()
        expect(within(mine).getByText('Y 1 incidencia más')).toBeInTheDocument()
        expect(within(mine).getByRole('link', { name: 'Baja. Ascensor averiado', hidden: true })).toBeInTheDocument()
    })
})

describe('list of current incidences', () => {
    const active = incidence('00000000-0000-4000-8000-000000000b01', ['106'], 'HIGH')
    const old: Incidence = {
        ...incidence('00000000-0000-4000-8000-000000000b02', ['101'], 'LOW', 'PT1H'),
        occurrence: { timestamp: '2026-10-01T09:00:00Z', duration: 'PT1H' },
    }

    async function listPage() {
        const { IncidenceList } = await import('../../src/pages/incidences/IncidenceList')

        provide({
            network: [metro],
            'map-summaries': [withoutLines(metro)],
            [`map:${metro.id}`]: metro,
        })
        vi.mocked(useIncidences).mockImplementation(scope => incidenceStream({ rows: scope.current ? [active] : [active, old] }) as ReturnType<typeof useIncidences>)

        return IncidenceList
    }

    it('starts with the current incidences and lets the history be seen', async () => {
        const events = userEvent.setup()
        const IncidenceList = await listPage()

        render(<IncidenceList />)

        expect(screen.getByRole('heading', { name: 'Incidencias vigentes' })).toBeInTheDocument()
        expect(screen.getByText('1 vigente')).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Ver el historial' }))

        expect(screen.getByRole('heading', { name: 'Historial de incidencias' })).toBeInTheDocument()
        expect(screen.getByText('2 de 2 incidencias')).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Ver solo las vigentes' })).toBeInTheDocument()
    })

    it('says which network filters the list, with names, so that an empty result does not look like a failure', async () => {
        const events = userEvent.setup()
        const IncidenceList = await listPage()

        render(<IncidenceList />)

        expect(screen.queryByText(/Solo se muestran las incidencias de/)).not.toBeInTheDocument()

        await events.click(screen.getByText('Filtros'))
        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.click(screen.getByRole('option', { name: /Metro/ }))
        await events.click(screen.getByLabelText(/L1/))
        await events.click(screen.getByLabelText(/L6/))

        expect(screen.getByText('Solo se muestran las incidencias de Metro, líneas L1, L6.')).toBeInTheDocument()
    })

    it('filters by map and by line with names, without external identifiers', async () => {
        const events = userEvent.setup()
        const IncidenceList = await listPage()

        render(<IncidenceList />)
        await events.click(screen.getByText('Filtros'))

        expect(screen.queryByLabelText('ID externo del mapa')).not.toBeInTheDocument()

        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.click(screen.getByRole('option', { name: /Metro/ }))

        expect(screen.getByRole('combobox', { name: 'Mapa' })).toHaveValue('Metro')

        await events.click(within(screen.getByRole('group', { name: 'Líneas de Metro' })).getByLabelText(/L1/))

        expect(screen.getByLabelText(/L1/)).toBeChecked()
        expect(screen.getByText('0 vigentes')).toBeInTheDocument()

        await events.click(screen.getByLabelText(/L1/))

        expect(screen.getByLabelText(/L1/)).not.toBeChecked()
        expect(screen.getByText('1 vigente')).toBeInTheDocument()

        await events.clear(screen.getByRole('combobox', { name: 'Mapa' }))

        expect(screen.queryByRole('group', { name: 'Líneas de Metro' })).not.toBeInTheDocument()
    })
})

describe('verdict of the detail', () => {
    async function detail(item: Incidence) {
        const { IncidencePage } = await import('../../src/pages/incidences/IncidencePage')

        resource.mockImplementation(((key: string) => ({
            data: key.startsWith('network') ? [metro] : item,
            error: '',
            loading: false,
            reload,
        })) as typeof useResource)

        render(<IncidencePage id={item.id} />)
    }

    it('has the severity, the name, the end time and the lines in a panel', async () => {
        await detail(delay)

        const panel = screen.getByRole('region', { name: 'Veredicto' })

        expect(within(panel).getByRole('heading', { name: /Moderada. Aviso 01/ })).toBeInTheDocument()
        expect(within(panel).getByText(/^Hasta /)).toBeInTheDocument()
        expect(within(panel).getByText('L6')).toBeInTheDocument()
    })

    it('gives the tab the lines and the name of the incidence', async () => {
        await detail(delay)

        expect(document.title).toBe('L6: Aviso 01 · TrainFyre')
    })

    it('does not repeat the lines that the provider counts, neither in the title nor in the tab', async () => {
        await detail({ ...delay, description: { ...delay.description, name: 'Obras: Marianistas. Afectadas 3 líneas de EMT.' } })

        expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(/^Moderada\. Obras: Marianistas$/)
        expect(document.title).toBe('L6: Obras: Marianistas · TrainFyre')
    })

    it('promises no end time in an instant notice and hides the identifier from whoever does not administer', async () => {
        await detail(notice)

        expect(screen.queryByText(/^Hasta /)).not.toBeInTheDocument()
        expect(screen.queryByText(/Identificador/)).not.toBeInTheDocument()
    })
})

describe('detail for administration', () => {
    it('offers the actions and the identifier only to an administrator', async () => {
        const { IncidencePage } = await import('../../src/pages/incidences/IncidencePage')

        publishSession({
            id: '00000000-0000-4000-8000-000000000001',
            token: 'token',
            deadline: Date.now() + 60_000,
            user: { email: 'admin@trainfyre.test', roles: ['ADMIN'], alertSubscriptions: [] },
        })
        resource.mockImplementation(((key: string) => ({
            data: key.startsWith('network') ? [metro] : delay,
            error: '',
            loading: false,
            reload,
        })) as typeof useResource)

        render(<IncidencePage id={delay.id} />)

        expect(screen.getByRole('link', { name: 'Editar' })).toHaveAttribute('href', `/incidencias/${delay.id}/editar`)
        expect(screen.getByRole('button', { name: 'Eliminar' })).toBeInTheDocument()
        expect(screen.getByText(delay.id)).toBeInTheDocument()
    })
})

describe('keyboard skip to the lines without incidences', () => {
    it('with several notices it offers to skip to the lines that run well and focuses their summary', async () => {
        loaded([metro], [delay, notice])

        render(<Home />)
        await userEvent.click(screen.getByRole('link', { name: 'Saltar a las líneas sin incidencias' }))

        expect(screen.getByText('1 línea sin incidencias')).toHaveFocus()
    })

    it('with a single notice the skip is not needed', () => {
        loaded([metro], [delay])

        render(<Home />)

        expect(screen.queryByRole('link', { name: 'Saltar a las líneas sin incidencias' })).not.toBeInTheDocument()
    })
})

describe('blocks of incidences by severity', () => {
    it('puts each severity in its block, the most serious one open and the others folded', () => {
        loaded([metro], [delay, notice])

        render(<Home />)

        const moderate = screen.getByText('Moderada (1)').closest('details')
        const informational = screen.getByText('Informativa (1)').closest('details')

        expect(moderate).toHaveAttribute('open')
        expect(informational).not.toHaveAttribute('open')
        expect(screen.getByRole('heading', { name: 'Incidencias vigentes (2)' })).toBeInTheDocument()
    })

    it('counts the notices and the lines when a notice touches several', () => {
        const wide = incidence('00000000-0000-4000-8000-000000000a09', ['101', '106'], 'MODERATE')

        loaded([metro], [wide])

        render(<Home />)

        expect(screen.getByText('1 incidencia afecta a 2 líneas de la red.')).toBeInTheDocument()
    })
})

describe('many lines without incidences', () => {
    const many = map('22222222-2222-4222-8222-222222222203', 'Autobuses grandes', '3', Array.from({ length: 40 }, (_, index) => (
        line(100 + index, `3${index}`, `B${index + 1}`, `Línea B${index + 1}: A - B`)
    )))
    const aviso = incidence('00000000-0000-4000-8000-000000000b01', ['30'], 'MODERATE', 'PT2H', '3')

    async function openQuiet() {
        loaded([many], [aviso])
        render(<Home />)
        await userEvent.click(screen.getByText('39 líneas sin incidencias'))
    }

    it('shows the first thirty and offers to see them all', async () => {
        await openQuiet()

        const quiet = document.getElementById('lineas-tranquilas') as HTMLElement

        expect(within(quiet).getAllByRole('article')).toHaveLength(30)

        await userEvent.click(screen.getByRole('button', { name: 'Ver las 39 líneas' }))

        expect(within(quiet).getAllByRole('article')).toHaveLength(39)
        expect(screen.queryByRole('button', { name: 'Ver las 39 líneas' })).not.toBeInTheDocument()
    })

    it('searches by code among all of them, including the ones outside the limit', async () => {
        await openQuiet()

        await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar una línea por su código' }), 'B40')

        expect(screen.getByRole('article', { name: 'Línea B40' })).toBeInTheDocument()
        expect(screen.queryByRole('article', { name: 'Línea B2' })).not.toBeInTheDocument()

        await userEvent.clear(screen.getByRole('searchbox'))
        await userEvent.type(screen.getByRole('searchbox'), 'zzz')

        expect(screen.getByText('Ninguna línea con ese código.')).toBeInTheDocument()
    })

    it('with few lines there is no search or limit', async () => {
        loaded([metro], [delay, notice])
        render(<Home />)

        expect(screen.queryByRole('searchbox')).not.toBeInTheDocument()
    })
})

describe('legend of the marks', () => {
    it('names only the severities that there are now on the map', () => {
        loaded([metro], [delay, notice])

        render(<Home />)

        const legend = screen.getByRole('list', { name: 'Qué significa cada marca' })

        expect(within(legend).getAllByRole('listitem').map(item => item.textContent)).toEqual(['Moderada', 'Informativa'])
    })

    it('there is no legend if there are no incidences', () => {
        loaded([metro], [])

        render(<Home />)

        expect(screen.queryByRole('list', { name: 'Qué significa cada marca' })).not.toBeInTheDocument()
    })
})
