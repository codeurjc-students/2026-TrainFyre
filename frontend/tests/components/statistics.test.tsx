// @vitest-environment jsdom
import { cleanup, fireEvent, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { Breakdown } from '../../src/components/statistics/Breakdown'
import { ColumnChart } from '../../src/components/statistics/ColumnChart'
import { LineRanking, RANKING_LIMIT } from '../../src/components/statistics/LineRanking'
import { useResource } from '../../src/hooks/useResource'
import { Statistics } from '../../src/pages/Statistics'
import { render } from './render'

import type { NetworkLine, Statistic, StatisticMetrics, TransportMap } from '../../src/model'

vi.mock('../../src/hooks/useResource', () => ({ useResource: vi.fn() }))

const resource = vi.mocked(useResource)

const MAP_ID = '00000000-0000-4000-8000-000000000001'

function line(id: number, shortName: string): NetworkLine {
    return { id, externalId: `10${id}`, shortName, longName: `Línea ${id}: Norte - Sur`, type: 'METRO', color: '004B8D', textColor: 'FFFFFF' }
}

const LINES = [line(1, 'L1'), line(2, 'L2'), line(3, 'L3')]
const OTHER_ID = '00000000-0000-4000-8000-000000000002'
const MAP: TransportMap = {
    id: MAP_ID, provider: 'seed', externalId: '1', name: 'Metro de Madrid', timezone: 'Europe/Madrid',
    country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z', lines: LINES,
}

const OTHER: TransportMap = { ...MAP, id: OTHER_ID, name: 'Cercanías Madrid', externalId: '2', lines: [line(9, 'C9')] }

function metrics(overrides: Partial<StatisticMetrics> = {}): StatisticMetrics {
    return {
        incidenceCount: 5,
        countBySeverity: { CRITICAL: 0, HIGH: 2, MODERATE: 3, LOW: 0, INFORMATIONAL: 0 },
        countByCause: {
            WEATHER: 0, MAINTENANCE: 1, STRIKE: 0, TECHNICAL_PROBLEM: 4,
            MEDICAL_EMERGENCY: 0, POLICE_ACTION: 0, HOLIDAY: 0, OTHER: 0,
        },
        countByStartHour: Array.from({ length: 24 }, (_, hour) => (hour === 8 ? 3 : 0)),
        countByWeekday: [2, 0, 0, 0, 3, 0, 0],
        lastingIncidenceCount: 5,
        totalSeconds: 7200,
        longestSeconds: 3600,
        affectedSeconds: 5400,
        ...overrides,
    }
}

function statistic(overrides: Partial<Statistic> = {}, over: Partial<StatisticMetrics> = {}): Statistic {
    return {
        mapId: MAP_ID, lineId: null, granularity: 'MONTH', periodStart: '2026-02-01', periodEnd: '2026-02-28',
        metrics: metrics(over), ...overrides,
    }
}

interface Data {
    readonly current?: Statistic | null
    readonly previous?: Statistic | null
    readonly lines?: Statistic[]
    readonly error?: string
    readonly loading?: boolean
    readonly previousLoading?: boolean
    readonly maps?: TransportMap[]
    readonly noDetail?: boolean
    readonly catalogError?: string
    readonly series?: { readonly error?: string, readonly loading?: boolean }
    readonly ranking?: { readonly error?: string, readonly loading?: boolean }
}

function provide({ current = statistic(), previous = statistic({ periodStart: '2026-01-01' }, { incidenceCount: 3, affectedSeconds: 9000 }), lines = [], error = '', loading = false, previousLoading = false, maps = [MAP, OTHER], noDetail = false, catalogError = '', series = {}, ranking = {} }: Data = {}) {
    const reload = vi.fn()

    resource.mockImplementation(((key: string) => {
        const base = { error: '', loading: false, reload }

        if (key === 'map-summaries') return { ...base, data: maps, error: catalogError }
        if (key.startsWith('map:')) {
            const found = key === `map:${OTHER_ID}` ? OTHER : MAP

            return { ...base, data: noDetail ? undefined : found }
        }
        if (key.startsWith('line-statistics:')) return { ...base, data: lines, error: ranking.error ?? '', loading: ranking.loading ?? false }
        if (key.startsWith('statistic-series:')) {
            const start = key.split(':').slice(-2)[0]

            return { ...base, data: [{ start: '2026-01-01', statistic: previous }, { start, statistic: current }], error: series.error ?? '', loading: series.loading ?? false }
        }
        if (key.startsWith('statistic:none')) return { ...base, data: undefined }

        const [, , , granularity, start] = key.split(':')

        if (start === '2026-01-01') return { ...base, data: previous, loading: previousLoading }

        return { ...base, data: current && { ...current, granularity, periodStart: start }, error, loading }
    }) as typeof useResource)

    return reload
}

beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date(2026, 2, 23, 12))
})

afterEach(() => {
    vi.unstubAllGlobals()
    cleanup()
    resource.mockReset()
    vi.useRealTimers()
})

/** Simula una pantalla estrecha: solo se cumplen las consultas de medios que se dan. */
function viewport(...matching: string[]) {
    vi.stubGlobal('matchMedia', (query: string) => ({ matches: matching.includes(query), media: query, addEventListener: vi.fn(), removeEventListener: vi.fn() }))
}

const NARROW = '(max-width: 40rem)'
const TINY = '(max-width: 22rem)'

function sentence(start: string) {
    return screen.getByText((_, element) => element?.tagName === 'P' && Boolean(element.textContent?.startsWith(start)))
}

