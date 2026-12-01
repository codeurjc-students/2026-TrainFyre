// @vitest-environment jsdom
import { cleanup, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { logout } from '../../src/api'
import { publishSession } from '../../src/api/session'
import { LinePanel } from '../../src/components/network/LinePanel'
import { NetworkDiagram } from '../../src/components/network/NetworkDiagram'
import { SeverityMark } from '../../src/components/network/SeverityMark'
import { useResource } from '../../src/hooks/useResource'
import { Home } from '../../src/pages/Home'
import { lineStatuses, severityOrder } from '../../src/model'
import { render } from './render'

import type { MarkKind } from '../../src/components/network/SeverityMark'
import type { Incidence, NetworkLine, Severity, Subscription, TransportMap } from '../../src/model'

vi.mock('../../src/hooks/useResource', () => ({ useResource: vi.fn() }))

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
    startTime: '2099-11-03T07:00:00+01:00',
    endTime: '2099-11-03T09:00:00+01:00',
    daysOfTheWeek: ['MONDAY'],
    expiration: '2099-12-03T10:00:00Z',
}

function loaded(maps: TransportMap[] | undefined, incidences: Incidence[] | undefined, error = '') {
    resource.mockImplementation(((key: string) => ({
        data: key === 'network' ? maps : incidences,
        error: key === 'network' ? error : '',
        loading: false,
        reload,
    })) as typeof useResource)
}

function signIn(subscriptions: Subscription[]) {
    publishSession({
        id: '00000000-0000-4000-8000-000000000001',
        token: 'token',
        deadline: Date.now() + 60_000,
        user: { username: 'pablo', roles: ['USER'], alertSubscriptions: subscriptions },
    })
}

beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(NOW)
})

