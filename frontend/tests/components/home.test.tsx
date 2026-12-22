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
vi.mock('../../src/hooks/useIncidences', () => ({ useIncidences: vi.fn() }))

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
        if (key === 'incidences') return { data: incidences, error: '', loading: false, reload }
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

describe('pantalla de estado de la red', () => {
    it('muestra a un visitante las líneas con incidencia y le invita a crear una cuenta', () => {
        loaded([metro, buses], [delay, notice])

        render(<Home />)

        expect(screen.getByRole('heading', { name: 'Estado de la red', level: 1 })).toBeInTheDocument()
        expect(screen.getByText('2 líneas de la red tienen una incidencia vigente.')).toBeInTheDocument()
        const invite = screen.getByRole('region', { name: 'Sigue tus líneas' })

        expect(within(invite).getByRole('link', { name: 'Crear cuenta' })).toHaveAttribute('href', '/registro')
        expect(within(invite).getByRole('link', { name: 'Ya tengo cuenta' })).toHaveAttribute('href', '/acceso')
        expect(screen.queryByRole('heading', { name: 'Mis líneas' })).not.toBeInTheDocument()
    })

    it('escribe el veredicto de cada incidencia con palabras, con sus líneas, y enlaza a ella', () => {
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

    it('pone primero la incidencia más grave y deja las líneas sin incidencia en filas compactas', () => {
        loaded([metro], [delay, notice])

        render(<Home />)

        const names = screen.getAllByRole('article').map(article => article.getAttribute('aria-label'))

        expect(names).toEqual(['Moderada. Aviso 01. Línea L6', 'Informativa. Aviso 02. Línea L3', 'Línea L1'])
    })

    it('separa las líneas del usuario y resume su estado', () => {
        signIn([subscription])
        loaded([metro, buses], [delay, notice])

        render(<Home />)

        expect(screen.getByRole('heading', { name: 'Tus líneas hoy', level: 1 })).toBeInTheDocument()
        expect(screen.getByText('1 línea de tus líneas tiene una incidencia vigente.')).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Mis líneas' })).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: /^Otras incidencias/ })).toBeInTheDocument()
        expect(screen.queryByRole('region', { name: 'Sigue tus líneas' })).not.toBeInTheDocument()
    })

    it('dice que va todo bien cuando las líneas del usuario no tienen incidencias', () => {
        signIn([{ ...subscription, lines: [1] }])
        loaded([metro], [delay])

        render(<Home />)

        expect(screen.getByText('Ninguna incidencia vigente en tus líneas.')).toBeInTheDocument()
    })

    it('invita a un usuario sin suscripciones a crear una alerta y le dice que le avisaremos por correo', () => {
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

    it('abre el primer mapa, permite buscar otro y recuerda la elección', async () => {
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

    it('abre el último mapa elegido y vuelve al primero si ya no existe', () => {
        loaded([metro, buses], [])
        localStorage.setItem('trainfyre.map', buses.id)

        const { unmount } = render(<Home />)

        expect(screen.getByRole('combobox', { name: 'Mapa' })).toHaveValue('Autobuses')
        unmount()

        localStorage.setItem('trainfyre.map', 'desaparecido')
        render(<Home />)

        expect(screen.getByRole('combobox', { name: 'Mapa' })).toHaveValue('Metro')
    })

    it('abre el mapa recordado aunque no esté entre las primeras páginas del listado', () => {
        localStorage.setItem('trainfyre.map', buses.id)
        resource.mockImplementation(((key: string) => ({
            data: {
                'map-summaries': [withoutLines(metro)],
                incidences: [],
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

    it('espera al mapa recordado antes de elegir otro', () => {
        localStorage.setItem('trainfyre.map', buses.id)
        const table: Record<string, unknown> = { 'map-summaries': [withoutLines(metro)], incidences: [] }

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

    it('no ofrece buscar red cuando solo hay una', () => {
        loaded([metro], [])

        render(<Home />)

        expect(screen.queryByRole('combobox')).not.toBeInTheDocument()
    })

    it('mantiene la cabecera mientras cargan las líneas del mapa', () => {
        loaded([metro, buses], [], '', { detail: { loading: true } })

        render(<Home />)

        expect(screen.getByRole('heading', { name: 'Estado de la red', level: 1 })).toBeInTheDocument()
        expect(screen.getByText('Cargando las líneas…')).toBeInTheDocument()
    })

    it('muestra el error del mapa y permite reintentar sin perder la cabecera', async () => {
        const events = userEvent.setup()
        loaded([metro, buses], [], '', { detail: { error: 'Sin conexión' } })

        render(<Home />)

        expect(screen.getByText('Sin conexión')).toBeInTheDocument()
        expect(screen.getByRole('combobox', { name: 'Mapa' })).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalledOnce()
    })

    describe('de cuándo es lo que se ve', () => {
        function withFreshness(extra: { refreshing?: boolean, refreshError?: string }, minutesAgo = 4) {
            const updatedAt = new Date(Date.now() - minutesAgo * 60_000)

            resource.mockImplementation(((key: string) => {
                if (key === 'map-summaries') return { data: [withoutLines(metro)], error: '', loading: false, reload }
                if (key === 'incidences') return { data: [], error: '', loading: false, reload, updatedAt, ...extra }

                return { data: key === `map:${metro.id}` ? metro : undefined, error: '', loading: false, reload }
            }) as typeof useResource)
        }

        it('dice la hora real de los datos y cuánto hace, no la del pulsar de «Actualizar»', () => {
            withFreshness({})

            render(<Home />)

            expect(screen.getByText(/^Datos de las \d\d:\d\d \(hace 4 min\)$/)).toBeInTheDocument()
        })

        it('no afirma ninguna hora mientras no ha llegado nada', () => {
            loaded([metro], undefined)

            render(<Home />)

            expect(screen.queryByText(/^Datos de las/)).not.toBeInTheDocument()
        })

        it('avisa de que se está actualizando mientras se sigue viendo lo anterior', () => {
            withFreshness({ refreshing: true })

            render(<Home />)

            expect(screen.getByText(/· Actualizando…$/)).toBeInTheDocument()
        })

        it('si falla la actualización lo dice con la hora de lo que se ve y deja reintentar', async () => {
            const events = userEvent.setup()
            withFreshness({ refreshError: 'sin red' }, 12)

            render(<Home />)

            expect(screen.getByRole('alert')).toHaveTextContent(/No se pudo actualizar\. Lo que ves es de las \d\d:\d\d \(hace 12 min\)\./)

            await events.click(screen.getByRole('button', { name: 'Reintentar' }))

            expect(reload).toHaveBeenCalled()
        })
    })

    it('recarga los datos al actualizar', async () => {
        const events = userEvent.setup()
        loaded([metro], [])

        render(<Home />)
        await events.click(screen.getByRole('button', { name: 'Actualizar' }))

        expect(reload).toHaveBeenCalledTimes(3)
    })

    it('mantiene la cabecera y avisa de la carga en cada zona mientras no llega nada', () => {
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

    it('si falla el listado de mapas, solo falla esa zona y se puede reintentar', async () => {
        const events = userEvent.setup()
        loaded(undefined, [], 'No se pudo cargar')

        render(<Home />)

        expect(screen.getByText('No se pudo cargar')).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Estado de la red', level: 1 })).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalledOnce()
    })

    it('si falla el mapa elegido, muestra el error de esa zona con la cabecera y el selector', async () => {
        const events = userEvent.setup()
        loaded([metro, buses], [], '', { detail: { error: 'Sin conexión' } })

        render(<Home />)
        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(screen.getByText('Sin conexión')).toBeInTheDocument()
        expect(screen.getByRole('combobox', { name: 'Mapa' })).toBeInTheDocument()
    })

    it('con el mapa pero sin incidencias dibuja el esquema en gris y no afirma nada del estado', () => {
        resource.mockImplementation(((key: string) => {
            if (key === 'map-summaries') return { data: [withoutLines(metro)], error: '', loading: false, reload }
            if (key === 'incidences') return { data: undefined, error: '', loading: true, reload }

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

    it('si falla el estado de las líneas, ofrece reintentar en los paneles y conserva el esquema', async () => {
        const events = userEvent.setup()

        resource.mockImplementation(((key: string) => {
            if (key === 'map-summaries') return { data: [withoutLines(metro)], error: '', loading: false, reload }
            if (key === 'incidences') return { data: undefined, error: 'Sin respuesta', loading: false, reload }

            return { data: key === `map:${metro.id}` ? metro : undefined, error: '', loading: false, reload }
        }) as typeof useResource)

        render(<Home />)

        expect(screen.getByText('Sin respuesta')).toBeInTheDocument()
        expect(screen.getByRole('img', { name: /Todavía se está cargando/ })).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalledOnce()
    })

    it('cuando llegan las incidencias, el esquema se colorea y las marcas salen sin esperar al trazo', () => {
        let incidences: Incidence[] | undefined

        resource.mockImplementation(((key: string) => {
            if (key === 'map-summaries') return { data: [withoutLines(metro)], error: '', loading: false, reload }
            if (key === 'incidences') return { data: incidences, error: '', loading: !incidences, reload }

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

    it('muestra el estado vacío cuando no hay mapas', () => {
        loaded([], [])

        render(<Home />)

        expect(screen.getByRole('heading', { name: 'Todavía no hay redes' })).toBeInTheDocument()
    })
})

describe('piezas del esquema', () => {
    it.each<MarkKind>(['OK', ...severityOrder])('dibuja la marca de %s', kind => {
        const { container } = render(<SeverityMark kind={kind} size={20} />)
        const svg = container.querySelector('svg')

        expect(svg).toHaveAttribute('aria-hidden', 'true')
        expect(svg).toHaveAttribute('width', '20')
        expect(svg?.querySelectorAll('path, circle').length).toBeGreaterThan(0)
    })

    it('repite la placa de cada línea en los dos extremos del carril, sin rótulos que recortar', () => {
        const long = line(1, '101', 'L1', 'Línea 1: Estación de Chamartín-Clara Campoamor - Aeropuerto Adolfo Suárez')
        const circular = line(2, '102', 'L2', 'Circular')
        const statuses = lineStatuses({ ...metro, lines: [long, circular] }, [], NOW)

        const { container } = render(<NetworkDiagram name="Metro" statuses={statuses} mine={new Set()} />)
        const labels = [...container.querySelectorAll('text')].map(text => text.textContent)

        expect(labels).toEqual(['L1', 'L1', 'L2', 'L2'])
    })

    it('cubre con la gravedad todo el carril de la línea afectada', () => {
        const { container } = render(
            <NetworkDiagram name="Metro" statuses={lineStatuses(metro, [delay], NOW)} mine={new Set()} />,
        )
        const casing = container.querySelector('path[class*="casing"]')

        expect(casing?.getAttribute('d')).toMatch(/^M84 /)
        expect(casing?.getAttribute('d')).toMatch(/L516 /)
    })

    it('resume en el esquema qué líneas tienen incidencia', () => {
        render(<NetworkDiagram name="Metro" statuses={lineStatuses(metro, [delay], NOW)} mine={new Set()} />)

        expect(screen.getByRole('img', { name: /3 líneas de Metro\. Con incidencia: L6 \(moderada\)/ })).toBeInTheDocument()
    })

    it('indica en el esquema cuando ninguna línea tiene incidencias', () => {
        render(<NetworkDiagram name="Metro" statuses={lineStatuses(metro, [], NOW)} mine={new Set()} />)

        expect(screen.getByRole('img', { name: /Ninguna línea tiene incidencias vigentes/ })).toBeInTheDocument()
    })

    it('dibuja en grueso las líneas del usuario y atenúa el resto', () => {
        const statuses = lineStatuses(metro, [], NOW)
        const { container } = render(<NetworkDiagram name="Metro" statuses={statuses} mine={new Set([6])} />)
        const widths = [...container.querySelectorAll('path[stroke-width]')].map(path => path.getAttribute('stroke-width'))

        expect(widths).toEqual(['6', '14', '6'])
    })

    it('muestra el panel de una línea compacta sin enlace aunque tenga incidencia', () => {
        const [status] = lineStatuses({ ...metro, lines: [metro.lines[1]] }, [delay], NOW)

        render(<LinePanel status={status} compact />)

        expect(screen.getByRole('article', { name: 'Línea L6' })).toBeInTheDocument()
    })
})

describe('nombres en incidencias', () => {
    it('muestra en la tabla el nombre de la red y de las líneas', async () => {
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
        expect(screen.getByText('Líneas L6')).toBeInTheDocument()
    })
})

describe('detalle de incidencia con catálogo', () => {
    it('muestra la red afectada con el nombre del mapa y las placas de las líneas', async () => {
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

describe('lista de incidencias vigentes', () => {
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
        vi.mocked(useIncidences).mockReturnValue(incidenceStream({ rows: [active, old] }))

        return IncidenceList
    }

    it('empieza por las incidencias vigentes y permite ver el historial', async () => {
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

    it('dice qué red filtra el listado, con nombres, para que un resultado vacío no parezca un fallo', async () => {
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

    it('filtra por mapa y por línea con nombres, sin identificadores externos', async () => {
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

describe('veredicto del detalle', () => {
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

    it('lleva la gravedad, el nombre, la hora de fin y las líneas en un panel', async () => {
        await detail(delay)

        const panel = screen.getByRole('region', { name: 'Veredicto' })

        expect(within(panel).getByRole('heading', { name: /Moderada. Aviso 01/ })).toBeInTheDocument()
        expect(within(panel).getByText(/^Hasta /)).toBeInTheDocument()
        expect(within(panel).getByText('L6')).toBeInTheDocument()
    })

    it('no promete hora de fin en un aviso instantáneo y oculta el identificador a quien no administra', async () => {
        await detail(notice)

        expect(screen.queryByText(/^Hasta /)).not.toBeInTheDocument()
        expect(screen.queryByText(/Identificador/)).not.toBeInTheDocument()
    })
})

describe('detalle para administración', () => {
    it('ofrece las acciones y el identificador solo a un administrador', async () => {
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

describe('salto del teclado a las líneas sin incidencias', () => {
    it('con varios avisos ofrece saltar a las líneas que van bien y lleva el foco a su resumen', async () => {
        loaded([metro], [delay, notice])

        render(<Home />)
        await userEvent.click(screen.getByRole('link', { name: 'Saltar a las líneas sin incidencias' }))

        expect(screen.getByText('1 línea sin incidencias')).toHaveFocus()
    })

    it('con un solo aviso no hace falta el salto', () => {
        loaded([metro], [delay])

        render(<Home />)

        expect(screen.queryByRole('link', { name: 'Saltar a las líneas sin incidencias' })).not.toBeInTheDocument()
    })
})

describe('bloques de incidencias por gravedad', () => {
    it('pone cada gravedad en su bloque, la más grave abierta y las demás plegadas', () => {
        loaded([metro], [delay, notice])

        render(<Home />)

        const moderate = screen.getByText('Moderada (1)').closest('details')
        const informational = screen.getByText('Informativa (1)').closest('details')

        expect(moderate).toHaveAttribute('open')
        expect(informational).not.toHaveAttribute('open')
        expect(screen.getByRole('heading', { name: 'Incidencias vigentes (2)' })).toBeInTheDocument()
    })

    it('cuenta los avisos y las líneas cuando un aviso toca a varias', () => {
        const wide = incidence('00000000-0000-4000-8000-000000000a09', ['101', '106'], 'MODERATE')

        loaded([metro], [wide])

        render(<Home />)

        expect(screen.getByText('1 incidencia afecta a 2 líneas de la red.')).toBeInTheDocument()
    })
})

describe('muchas líneas sin incidencias', () => {
    const many = map('22222222-2222-4222-8222-222222222203', 'Autobuses grandes', '3', Array.from({ length: 40 }, (_, index) => (
        line(100 + index, `3${index}`, `B${index + 1}`, `Línea B${index + 1}: A - B`)
    )))
    const aviso = incidence('00000000-0000-4000-8000-000000000b01', ['30'], 'MODERATE', 'PT2H', '3')

    async function openQuiet() {
        loaded([many], [aviso])
        render(<Home />)
        await userEvent.click(screen.getByText('39 líneas sin incidencias'))
    }

    it('enseña las primeras treinta y ofrece ver todas', async () => {
        await openQuiet()

        const quiet = document.getElementById('lineas-tranquilas') as HTMLElement

        expect(within(quiet).getAllByRole('article')).toHaveLength(30)

        await userEvent.click(screen.getByRole('button', { name: 'Ver las 39 líneas' }))

        expect(within(quiet).getAllByRole('article')).toHaveLength(39)
        expect(screen.queryByRole('button', { name: 'Ver las 39 líneas' })).not.toBeInTheDocument()
    })

    it('busca por código entre todas, también las que estaban fuera del tope', async () => {
        await openQuiet()

        await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar una línea por su código' }), 'B40')

        expect(screen.getByRole('article', { name: 'Línea B40' })).toBeInTheDocument()
        expect(screen.queryByRole('article', { name: 'Línea B2' })).not.toBeInTheDocument()

        await userEvent.clear(screen.getByRole('searchbox'))
        await userEvent.type(screen.getByRole('searchbox'), 'zzz')

        expect(screen.getByText('Ninguna línea con ese código.')).toBeInTheDocument()
    })

    it('con pocas líneas no hay buscador ni tope', async () => {
        loaded([metro], [delay, notice])
        render(<Home />)

        expect(screen.queryByRole('searchbox')).not.toBeInTheDocument()
    })
})

describe('leyenda de las marcas', () => {
    it('nombra solo las gravedades que hay ahora en el mapa', () => {
        loaded([metro], [delay, notice])

        render(<Home />)

        const legend = screen.getByRole('list', { name: 'Qué significa cada marca' })

        expect(within(legend).getAllByRole('listitem').map(item => item.textContent)).toEqual(['Moderada', 'Informativa'])
    })

    it('no hay leyenda si no hay incidencias', () => {
        loaded([metro], [])

        render(<Home />)

        expect(screen.queryByRole('list', { name: 'Qué significa cada marca' })).not.toBeInTheDocument()
    })
})