describe('Página de estadísticas', () => {
    it('empieza por el último mes cerrado y dice cómo fue en una frase', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByRole('heading', { level: 1, name: 'Estadísticas' })).toBeInTheDocument()
        expect(sentence('En febrero de 2026, Metro de Madrid sumó 5 incidencias').textContent)
            .toBe('En febrero de 2026, Metro de Madrid sumó 5 incidencias, con 1 h 30 min de servicio afectado; ninguna pasó de 1 h en un día.')
    })

    it('avisa de que una incidencia de varios días cuenta cada día, salvo en un día', async () => {
        provide()
        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText('Una incidencia que dura varios días se cuenta en cada uno de ellos.')).toBeInTheDocument()
    })

    it('dice que no hubo incidencias cuando el periodo está limpio', () => {
        provide({ current: statistic({}, { incidenceCount: 0, affectedSeconds: 0, longestSeconds: 0, totalSeconds: 0, lastingIncidenceCount: 0, countBySeverity: { CRITICAL: 0, HIGH: 0, MODERATE: 0, LOW: 0, INFORMATIONAL: 0 } }) })

        render(<Statistics />, { route: '/estadisticas' })

        expect(sentence('En febrero de 2026, Metro de Madrid no tuvo incidencias.')).toBeInTheDocument()
        expect(screen.getAllByText('No hubo incidencias.').length).toBeGreaterThan(0)
    })

    it('compara con el periodo anterior con palabras, nunca solo con un signo', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText('Menos tiempo afectado que enero de 2026')).toBeInTheDocument()
        expect(screen.getByText('2 más que enero de 2026')).toBeInTheDocument()
        expect(screen.getByText('1 h menos que enero de 2026')).toBeInTheDocument()
    })

    it('no compara mientras el periodo anterior sigue cargando', () => {
        provide({ previousLoading: true })

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText('Febrero de 2026')).toBeInTheDocument()
        expect(screen.queryByText(/que enero de 2026|Sin estadísticas de enero/)).not.toBeInTheDocument()
    })

    it.each([
        ['la evolución', { series: { error: 'Falló la evolución.' } }, 'Falló la evolución.'],
        ['el ranking', { ranking: { error: 'Falló el ranking.' } }, 'Falló el ranking.'],
    ])('ofrece reintentar %s sin perder el resto', (name, data, message) => {
        provide(data)

        render(<Statistics />, { route: name === 'la evolución' ? '/estadisticas?vista=evolucion' : '/estadisticas?vista=lineas' })

        expect(screen.getByText(message)).toBeInTheDocument()
        expect(screen.getByText(/Metro de Madrid sumó/)).toBeInTheDocument()
    })

    it.each([
        ['la evolución', { series: { loading: true } }],
        ['el ranking', { ranking: { loading: true } }],
    ])('anuncia la carga de %s sin perder el resto', (name, data) => {
        provide(data)

        render(<Statistics />, { route: name === 'la evolución' ? '/estadisticas?vista=evolucion' : '/estadisticas?vista=lineas' })

        expect(screen.getByText('Cargando las estadísticas…')).toBeInTheDocument()
        expect(screen.getByText(/Metro de Madrid sumó/)).toBeInTheDocument()
    })

    it('pide menos periodos de evolución en una pantalla estrecha', async () => {
        viewport(NARROW)
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })

        await user.click(screen.getByRole('button', { name: /¿Cómo ha ido hasta ahora\?/ }))

        const keys = resource.mock.calls.map(([key]) => key).filter(key => key.startsWith('statistic-series:'))
        expect(keys.length).toBeGreaterThan(0)
        expect(keys.every(key => key.endsWith(':6'))).toBe(true)
    })

    it('pide aún menos periodos a 320 px para que cada columna siga midiendo 44 px', async () => {
        viewport(NARROW, TINY)
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })

        await user.click(screen.getByRole('button', { name: /¿Cómo ha ido hasta ahora\?/ }))

        const keys = resource.mock.calls.map(([key]) => key).filter(key => key.startsWith('statistic-series:'))
        expect(keys.length).toBeGreaterThan(0)
        expect(keys.every(key => key.endsWith(':5'))).toBe(true)
    })

    it('dice que todavía no hay mapas cuando el catálogo está vacío', () => {
        provide({ maps: [] })

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText('Todavía no hay mapas')).toBeInTheDocument()
    })

    it('deja que los controles cuenten el error del catálogo en lugar de decir que no hay mapas', () => {
        provide({ maps: [], catalogError: 'No se pudieron cargar los mapas.' })

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText('No se pudieron cargar los mapas.')).toBeInTheDocument()
        expect(screen.queryByText('Todavía no hay mapas')).not.toBeInTheDocument()
    })

    it('habla del mapa sin nombre mientras no llegan sus líneas', () => {
        provide({ noDetail: true })

        render(<Statistics />, { route: '/estadisticas' })

        expect(sentence('En febrero de 2026, el mapa sumó')).toBeInTheDocument()
    })

    it('nombra con su artículo el día con el que compara', () => {
        provide({ current: statistic({ granularity: 'DAY', periodStart: '2026-01-02' }), previous: statistic({ granularity: 'DAY', periodStart: '2026-01-01' }, { incidenceCount: 3, affectedSeconds: 9000 }) })

        render(<Statistics />, { route: '/estadisticas?periodo=dia&fecha=2026-01-02' })

        expect(screen.getByText('Menos tiempo afectado que el 1 de enero de 2026')).toBeInTheDocument()
    })

    it('dice que no hay con qué comparar si el periodo anterior no tiene estadísticas', () => {
        provide({ previous: null })

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText('Sin estadísticas de enero de 2026 para comparar.')).toBeInTheDocument()
    })

    it('muestra la gravedad con su palabra y las causas con su número', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas' })

        const severity = screen.getByRole('list', { name: 'Incidencias por gravedad' })
        expect(within(severity).getByText('Alta')).toBeInTheDocument()
        expect(within(severity).getByText('Moderada')).toBeInTheDocument()
        expect(within(severity).queryByText('Crítica')).not.toBeInTheDocument()
        const causes = screen.getByRole('list', { name: 'Incidencias por causa' })
        expect(within(causes).getByText('Problema técnico')).toBeInTheDocument()
        expect(within(causes).getByText('4')).toBeInTheDocument()
    })

    it('da cada columna de las horas y de los días de la semana a los lectores de pantalla', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText('08:00: 3')).toBeInTheDocument()
        expect(screen.getByText('Lunes: 2')).toBeInTheDocument()
        expect(screen.getByText('Viernes: 3')).toBeInTheDocument()
    })

    it('anda de periodo en periodo y no deja pasar a uno que no ha terminado', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByRole('button', { name: 'Periodo siguiente' })).toBeDisabled()
        expect(screen.getByText('febrero de 2026', { selector: 'output' })).toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Periodo anterior' }))

        expect(screen.getByText('enero de 2026', { selector: 'output' })).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Periodo siguiente' })).toBeEnabled()
    })

    it('al cambiar el tamaño del periodo se queda en la misma fecha', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })

        await user.click(screen.getByRole('radio', { name: 'Semana' }))

        expect(screen.getByText('semana del 26 de enero al 1 de febrero de 2026', { selector: 'output' })).toBeInTheDocument()

        await user.click(screen.getByRole('radio', { name: 'Día' }))

        expect(screen.getByText('26 de enero de 2026', { selector: 'output' })).toBeInTheDocument()
        expect(screen.queryByText('Una incidencia que dura varios días se cuenta en cada uno de ellos.')).not.toBeInTheDocument()
    })

    it('al cambiar el tamaño salta al último periodo terminado si el de esa fecha no ha terminado', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=dia&fecha=2026-03-23' })

        await user.click(screen.getByRole('radio', { name: 'Semana' }))

        expect(screen.getByText('semana del 16 al 22 de marzo de 2026', { selector: 'output' })).toBeInTheDocument()
    })

    it('lee el periodo de la dirección y rechaza lo que no entiende', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?periodo=anio&fecha=2025-06-18' })

        expect(screen.getByText('2025', { selector: 'output' })).toBeInTheDocument()
    })

    it('ignora una fecha o un tamaño que no son válidos', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?periodo=decada&fecha=ayer' })

        expect(screen.getByText('febrero de 2026', { selector: 'output' })).toBeInTheDocument()
    })

    it('abre un periodo de la evolución al elegirlo', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?vista=evolucion' })

        const evolution = screen.getByRole('list', { name: 'Incidencias por periodo' })
        await user.click(within(evolution).getByRole('button', { name: /enero de 2026: 3/ }))

        expect(screen.getByText('enero de 2026', { selector: 'output' })).toBeInTheDocument()
    })

    it('mide la evolución en tiempo afectado si se pide', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?vista=evolucion' })

        await user.click(screen.getByRole('radio', { name: 'Tiempo afectado' }))

        expect(screen.getByRole('list', { name: 'Tiempo afectado por periodo' })).toBeInTheDocument()
        expect(screen.getByText('enero de 2026: 2 h 30 min')).toBeInTheDocument()
    })

    it('en una pantalla muy estrecha escribe sobre las columnas de tiempo solo las cifras cortas de la más alta y la elegida', async () => {
        viewport(NARROW, TINY)
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })
        await user.click(screen.getByRole('button', { name: /¿Cómo ha ido hasta ahora\?/ }))

        await user.click(screen.getByRole('radio', { name: 'Tiempo afectado', exact: true }))

        const written = [...screen.getByRole('list', { name: 'Tiempo afectado por periodo' }).querySelectorAll('[class*="value"]')].map(element => element.textContent).filter(Boolean)
        expect(written).toEqual(['2,5 h', '1,5 h'])
    })

    it('explica la columna discontinua solo cuando hay alguna', () => {
        provide({ previous: null })
        const { unmount } = render(<Statistics />, { route: '/estadisticas?vista=evolucion' })

        expect(screen.getByText(/Una columna discontinua es un periodo sin estadísticas/)).toBeInTheDocument()

        unmount()
        provide()
        render(<Statistics />, { route: '/estadisticas?vista=evolucion' })

        expect(screen.getByText(/Elige un periodo para verlo/)).toBeInTheDocument()
        expect(screen.queryByText(/Una columna discontinua es un periodo sin estadísticas/)).not.toBeInTheDocument()
    })

    it('marca como sin datos el periodo que no tiene estadística', () => {
        provide({ previous: null })

        render(<Statistics />, { route: '/estadisticas?vista=evolucion' })

        expect(screen.getByText('enero de 2026: sin datos')).toBeInTheDocument()
    })

    it('ofrece el último periodo terminado cuando se mira uno que no ha terminado', async () => {
        provide({ current: null })
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes&fecha=2026-03-10' })

        expect(screen.getByText('Este periodo aún no ha terminado: sus estadísticas se calculan cuando acaba.')).toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Ver el último periodo terminado' }))

        expect(screen.getByText('febrero de 2026', { selector: 'output' })).toBeInTheDocument()
    })

    it('explica que un periodo cerrado sin estadísticas puede ser de antes de recoger datos', () => {
        provide({ current: null })

        render(<Statistics />, { route: '/estadisticas?periodo=mes&fecha=2025-01-10' })

        expect(screen.getByText(/aún no estuviera recogiendo datos/)).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: 'Ver el último periodo terminado' })).not.toBeInTheDocument()
    })

    it('ofrece reintentar cuando la estadística no carga', async () => {
        const reload = provide({ error: 'No se pudo cargar.' })
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText('No se pudo cargar.')).toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalled()
    })

    it('anuncia la carga mientras llega la estadística', () => {
        provide({ loading: true })

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText('Cargando las estadísticas…')).toBeInTheDocument()
    })

    it('enseña las líneas con más problemas y abre una al elegirla', async () => {
        provide({
            lines: [
                statistic({ lineId: 1 }, { incidenceCount: 1, affectedSeconds: 600 }),
                statistic({ lineId: 2 }, { incidenceCount: 4, affectedSeconds: 7200 }),
                statistic({ lineId: 3 }, { incidenceCount: 0, affectedSeconds: 0 }),
            ],
        })
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?vista=lineas' })

        const rows = within(screen.getByRole('list', { name: /Líneas ordenadas por/ })).getAllByRole('listitem')
        expect(rows).toHaveLength(2)
        expect(within(rows[0]).getByText('L2')).toBeInTheDocument()
        expect(screen.getByText('Otra línea no tuvo incidencias.')).toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Ver las estadísticas de la línea L2' }))

        expect(sentence('En febrero de 2026, la línea L2 sumó').textContent).toContain('la línea L2')
        expect(screen.queryByRole('list', { name: /Líneas ordenadas por/ })).not.toBeInTheDocument()
    })

    it('reparte el detalle, la evolución y las líneas en pestañas y empieza por el detalle', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })

        const tabs = screen.getAllByRole('tab')
        expect(tabs.map(tab => tab.textContent)).toEqual(['Cuándo y por qué', 'Evolución', 'Líneas'])
        expect(screen.getByRole('tab', { name: 'Cuándo y por qué' })).toHaveAttribute('aria-selected', 'true')
        expect(screen.getByRole('heading', { name: 'Gravedad y causa' })).toBeInTheDocument()
        expect(screen.queryByRole('list', { name: 'Incidencias por periodo' })).not.toBeInTheDocument()

        await user.click(screen.getByRole('tab', { name: 'Evolución' }))

        expect(screen.getByRole('tabpanel')).toHaveAccessibleName('Evolución')
        expect(screen.getByRole('list', { name: 'Incidencias por periodo' })).toBeInTheDocument()
        expect(screen.queryByRole('heading', { name: 'Gravedad y causa' })).not.toBeInTheDocument()
    })

    it('mueve las pestañas con las flechas, inicio y fin, y solo la elegida entra con el tabulador', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })

        screen.getByRole('tab', { name: 'Cuándo y por qué' }).focus()
        expect(screen.getByRole('tab', { name: 'Evolución' })).toHaveAttribute('tabindex', '-1')

        await user.keyboard('{ArrowRight}')
        expect(screen.getByRole('tab', { name: 'Evolución' })).toHaveFocus()
        expect(screen.getByRole('tab', { name: 'Evolución' })).toHaveAttribute('aria-selected', 'true')

        await user.keyboard('{End}')
        expect(screen.getByRole('tab', { name: 'Líneas' })).toHaveFocus()

        await user.keyboard('{ArrowRight}')
        expect(screen.getByRole('tab', { name: 'Cuándo y por qué' })).toHaveFocus()

        await user.keyboard('{ArrowLeft}')
        expect(screen.getByRole('tab', { name: 'Líneas' })).toHaveFocus()

        await user.keyboard('{Home}{a}')
        expect(screen.getByRole('tab', { name: 'Cuándo y por qué' })).toHaveFocus()
    })

    it('no ofrece la pestaña de líneas cuando ya se mira una línea y vuelve al detalle si la vista no existe', () => {
        provide()

        render(<Statistics />, { route: `/estadisticas?mapa=${MAP_ID}&linea=2&vista=lineas` })

        expect(screen.queryByRole('tab', { name: 'Líneas' })).not.toBeInTheDocument()
        expect(screen.getByRole('tab', { name: 'Cuándo y por qué' })).toHaveAttribute('aria-selected', 'true')
    })

    it('ignora una vista que no existe', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?vista=otra' })

        expect(screen.getByRole('tab', { name: 'Cuándo y por qué' })).toHaveAttribute('aria-selected', 'true')
    })

    it('dice en qué franja del día empiezan más incidencias', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText(/Empiezan sobre todo por/).textContent).toBe('Empiezan sobre todo por la mañana (de 6 a 12 h): 3 de 3.')
    })

    it('no habla de franjas si no empezó ninguna incidencia', () => {
        provide({ current: statistic({}, { countByStartHour: Array.from({ length: 24 }, () => 0) }) })

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.queryByText(/Empiezan sobre todo/)).not.toBeInTheDocument()
    })

    it('salta al periodo que contiene la fecha elegida cuando se deja de teclear', async () => {
        provide()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        const picker = screen.getByLabelText('Ir a una fecha')
        expect(picker).toHaveAttribute('max', '2026-03-23')
        expect(picker).toHaveAttribute('min', '2000-01-01')
        expect(picker).toHaveValue('2026-02-01')

        fireEvent.change(picker, { target: { value: '2025-11-17' } })

        expect(await screen.findByText('noviembre de 2025', { selector: 'output' })).toBeInTheDocument()
    })

    it('deja una barra fija con lo que se mira y abre el resto de controles desde ella', async () => {
        viewport(NARROW)
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        const bar = screen.getByRole('button', { name: /Cambiar mapa, línea o periodo\. Ahora: Metro de Madrid, febrero de 2026/ })
        expect(bar).toHaveAttribute('aria-expanded', 'false')
        expect(screen.queryByLabelText('Ir a una fecha')).not.toBeInTheDocument()

        await user.click(bar)

        expect(bar).toHaveAttribute('aria-expanded', 'true')
        fireEvent.change(screen.getByLabelText('Ir a una fecha'), { target: { value: '2025-11-17' } })
        expect(await screen.findByText('noviembre de 2025', { selector: 'output' })).toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Ver las estadísticas' }))

        expect(bar).toHaveAttribute('aria-expanded', 'false')
    })

    it('pasa de periodo desde la barra fija y no deja ir a uno que no ha terminado', async () => {
        viewport(NARROW)
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        await user.click(screen.getByRole('button', { name: 'Periodo anterior' }))

        expect(screen.getByText('enero de 2026', { selector: 'output' })).toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Periodo siguiente' }))
        await user.click(screen.getByRole('button', { name: 'Periodo siguiente' }))

        expect(screen.getByRole('button', { name: 'Periodo siguiente' })).toBeDisabled()
    })

    it('la barra fija dice que está cargando mientras no llega el mapa', () => {
        viewport(NARROW)
        provide({ noDetail: true })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByRole('button', { name: /Ahora: Cargando…, febrero de 2026/ })).toBeInTheDocument()
    })

    it('en el móvil responde en dos cifras y guarda el resto tras «Más datos»', async () => {
        viewport(NARROW)
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText('Incidencias')).toBeInTheDocument()
        expect(screen.getByText('Tiempo afectado')).toBeInTheDocument()
        expect(screen.queryByText('Con duración conocida')).not.toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Más datos' }))

        expect(screen.getByText('Con duración conocida')).toBeInTheDocument()
        expect(screen.getByText('Máximo en un día')).toBeInTheDocument()
        expect(screen.getByText(/no tienen duración/)).toBeInTheDocument()
        expect(screen.getByText('Una incidencia que dura varios días se cuenta en cada uno de ellos.')).toBeInTheDocument()
    })

    it('en el móvil reparte el detalle en secciones con forma de pregunta y la de líneas va abierta en un mapa', async () => {
        viewport(NARROW)
        provide({ lines: [statistic({ lineId: 2 }, { incidenceCount: 4, affectedSeconds: 7200 })] })
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.queryByRole('tab')).not.toBeInTheDocument()
        expect(screen.getByRole('button', { name: /¿Qué líneas fallan más\?/ })).toHaveAttribute('aria-expanded', 'true')
        expect(screen.getByRole('list', { name: /Líneas ordenadas por/ })).toBeInTheDocument()

        const when = screen.getByRole('button', { name: /¿Cuándo empiezan\?/ })
        expect(when).toHaveAttribute('aria-expanded', 'false')
        expect(when).toHaveTextContent('Sobre todo por la mañana: 3 de 3')
        expect(screen.getByRole('button', { name: /¿Por qué ocurren\?/ })).toHaveTextContent('Problema técnico: 4 de 5')
        expect(screen.queryByRole('list', { name: 'Incidencias por hora de inicio' })).not.toBeInTheDocument()

        await user.click(when)

        expect(screen.getByRole('list', { name: 'Incidencias por hora de inicio' })).toBeInTheDocument()

        await user.click(when)

        expect(screen.queryByRole('list', { name: 'Incidencias por hora de inicio' })).not.toBeInTheDocument()
    })

    it('en el móvil, al llegar el mapa la sección de cuándo empiezan vuelve a cerrarse y se abre la de líneas', () => {
        viewport(NARROW)
        provide({ noDetail: true })
        const { rerender } = render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByRole('button', { name: /¿Cuándo empiezan?/ })).toHaveAttribute('aria-expanded', 'true')

        provide()
        rerender(<Statistics />)

        expect(screen.getByRole('button', { name: /¿Cuándo empiezan?/ })).toHaveAttribute('aria-expanded', 'false')
        expect(screen.getByRole('button', { name: /¿Qué líneas fallan más?/ })).toHaveAttribute('aria-expanded', 'true')
    })

    it('en el móvil, al mirar una línea abre «¿Cuándo empiezan?» y no ofrece el ranking', () => {
        viewport(NARROW)
        provide()

        render(<Statistics />, { route: `/estadisticas?mapa=${MAP_ID}&linea=2` })

        expect(screen.queryByRole('button', { name: /¿Qué líneas fallan más\?/ })).not.toBeInTheDocument()
        expect(screen.getByRole('button', { name: /¿Cuándo empiezan\?/ })).toHaveAttribute('aria-expanded', 'true')
    })

    it('en el móvil dice con todas las letras que no hubo incidencias en una sección', async () => {
        viewport(NARROW)
        provide({ current: statistic({}, { incidenceCount: 0, affectedSeconds: 0, longestSeconds: 0, totalSeconds: 0, lastingIncidenceCount: 0, countByStartHour: Array.from({ length: 24 }, () => 0), countBySeverity: { CRITICAL: 0, HIGH: 0, MODERATE: 0, LOW: 0, INFORMATIONAL: 0 }, countByCause: { WEATHER: 0, MAINTENANCE: 0, STRIKE: 0, TECHNICAL_PROBLEM: 0, MEDICAL_EMERGENCY: 0, POLICE_ACTION: 0, HOLIDAY: 0, OTHER: 0 } }) })

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByRole('button', { name: /¿Por qué ocurren\?/ })).toHaveTextContent('No hubo incidencias')
        expect(screen.getByRole('button', { name: /¿Cuándo empiezan\?/ })).toHaveTextContent('Ninguna empezó con duración')
    })

    it('enseña solo las filas que más valen y el resto a petición cuando hay tope', async () => {
        const user = userEvent.setup()
        render(<Breakdown label="Prueba" empty="Nada" limit={2} rows={[
            { key: 'a', label: 'A', value: 1 },
            { key: 'b', label: 'B', value: 5 },
            { key: 'c', label: 'C', value: 3 },
            { key: 'd', label: 'D', value: 0 },
        ]} />)

        expect(within(screen.getByRole('list', { name: 'Prueba' })).getAllByRole('listitem').map(item => item.textContent)).toEqual(['B5', 'C3'])

        await user.click(screen.getByRole('button', { name: 'Ver las 3' }))

        expect(within(screen.getByRole('list', { name: 'Prueba' })).getAllByRole('listitem')).toHaveLength(3)

        await user.click(screen.getByRole('button', { name: 'Ver menos' }))

        expect(within(screen.getByRole('list', { name: 'Prueba' })).getAllByRole('listitem')).toHaveLength(2)
    })

    it('no ofrece ver más cuando caben todas las filas', () => {
        render(<Breakdown label="Prueba" empty="Nada" limit={5} rows={[{ key: 'a', label: 'A', value: 1 }]} />)

        expect(screen.queryByRole('button')).not.toBeInTheDocument()
    })

    it('no pide el periodo de una fecha a medio teclear, anterior al límite ni futura', async () => {
        provide()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })
        const picker = screen.getByLabelText('Ir a una fecha')

        for (const value of ['0002-01-01', '2030-01-01']) fireEvent.change(picker, { target: { value } })
        await new Promise(resolve => setTimeout(resolve, 700))

        expect(screen.getByText('febrero de 2026', { selector: 'output' })).toBeInTheDocument()
    })

    it('da todos los valores de una gráfica en una tabla para quien no puede pasar el ratón', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?vista=evolucion' })

        await user.click(screen.getByText('Ver los valores'))

        const table = screen.getByRole('table', { name: 'Incidencias por periodo' })
        expect(within(table).getByRole('row', { name: 'enero de 2026 3' })).toBeInTheDocument()
    })

    it('ignora que se borre la fecha del selector', () => {
        provide()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        fireEvent.change(screen.getByLabelText('Ir a una fecha'), { target: { value: '' } })

        expect(screen.getByText('febrero de 2026', { selector: 'output' })).toBeInTheDocument()
    })

    it('reparte las incidencias por franja del día bajo la gráfica por horas', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas' })

        const bands = within(screen.getByRole('list', { name: 'Incidencias por franja del día' })).getAllByRole('listitem')
        expect(bands.map(band => band.textContent)).toEqual(['Madrugada 0–6 h0', 'Mañana 6–12 h3', 'Tarde 12–18 h0', 'Noche 18–24 h0'])
    })

    it('dibuja la media en la evolución y la explica', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?vista=evolucion' })

        expect(screen.getByText(/La línea discontinua es la media de estos periodos: 4./)).toBeInTheDocument()
    })

    it('no dibuja la media con un solo periodo con datos', () => {
        provide({ previous: null })

        render(<Statistics />, { route: '/estadisticas?vista=evolucion' })

        expect(screen.queryByText(/media de estos periodos/)).not.toBeInTheDocument()
    })

    it('dibuja una barra en cada columna a la altura de la media', () => {
        const { container } = render(<ColumnChart label="Prueba" reference={2} columns={[
            { key: 'a', label: 'a', short: 'a', value: 4 },
            { key: 'b', label: 'b', short: 'b', value: 1 },
        ]} format={String} />)

        const lines = [...container.querySelectorAll('[class*="reference"]')] as HTMLElement[]
        expect(lines.map(line => line.style.bottom)).toEqual(['50%', '50%'])
    })

    it('escribe el valor completo de cada columna en su globo', () => {
        render(<ColumnChart label="Prueba" columns={[
            { key: 'a', label: '00:00', short: '0', value: 1 },
            { key: 'b', label: '01:00', short: '', value: null },
            { key: 'c', label: '02:00', short: '2', value: 3 },
        ]} format={String} />)

        const items = within(screen.getByRole('list', { name: 'Prueba' })).getAllByRole('listitem')
        expect(items.map(item => item.getAttribute('data-tip'))).toEqual(['00:00: 1', '01:00: sin datos', '02:00: 3'])
    })

    it.each([
        ['en escritorio', []],
        ['en el móvil', [NARROW]],
    ])('al mirar una línea ofrece volver a todo el mapa %s', async (_name, queries) => {
        viewport(...queries)
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: `/estadisticas?mapa=${MAP_ID}&linea=2` })

        await user.click(screen.getByRole('button', { name: 'Ver todo el mapa' }))

        expect(screen.queryByRole('button', { name: 'Ver todo el mapa' })).not.toBeInTheDocument()
        expect(screen.getByText(/Metro de Madrid sumó/)).toBeInTheDocument()
    })

    it('no ofrece volver a todo el mapa cuando ya se mira el mapa', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.queryByRole('button', { name: 'Ver todo el mapa' })).not.toBeInTheDocument()
    })

    describe('cuando un toque cambia el resumen desde abajo', () => {
        const scroll = vi.fn()
        let rect: ReturnType<typeof vi.spyOn>

        function aboveTheScreen(top: number) {
            rect = vi.spyOn(Element.prototype, 'getBoundingClientRect').mockReturnValue({ top } as DOMRect)
        }

        beforeEach(() => {
            scroll.mockReset()
            Element.prototype.scrollIntoView = scroll
        })

        afterEach(() => {
            rect?.mockRestore()
            delete (Element.prototype as { scrollIntoView?: unknown }).scrollIntoView
        })

        it('lleva la vista al resumen al abrir una línea si el resumen queda por encima', async () => {
            viewport(NARROW)
            provide({ lines: [statistic({ lineId: 2 }, { incidenceCount: 4, affectedSeconds: 7200 })] })
            const user = userEvent.setup()
            render(<Statistics />, { route: '/estadisticas' })
            aboveTheScreen(-50)

            await user.click(screen.getByRole('button', { name: 'Ver las estadísticas de la línea L2' }))

            expect(scroll).toHaveBeenCalledWith({ block: 'start' })
        })

        it('lleva la vista al resumen al elegir un periodo de la evolución', async () => {
            provide()
            const user = userEvent.setup()
            render(<Statistics />, { route: '/estadisticas?vista=evolucion' })
            aboveTheScreen(-50)

            await user.click(within(screen.getByRole('list', { name: 'Incidencias por periodo' })).getByRole('button', { name: /enero de 2026: 3/ }))

            expect(scroll).toHaveBeenCalledWith({ block: 'start' })
        })

        it('en el móvil, elegir un periodo de la evolución lo abre y lleva la vista al resumen', async () => {
            viewport(NARROW)
            provide()
            const user = userEvent.setup()
            render(<Statistics />, { route: '/estadisticas' })
            await user.click(screen.getByRole('button', { name: /¿Cómo ha ido hasta ahora?/ }))
            aboveTheScreen(-50)

            await user.click(within(screen.getByRole('list', { name: 'Incidencias por periodo' })).getByRole('button', { name: /enero de 2026: 3/ }))

            expect(screen.getByText('enero de 2026', { selector: 'output' })).toBeInTheDocument()
            expect(scroll).toHaveBeenCalledWith({ block: 'start' })
        })

        it('no se mueve si el resumen ya se ve', async () => {
            provide()
            const user = userEvent.setup()
            render(<Statistics />, { route: '/estadisticas?vista=evolucion' })
            aboveTheScreen(0)

            await user.click(within(screen.getByRole('list', { name: 'Incidencias por periodo' })).getByRole('button', { name: /enero de 2026: 3/ }))

            expect(scroll).not.toHaveBeenCalled()
        })

        it('no se mueve por cambios que no piden verlo, como cambiar de pestaña', async () => {
            provide()
            const user = userEvent.setup()
            render(<Statistics />, { route: '/estadisticas' })
            aboveTheScreen(-50)

            await user.click(screen.getByRole('tab', { name: 'Evolución' }))

            expect(scroll).not.toHaveBeenCalled()
        })

        it('no falla en un navegador sin desplazamiento suave', async () => {
            delete (Element.prototype as { scrollIntoView?: unknown }).scrollIntoView
            provide()
            const user = userEvent.setup()
            render(<Statistics />, { route: '/estadisticas?vista=evolucion' })
            aboveTheScreen(-50)

            await user.click(within(screen.getByRole('list', { name: 'Incidencias por periodo' })).getByRole('button', { name: /enero de 2026: 3/ }))

            expect(screen.getByText('enero de 2026', { selector: 'output' })).toBeInTheDocument()
        })
    })

    it('titula como sin incidencias un periodo limpio y no compara', () => {
        provide({ current: statistic({}, { incidenceCount: 0, affectedSeconds: 0, longestSeconds: 0, totalSeconds: 0, lastingIncidenceCount: 0 }) })

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText('Sin incidencias')).toBeInTheDocument()
    })

    it('cambia de mapa y quita la línea que estaba elegida', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: `/estadisticas?mapa=${MAP_ID}&linea=2` })

        expect(sentence('En febrero de 2026, la línea L2')).toBeInTheDocument()
        expect(screen.queryByText(/cuenta una sola vez/)).not.toBeInTheDocument()

        await user.click(screen.getByRole('combobox', { name: /Mapa/ }))
        await user.click(await screen.findByRole('option', { name: /Cercanías Madrid/ }))

        expect(sentence('En febrero de 2026, Cercanías Madrid sumó')).toBeInTheDocument()
    })

    it('busca una línea por su código y la elige, y vaciar el campo vuelve a todo el mapa', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })
        const field = screen.getByRole('combobox', { name: 'Línea' })

        expect(field).toHaveAttribute('placeholder', 'Todo el mapa. Busca una línea por su código')

        await user.type(field, 'L3')
        await user.click(screen.getByRole('option', { name: /L3 · Norte - Sur/ }))

        expect(sentence('En febrero de 2026, la línea L3').textContent).toContain('L3')
        expect(screen.getByRole('combobox', { name: 'Línea' })).toHaveValue('L3 · Norte - Sur')

        await user.clear(screen.getByRole('combobox', { name: 'Línea' }))

        expect(sentence('En febrero de 2026, Metro de Madrid')).toBeInTheDocument()
    })

    it('dice en palabras de línea cuántas encuentra y cuándo no hay ninguna', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })
        const field = screen.getByRole('combobox', { name: 'Línea' })

        await user.type(field, 'L2')

        expect(screen.getByText('1 línea encontrada.')).toBeInTheDocument()

        await user.clear(field)
        await user.type(field, 'zzzz')

        expect(screen.getByText(/No encontramos ninguna línea con «zzzz»\. Prueba con su código/)).toBeInTheDocument()
    })

    it('ofrece todas las líneas al abrir la lista sin escribir', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })

        await user.click(screen.getByRole('combobox', { name: 'Línea' }))

        expect(screen.getAllByRole('option').map(option => option.textContent?.slice(0, 2))).toEqual(['L1', 'L2', 'L3'])
    })
})