afterEach(() => {
    cleanup()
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
        expect(screen.getByText('2 líneas de la red tienen incidencias vigentes.')).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Crea una cuenta' })).toHaveAttribute('href', '/registro')
        expect(screen.getByRole('link', { name: 'accede' })).toHaveAttribute('href', '/acceso')
        expect(screen.queryByRole('heading', { name: 'Mis líneas' })).not.toBeInTheDocument()
    })

    it('escribe el veredicto de cada línea con palabras y enlaza a su incidencia', () => {
        loaded([metro], [delay, notice])

        render(<Home />)

        const l6 = screen.getByRole('article', { name: 'Línea L6' })

        expect(within(l6).getByText(/Moderada\./)).toBeInTheDocument()
        expect(within(l6).getByText(/Aviso 01/)).toBeInTheDocument()
        expect(within(l6).getByText(/Hasta las/)).toBeInTheDocument()
        expect(within(l6).getByRole('link', { name: /Ver incidencia/ }))
            .toHaveAttribute('href', `/incidencias/${delay.id}`)

        const l3 = screen.getByRole('article', { name: 'Línea L3' })

        expect(within(l3).getByText(/Informativa\./)).toBeInTheDocument()
        expect(within(l3).queryByText(/hasta las/)).not.toBeInTheDocument()
        expect(within(screen.getByRole('article', { name: 'Línea L1' })).getByText('Sin incidencias')).toBeInTheDocument()
    })

    it('pone primero la línea más grave y deja el resto en filas compactas', () => {
        loaded([metro], [delay, notice])

        render(<Home />)

        const names = screen.getAllByRole('article').map(article => article.getAttribute('aria-label'))

        expect(names).toEqual(['Línea L6', 'Línea L3', 'Línea L1'])
    })

    it('separa las líneas del usuario y resume su estado', () => {
        signIn([subscription])
        loaded([metro, buses], [delay, notice])

        render(<Home />)

        expect(screen.getByRole('heading', { name: 'Tus líneas hoy', level: 1 })).toBeInTheDocument()
        expect(screen.getByText('1 línea de tus líneas tiene una incidencia vigente.')).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Mis líneas' })).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Otras líneas con incidencias' })).toBeInTheDocument()
        expect(screen.queryByRole('link', { name: 'Crea una cuenta' })).not.toBeInTheDocument()
    })

    it('dice que va todo bien cuando las líneas del usuario no tienen incidencias', () => {
        signIn([{ ...subscription, lines: [1] }])
        loaded([metro], [delay])

        render(<Home />)

        expect(screen.getByText('Ninguna incidencia vigente en tus líneas.')).toBeInTheDocument()
    })

    it('invita a un usuario sin suscripciones a crear una alerta y no promete el correo', () => {
        signIn([])
        loaded([metro], [])

        render(<Home />)

        expect(screen.getByRole('link', { name: 'tu cuenta' })).toHaveAttribute('href', '/cuenta')
        expect(screen.getByText(/aún no está activo/)).toBeInTheDocument()
    })

    it('abre por defecto la red con líneas del usuario y permite cambiar de red', async () => {
        const events = userEvent.setup()
        signIn([{ ...subscription, lines: [9] }])
        loaded([metro, buses], [])

        render(<Home />)

        expect(screen.getByRole('button', { name: 'Autobuses' })).toHaveAttribute('aria-pressed', 'true')
        expect(screen.getByRole('article', { name: 'Línea 27' })).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Metro' }))

        expect(screen.getByRole('button', { name: 'Metro' })).toHaveAttribute('aria-pressed', 'true')
        expect(screen.getByRole('article', { name: 'Línea L1' })).toBeInTheDocument()
        expect(screen.queryByRole('article', { name: 'Línea 27' })).not.toBeInTheDocument()
    })

    it('no ofrece cambiar de red cuando solo hay una', () => {
        loaded([metro], [])

        render(<Home />)

        expect(screen.queryByRole('group', { name: 'Red' })).not.toBeInTheDocument()
    })

    it('recarga los datos al actualizar', async () => {
        const events = userEvent.setup()
        loaded([metro], [])

        render(<Home />)
        await events.click(screen.getByRole('button', { name: 'Actualizar' }))

        expect(reload).toHaveBeenCalledTimes(2)
    })

    it('muestra el estado de carga', () => {
        resource.mockReturnValue({ data: undefined, error: '', loading: true, reload })

        render(<Home />)

        expect(screen.getByText('Cargando la red…')).toBeInTheDocument()
    })

    it('muestra el error y permite reintentar', async () => {
        const events = userEvent.setup()
        loaded(undefined, [], 'No se pudo cargar')

        render(<Home />)

        expect(screen.getByText('No se pudo cargar')).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalledTimes(2)
    })

    it.each([
        ['sin mapas', [] as TransportMap[], [] as Incidence[]],
        ['sin listado de incidencias', [metro], undefined],
    ])('muestra el estado vacío %s', (_name, maps, incidences) => {
        loaded(maps, incidences)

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
            data: key === 'network' ? [metro] : delay,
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

        resource.mockImplementation(((key: string) => ({
            data: key === 'network' ? [metro] : [active, old],
            error: '',
            loading: false,
            reload,
        })) as typeof useResource)

        return IncidenceList
    }

    it('empieza por las incidencias vigentes y permite ver el historial', async () => {
        const events = userEvent.setup()
        const IncidenceList = await listPage()

        render(<IncidenceList />)

        expect(screen.getByRole('heading', { name: 'Incidencias vigentes' })).toBeInTheDocument()
        expect(screen.getByText('1 de 2 incidencias')).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Ver el historial' }))

        expect(screen.getByRole('heading', { name: 'Historial de incidencias' })).toBeInTheDocument()
        expect(screen.getByText('2 de 2 incidencias')).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Ver solo las vigentes' })).toBeInTheDocument()
    })

    it('muestra los filtros por identificador externo solo a los administradores', async () => {
        const IncidenceList = await listPage()

        render(<IncidenceList />)

        expect(screen.queryByLabelText('ID externo del mapa')).not.toBeInTheDocument()

        cleanup()
        signIn([])
        publishSession({
            id: '00000000-0000-4000-8000-000000000001',
            token: 'token',
            deadline: Date.now() + 60_000,
            user: { username: 'admin', roles: ['ADMIN'], alertSubscriptions: [] },
        })
        render(<IncidenceList />)

        expect(screen.getByLabelText('ID externo del mapa')).toBeInTheDocument()
        expect(screen.getByLabelText('ID externo de línea')).toBeInTheDocument()
    })
})

describe('veredicto del detalle', () => {
    async function detail(item: Incidence) {
        const { IncidencePage } = await import('../../src/pages/incidences/IncidencePage')

        resource.mockImplementation(((key: string) => ({
            data: key === 'network' ? [metro] : item,
            error: '',
            loading: false,
            reload,
        })) as typeof useResource)

        render(<IncidencePage id={item.id} />)
    }

    it('lleva la gravedad, el nombre, la hora de fin y las líneas en un panel', async () => {
        await detail(delay)

        const panel = screen.getByRole('region', { name: 'Veredicto' })

        expect(within(panel).getByText('Moderada')).toBeInTheDocument()
        expect(within(panel).getByRole('heading', { name: 'Aviso 01' })).toBeInTheDocument()
        expect(within(panel).getByText(/Hasta las/)).toBeInTheDocument()
        expect(within(panel).getByText('L6')).toBeInTheDocument()
    })

    it('no promete hora de fin en un aviso instantáneo y oculta el identificador a quien no administra', async () => {
        await detail(notice)

        expect(screen.queryByText(/Hasta las/)).not.toBeInTheDocument()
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
            user: { username: 'admin', roles: ['ADMIN'], alertSubscriptions: [] },
        })
        resource.mockImplementation(((key: string) => ({
            data: key === 'network' ? [metro] : delay,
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