describe('ColumnChart', () => {
    it('escribe a la vista el valor de la columna más alta y de la elegida, y a los lectores el de todas', () => {
        render(
            <ColumnChart
                label="Prueba"
                format={String}
                columns={[
                    { key: 'a', label: 'A', short: 'a', value: 1 },
                    { key: 'b', label: 'B', short: 'b', value: 5 },
                    { key: 'c', label: 'C', short: 'c', value: 2, selected: true },
                ]}
            />,
        )

        const items = within(screen.getByRole('list', { name: 'Prueba' })).getAllByRole('listitem')
        expect(items).toHaveLength(3)
        expect(items[0]).toHaveTextContent('A: 1')
        expect(items[1]).toHaveTextContent('5')
        expect(items[2]).toHaveTextContent('2')
        expect(screen.getByText('A: 1')).toBeInTheDocument()
    })

    it('no marca ninguna columna como la más alta si todas son cero', () => {
        render(<ColumnChart label="Vacía" format={String} columns={[{ key: 'a', label: 'A', short: '', value: 0 }]} />)

        expect(screen.getByText('A: 0')).toBeInTheDocument()
    })

    it('hace de cada columna un botón cuando se puede elegir', async () => {
        const onSelect = vi.fn()
        const user = userEvent.setup()
        render(<ColumnChart label="Elegible" format={String} onSelect={onSelect} columns={[{ key: 'a', label: 'A', short: 'a', value: 1, selected: true }, { key: 'b', label: 'B', short: 'b', value: null }]} />)

        expect(screen.getByRole('button', { name: /A: 1/ })).toHaveAttribute('aria-pressed', 'true')

        await user.click(screen.getByRole('button', { name: 'B: sin datos' }))

        expect(onSelect).toHaveBeenCalledWith('b')
    })
})

describe('Breakdown', () => {
    it('solo enseña las filas con valor y dice que no hubo nada si todas son cero', () => {
        const { rerender } = render(<Breakdown label="Filas" empty="Nada." rows={[{ key: 'a', label: 'Uno', value: 2 }, { key: 'b', label: 'Dos', value: 0 }]} />)

        expect(screen.getByText('Uno')).toBeInTheDocument()
        expect(screen.queryByText('Dos')).not.toBeInTheDocument()

        rerender(<Breakdown label="Filas" empty="Nada." rows={[{ key: 'b', label: 'Dos', value: 0 }]} />)

        expect(screen.getByText('Nada.')).toBeInTheDocument()
    })
})

function rankingList() {
    return screen.getByRole('list', { name: /Líneas ordenadas por/ })
}

describe('LineRanking', () => {
    const many = Array.from({ length: RANKING_LIMIT + 3 }, (_, index) => line(index + 1, `X${index + 1}`))
    const statistics = many.map(entry => statistic({ lineId: entry.id }, { incidenceCount: entry.id, affectedSeconds: entry.id * 60 }))

    it('enseña solo las primeras y las despliega todas a petición', async () => {
        const user = userEvent.setup()
        render(<LineRanking statistics={statistics} lines={many} onOpen={vi.fn()} />)

        expect(within(rankingList()).getAllByRole('listitem')).toHaveLength(RANKING_LIMIT)

        await user.click(screen.getByRole('button', { name: `Ver las ${RANKING_LIMIT + 3} líneas` }))

        expect(within(rankingList()).getAllByRole('listitem')).toHaveLength(RANKING_LIMIT + 3)

        await user.click(screen.getByRole('button', { name: 'Ver solo las primeras' }))

        expect(within(rankingList()).getAllByRole('listitem')).toHaveLength(RANKING_LIMIT)
    })

    it('cambia el criterio de orden', async () => {
        const two = [line(1, 'A1'), line(2, 'B2')]
        const user = userEvent.setup()
        render(<LineRanking lines={two} onOpen={vi.fn()} statistics={[
            statistic({ lineId: 1 }, { incidenceCount: 9, affectedSeconds: 60 }),
            statistic({ lineId: 2 }, { incidenceCount: 1, affectedSeconds: 6000 }),
        ]} />)

        expect(within(within(rankingList()).getAllByRole('listitem')[0]).getByText('B2')).toBeInTheDocument()

        await user.click(screen.getByRole('radio', { name: 'Más incidencias' }))

        expect(within(within(rankingList()).getAllByRole('listitem')[0]).getByText('A1')).toBeInTheDocument()
    })

    it('dice que ninguna línea tuvo incidencias cuando todas están limpias', () => {
        render(<LineRanking lines={[line(1, 'A1')]} onOpen={vi.fn()} statistics={[statistic({ lineId: 1 }, { incidenceCount: 0, affectedSeconds: 0 })]} />)

        expect(screen.getByText('Ninguna línea tuvo incidencias en este periodo.')).toBeInTheDocument()
        expect(screen.queryByRole('list', { name: /Líneas ordenadas por/ })).not.toBeInTheDocument()
    })

    it('cuenta en plural las líneas sin incidencias y deja fuera las que no están en el mapa', () => {
        render(<LineRanking lines={[line(1, 'A1')]} onOpen={vi.fn()} statistics={[
            statistic({ lineId: 1 }, { incidenceCount: 2, affectedSeconds: 60 }),
            statistic({ lineId: 2 }, { incidenceCount: 0, affectedSeconds: 0 }),
            statistic({ lineId: 3 }, { incidenceCount: 0, affectedSeconds: 0 }),
            statistic({ lineId: 99 }, { incidenceCount: 8, affectedSeconds: 600 }),
            statistic({ lineId: null }, { incidenceCount: 7, affectedSeconds: 600 }),
        ]} />)

        expect(screen.getByText('Otras 4 líneas no tuvieron incidencias.')).toBeInTheDocument()
        expect(within(rankingList()).getAllByRole('listitem')).toHaveLength(1)
    })
})
