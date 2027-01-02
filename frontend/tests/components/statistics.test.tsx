// @vitest-environment jsdom
import { cleanup, fireEvent, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { Breakdown } from '../../src/components/statistics/Breakdown'
import { ColumnChart } from '../../src/components/statistics/ColumnChart'
import { LineRanking, RANKING_LIMIT } from '../../src/components/statistics/LineRanking'
import { Stamp } from '../../src/components/statistics/Stamp'
import { useResource } from '../../src/hooks/useResource'
import { Statistics } from '../../src/pages/Statistics'
import { render } from './render'

import type { NetworkLine, Punctuality, PunctualityFigures, Statistic, StatisticMetrics, StatisticRange, TransportMap } from '../../src/model'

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
        countByStartHour: Array.from({ length: 24 }, (_, hour) => (hour === 8 ? 5 : 0)),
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

/** How 10 trains arrived, 6 of them on time, and another 2 that nobody knows. */
function arrivals(overrides: Partial<PunctualityFigures> = {}): PunctualityFigures {
    return {
        trips: 12, known: 10, onTime: 6, cancelled: 1, onTimePercentage: 60, meanLatenessSeconds: 540,
        delays: { UP_TO_3: 5, UP_TO_5: 1, UP_TO_10: 2, UP_TO_15: 0, OVER_15: 1 },
        affected: { CRITICAL: 0, HIGH: 2, MODERATE: 0, LOW: 0, INFORMATIONAL: 0 }, servicePercentage: 83, reliability: 71, ...overrides,
    }
}

/** When nobody publishes where the vehicles are. */
const UNKNOWN = arrivals({ known: 0, onTime: 0, cancelled: 0, onTimePercentage: null, meanLatenessSeconds: null, reliability: null, delays: { UP_TO_3: 0, UP_TO_5: 0, UP_TO_10: 0, UP_TO_15: 0, OVER_15: 0 } })
const NOTHING_RUNS = { ...UNKNOWN, trips: 0 }

function punctuality(whole: PunctualityFigures = arrivals(), overrides: Partial<Punctuality> = {}): Punctuality {
    return {
        mapId: MAP_ID, lineId: null, granularity: 'MONTH', periodStart: '2026-02-01', whole,
        byDayPart: { EARLY_MORNING: UNKNOWN, MORNING: arrivals({ onTime: 5, known: 6, onTimePercentage: 83 }), AFTERNOON: arrivals({ onTime: 0, known: 4, onTimePercentage: 0 }), NIGHT: NOTHING_RUNS },
        ...overrides,
    }
}

interface Data {
    readonly punctuality?: Punctuality
    readonly previousPunctuality?: Punctuality
    readonly linePunctuality?: Punctuality[]
    readonly punctualityState?: { readonly error?: string, readonly loading?: boolean }
    readonly linePunctualityState?: { readonly error?: string, readonly loading?: boolean }
    readonly punctualitySeries?: { readonly error?: string, readonly loading?: boolean }
    readonly current?: Statistic | null
    readonly previous?: Statistic | null
    readonly lines?: Statistic[]
    readonly previousLines?: Statistic[]
    /** The days with statistics; `null` if the map has none yet. */
    readonly range?: StatisticRange | null
    readonly rangeError?: string
    readonly error?: string
    readonly loading?: boolean
    readonly previousLoading?: boolean
    readonly maps?: TransportMap[]
    readonly noDetail?: boolean
    readonly catalogError?: string
    readonly series?: { readonly error?: string, readonly loading?: boolean }
    readonly rangeLoading?: boolean
    readonly detailLoading?: boolean
}

/** A line of the map, affected during that time. */
function ofLine(lineId: number, affectedSeconds: number): Statistic {
    return statistic({ lineId }, { incidenceCount: affectedSeconds > 0 ? 1 : 0, affectedSeconds })
}

const RANGE: StatisticRange = { firstDay: '2024-01-01', lastDay: '2026-03-22' }

const DEFAULTS = {
    current: statistic(),
    previous: statistic({ periodStart: '2026-01-01' }, { incidenceCount: 3, affectedSeconds: 9000 }),
    lines: [ofLine(1, 600), ofLine(2, 600), ofLine(3, 0)],
    previousLines: [ofLine(1, 600), ofLine(2, 0), ofLine(3, 0)],
    range: RANGE,
    maps: [MAP, OTHER],
    punctuality: punctuality(UNKNOWN),
    previousPunctuality: punctuality(UNKNOWN, { periodStart: '2026-01-01' }),
}

/** What each request of the page answers, by the start of its key. */
function answersOf(data: Data) {
    const { current, previous, lines, previousLines, range, maps } = { ...DEFAULTS, ...data }
    const { error = '', loading = false, previousLoading = false, noDetail = false, catalogError = '', series = {}, rangeError, rangeLoading = false, detailLoading = false } = data
    const missing = range ? '' : 'No existe.'

    const { punctuality: arrived, previousPunctuality, linePunctuality, punctualityState, linePunctualityState, punctualitySeries } = { ...DEFAULTS, ...data }

    return {
        'punctuality': () => ({ data: arrived, ...punctualityState }),
        'line-punctuality': () => ({ data: linePunctuality, ...linePunctualityState }),
        'punctuality-series': () => ({ data: [previousPunctuality, arrived], ...punctualitySeries }),
        'map-summaries': () => ({ data: maps, error: catalogError }),
        'map': ([, id]: string[]) => ({ data: noDetail ? undefined : [MAP, OTHER].find(map => map.id === id), loading: detailLoading }),
        'statistic-range': () => ({ data: rangeLoading ? undefined : range, loading: rangeLoading, error: rangeError ?? missing, missing: !range }),
        'line-statistics': (key: string[]) => (key.at(-1) === '2026-01-01' ? { data: previousLines, loading: previousLoading } : { data: lines }),
        'statistic-series': (key: string[]) => ({ data: [{ start: '2026-01-01', statistic: previous }, { start: key.at(-2), statistic: current }], ...series }),
        'statistic': ([, , , granularity, start]: string[]) => (start === '2026-01-01'
            ? { data: previous, loading: previousLoading }
            : { data: current && { ...current, granularity, periodStart: start }, error, loading }),
    }
}

function provide(data: Data = {}) {
    const reload = vi.fn()
    const answers = answersOf(data)
    // As the real one: the same data while the key is the same, and none while it loads.
    const given = new Map<string, object>()

    resource.mockImplementation(((key: string) => {
        const parts = key.split(':')
        const answer = given.get(key) ?? { data: undefined, error: '', loading: false, reload, ...(parts[1] === 'none' ? undefined : answers[parts[0] as keyof typeof answers](parts)) }

        if ('loading' in answer && answer.loading) Object.assign(answer, { data: undefined })
        given.set(key, answer)

        return answer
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

/** Simulates a narrow screen: only the given media queries match. */
function viewport(...matching: string[]) {
    vi.stubGlobal('matchMedia', (query: string) => ({ matches: matching.includes(query), media: query, addEventListener: vi.fn(), removeEventListener: vi.fn() }))
}

const NARROW = '(max-width: 40rem)'
const TINY = '(max-width: 22rem)'

function sentence(start: string) {
    return screen.getByText((_, element) => element?.tagName === 'P' && Boolean(element.textContent?.startsWith(start)))
}

describe('Statistics page', () => {
    it('starts with the last day with statistics and says in one sentence how it went', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByRole('heading', { level: 1, name: 'Estadísticas' })).toBeInTheDocument()
        expect(screen.getByRole('radio', { name: 'Día' })).toBeChecked()
        expect(sentence('El 22 de marzo de 2026, Metro de Madrid sumó').textContent)
            .toBe('El 22 de marzo de 2026, Metro de Madrid sumó 5 incidencias, que afectaron a 2 de sus 3 líneas.')
    })

    it.each([
        ['the first one if the clock of the device is behind', new Date(2020, 0, 1), '1 de enero de 2024'],
        ['the last one if it is ahead', new Date(2030, 0, 1), '22 de marzo de 2026'],
        ['the first one if it cannot be read', new Date(Number.NaN), '1 de enero de 2024'],
    ])('starts with %s', (_name, now, expected) => {
        vi.setSystemTime(now)
        provide()

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText(expected, { selector: 'output' })).toBeInTheDocument()
    })

    it.each([
        ['the month of a line', `mapa=${MAP_ID}&linea=2&periodo=mes`, '&linea=102&periodo=mes'],
        ['the week of a map', `mapa=${MAP_ID}&periodo=semana`, '&periodo=semana'],
        ['the month if a box cannot have the period', `mapa=${MAP_ID}&periodo=anio`, '&periodo=mes'],
    ])('offers to put in another web %s', (_name, query, expected) => {
        provide()

        render(<Statistics />, { route: `/estadisticas?${query}` })

        expect(screen.getByRole('link', { name: 'Insertar en tu web' }))
            .toHaveAttribute('href', `/insertar?recuadro=incidencias&proveedor=${MAP.provider}&mapa=${MAP.externalId}${expected}`)
    })

    it('tells of a line how long it was affected and the longest incidence', () => {
        provide()

        render(<Statistics />, { route: `/estadisticas?periodo=mes&mapa=${MAP_ID}&linea=2` })

        expect(sentence('En febrero de 2026, la línea L2 sumó 5 incidencias').textContent)
            .toBe('En febrero de 2026, la línea L2 sumó 5 incidencias, con 1 h 30 min de servicio afectado; ninguna pasó de 1 h en un día.')
        expect(screen.getByText('Tiempo afectado')).toBeInTheDocument()
        expect(screen.queryByText('Líneas afectadas')).not.toBeInTheDocument()
        expect(screen.getByText(/La más larga: 1 h\. Tiempo sumado de todas: 2 h\./)).toBeInTheDocument()
    })

    it('does not tell of a line a time that there was not, nor compare it with nothing', () => {
        provide({ current: statistic({}, { incidenceCount: 1, affectedSeconds: 0, longestSeconds: 0 }), previous: null })

        render(<Statistics />, { route: `/estadisticas?periodo=mes&mapa=${MAP_ID}&linea=2` })

        expect(sentence('En febrero de 2026, la línea L2 sumó').textContent).toBe('En febrero de 2026, la línea L2 sumó 1 incidencia.')
        expect(screen.queryByText(/que enero de 2026/)).not.toBeInTheDocument()
    })

    it('tells of a line in a day how long the longest incidence was', () => {
        provide()

        render(<Statistics />, { route: `/estadisticas?mapa=${MAP_ID}&linea=2` })

        expect(sentence('El 22 de marzo de 2026, la línea L2 sumó').textContent)
            .toBe('El 22 de marzo de 2026, la línea L2 sumó 5 incidencias, con 1 h 30 min de servicio afectado; la más larga duró 1 h.')
        expect(screen.getByText('La más larga')).toBeInTheDocument()
    })

    it('tells of a map how many lines were affected and not the time, which is almost always all of it', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('Líneas afectadas')).toBeInTheDocument()
        expect(screen.getByText('2 de 3')).toBeInTheDocument()
        expect(screen.queryByText(/Tiempo afectado|La más larga|Máximo en un día|Tiempo sumado/)).not.toBeInTheDocument()
    })

    it('does not say that lines were affected when every incidence was informational', () => {
        provide({ lines: [ofLine(1, 0), ofLine(2, 0)] })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(sentence('En febrero de 2026, Metro de Madrid sumó').textContent).toBe('En febrero de 2026, Metro de Madrid sumó 5 incidencias.')
    })

    it('lets only the size be chosen while the days with statistics are not known', async () => {
        provide({ rangeLoading: true })
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText('Cargando…', { selector: 'output' })).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Periodo anterior' })).toBeDisabled()
        expect(screen.getByRole('button', { name: 'Periodo siguiente' })).toBeDisabled()

        await user.click(screen.getByRole('radio', { name: 'Mes' }))

        expect(screen.getByRole('radio', { name: 'Mes' })).toBeChecked()
    })

    it('says that a map has no statistics yet', () => {
        provide({ range: null })

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText('Este mapa aún no tiene estadísticas: las primeras se calculan cuando termina su primer día.')).toBeInTheDocument()
        expect(screen.getByText('Sin estadísticas', { selector: 'output' })).toBeInTheDocument()
        expect(screen.queryByText('No existe.')).not.toBeInTheDocument()
    })

    it('offers to retry when the days with statistics do not load', async () => {
        const reload = provide({ rangeError: 'No se pudo conectar.' })
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByText('No se pudo conectar.')).toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalled()
    })

    it('warns that an incidence of several days counts every day, except in a single day', async () => {
        provide()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('Una incidencia que dura varios días se cuenta en cada uno de ellos.')).toBeInTheDocument()
    })

    it('says that there were no incidences when the period is clean', () => {
        provide({ current: statistic({}, { incidenceCount: 0, affectedSeconds: 0, longestSeconds: 0, totalSeconds: 0, lastingIncidenceCount: 0, countBySeverity: { CRITICAL: 0, HIGH: 0, MODERATE: 0, LOW: 0, INFORMATIONAL: 0 } }) })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(sentence('En febrero de 2026, Metro de Madrid no tuvo incidencias.')).toBeInTheDocument()
        expect(screen.getAllByText('No hubo incidencias.').length).toBeGreaterThan(0)
    })

    it('compares with the previous period in words, never only with a sign', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('Más líneas afectadas que enero de 2026')).toBeInTheDocument()
        expect(screen.getByText('2 más que enero de 2026')).toBeInTheDocument()
        expect(screen.getByText('1 más que enero de 2026')).toBeInTheDocument()
    })

    it('compares a line by the time that it was affected', () => {
        provide()

        render(<Statistics />, { route: `/estadisticas?periodo=mes&mapa=${MAP_ID}&linea=2` })

        expect(screen.getByText('Menos tiempo afectado que enero de 2026')).toBeInTheDocument()
        expect(screen.getByText('1 h menos que enero de 2026')).toBeInTheDocument()
    })

    it('does not compare while the previous period is still loading', () => {
        provide({ previousLoading: true })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('Febrero de 2026')).toBeInTheDocument()
        expect(screen.queryByText(/que enero de 2026|Sin estadísticas de enero/)).not.toBeInTheDocument()
    })

    it('offers to retry the evolution without losing the rest', () => {
        provide({ series: { error: 'Falló la evolución.' } })

        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })

        expect(screen.getByText('Falló la evolución.')).toBeInTheDocument()
        expect(screen.getByText(/Metro de Madrid sumó/)).toBeInTheDocument()
    })

    it('announces the load of the evolution without losing the rest', () => {
        provide({ series: { loading: true } })

        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })

        expect(screen.getByText('Cargando las estadísticas…')).toBeInTheDocument()
        expect(screen.getByText(/Metro de Madrid sumó/)).toBeInTheDocument()
    })

    it('requests fewer evolution periods on a narrow screen', async () => {
        viewport(NARROW)
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        await user.click(screen.getByRole('button', { name: /¿Cómo ha ido hasta ahora\?/ }))

        const keys = resource.mock.calls.map(([key]) => key).filter(key => key.startsWith('statistic-series:'))
        expect(keys.length).toBeGreaterThan(0)
        expect(keys.every(key => key.endsWith(':6'))).toBe(true)
    })

    it('requests even fewer periods at 320 px so that each column still measures 44 px', async () => {
        viewport(NARROW, TINY)
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        await user.click(screen.getByRole('button', { name: /¿Cómo ha ido hasta ahora\?/ }))

        const keys = resource.mock.calls.map(([key]) => key).filter(key => key.startsWith('statistic-series:'))
        expect(keys.length).toBeGreaterThan(0)
        expect(keys.every(key => key.endsWith(':5'))).toBe(true)
    })

    it('says that there are no maps yet when the catalogue is empty', () => {
        provide({ maps: [] })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('Todavía no hay mapas')).toBeInTheDocument()
    })

    it('lets the controls tell the catalogue error instead of saying that there are no maps', () => {
        provide({ maps: [], catalogError: 'No se pudieron cargar los mapas.' })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('No se pudieron cargar los mapas.')).toBeInTheDocument()
        expect(screen.queryByText('Todavía no hay mapas')).not.toBeInTheDocument()
    })

    it('talks about the map without a name while its lines do not arrive', () => {
        provide({ noDetail: true })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(sentence('En febrero de 2026, el mapa sumó')).toBeInTheDocument()
    })

    it('names with its article the day it compares with', () => {
        provide({ current: statistic({ granularity: 'DAY', periodStart: '2026-01-02' }), previous: statistic({ granularity: 'DAY', periodStart: '2026-01-01' }, { incidenceCount: 3, affectedSeconds: 9000 }) })

        render(<Statistics />, { route: '/estadisticas?periodo=dia&fecha=2026-01-02' })

        expect(screen.getByText('Más líneas afectadas que el 1 de enero de 2026')).toBeInTheDocument()
    })

    it('says that there is nothing to compare with if the previous period has no statistics', () => {
        provide({ previous: null })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('Sin estadísticas de enero de 2026 para comparar.')).toBeInTheDocument()
    })

    it('shows the severity with its word and the causes with their number', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        const severity = screen.getByRole('list', { name: 'Incidencias por gravedad' })
        expect(within(severity).getByText('Alta')).toBeInTheDocument()
        expect(within(severity).getByText('Moderada')).toBeInTheDocument()
        expect(within(severity).queryByText('Crítica')).not.toBeInTheDocument()
        const causes = screen.getByRole('list', { name: 'Incidencias por causa' })
        expect(within(causes).getByText('Problema técnico')).toBeInTheDocument()
        expect(within(causes).getByText('4')).toBeInTheDocument()
    })

    it('gives screen readers each column of the hours and of the days of the week', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('08:00: 5')).toBeInTheDocument()
        expect(screen.getByText('Lunes: 2')).toBeInTheDocument()
        expect(screen.getByText('Viernes: 3')).toBeInTheDocument()
    })

    it('moves from period to period and does not allow one that is not over', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByRole('button', { name: 'Periodo siguiente' })).toBeDisabled()
        expect(screen.getByText('febrero de 2026', { selector: 'output' })).toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Periodo anterior' }))

        expect(screen.getByText('enero de 2026', { selector: 'output' })).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Periodo siguiente' })).toBeEnabled()
    })

    it('on changing the size from the most recent period it stays on the most recent one', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        await user.click(screen.getByRole('radio', { name: 'Semana' }))

        expect(screen.getByText('semana del 16 al 22 de marzo de 2026', { selector: 'output' })).toBeInTheDocument()

        await user.click(screen.getByRole('radio', { name: 'Año' }))

        expect(screen.getByText('2025', { selector: 'output' })).toBeInTheDocument()

        await user.click(screen.getByRole('radio', { name: 'Día' }))

        expect(screen.getByText('22 de marzo de 2026', { selector: 'output' })).toBeInTheDocument()
        expect(screen.queryByText('Una incidencia que dura varios días se cuenta en cada uno de ellos.')).not.toBeInTheDocument()
    })

    it('on changing the size from an older period it goes to its end', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes&fecha=2025-08-01' })

        await user.click(screen.getByRole('radio', { name: 'Día' }))

        expect(screen.getByText('31 de agosto de 2025', { selector: 'output' })).toBeInTheDocument()

        await user.click(screen.getByRole('radio', { name: 'Mes' }))

        expect(screen.getByText('agosto de 2025', { selector: 'output' })).toBeInTheDocument()
    })

    it('on changing the size it jumps to the last finished period if the one of that date is not over', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=dia&fecha=2026-03-18' })

        await user.click(screen.getByRole('radio', { name: 'Semana' }))

        expect(screen.getByText('semana del 16 al 22 de marzo de 2026', { selector: 'output' })).toBeInTheDocument()
    })

    it('reads the period of the address and rejects what it does not understand', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?periodo=anio&fecha=2025-06-18' })

        expect(screen.getByText('2025', { selector: 'output' })).toBeInTheDocument()
    })

    it('ignores a date or a size that are not valid', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?periodo=decada&fecha=ayer' })

        expect(screen.getByText('22 de marzo de 2026', { selector: 'output' })).toBeInTheDocument()
    })

    it('does not go before the first day with statistics', () => {
        provide({ range: { firstDay: '2026-02-10', lastDay: '2026-03-22' } })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('febrero de 2026', { selector: 'output' })).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Periodo anterior' })).toBeDisabled()
        expect(screen.getByRole('button', { name: 'Periodo siguiente' })).toBeDisabled()
    })

    it('opens a period of the evolution on choosing it', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })

        const evolution = screen.getByRole('list', { name: 'Incidencias por periodo' })
        await user.click(within(evolution).getByRole('button', { name: /enero de 2026: 3/ }))

        expect(screen.getByText('enero de 2026', { selector: 'output' })).toBeInTheDocument()
    })

    it('measures the evolution of a map only in incidences', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })

        expect(screen.getByRole('list', { name: 'Incidencias por periodo' })).toBeInTheDocument()
        expect(screen.queryByRole('radio', { name: 'Tiempo afectado' })).not.toBeInTheDocument()
    })

    it('measures the evolution of a line in affected time if requested', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: `/estadisticas?periodo=mes&mapa=${MAP_ID}&linea=2&vista=evolucion` })

        await user.click(screen.getByRole('radio', { name: 'Tiempo afectado' }))

        expect(screen.getByRole('list', { name: 'Tiempo afectado por periodo' })).toBeInTheDocument()
        expect(screen.getByText('enero de 2026: 2 h 30 min')).toBeInTheDocument()
    })

    it('on a very narrow screen it writes over the time columns only the short figures of the highest and the chosen one', async () => {
        viewport(NARROW, TINY)
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: `/estadisticas?periodo=mes&mapa=${MAP_ID}&linea=2` })
        await user.click(screen.getByRole('button', { name: /¿Cómo ha ido hasta ahora\?/ }))

        await user.click(screen.getByRole('radio', { name: 'Tiempo afectado', exact: true }))

        const written = [...screen.getByRole('list', { name: 'Tiempo afectado por periodo' }).querySelectorAll('[class*="value"]')].map(element => element.textContent).filter(Boolean)
        expect(written).toEqual(['2,5 h', '1,5 h'])
    })

    it('explains the dashed column only when there is one', () => {
        provide({ previous: null })
        const { unmount } = render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })

        expect(screen.getByText(/Una columna discontinua es un periodo sin estadísticas/)).toBeInTheDocument()

        unmount()
        provide()
        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })

        expect(screen.getByText(/Elige un periodo para verlo/)).toBeInTheDocument()
        expect(screen.queryByText(/Una columna discontinua es un periodo sin estadísticas/)).not.toBeInTheDocument()
    })

    it('marks as without data the period that has no statistic', () => {
        provide({ previous: null })

        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })

        expect(screen.getByText('enero de 2026: sin datos')).toBeInTheDocument()
    })

    it('says when the statistics of a period in progress will be there and offers the last day', async () => {
        provide({ current: null })
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes&fecha=2026-03-10' })

        expect(screen.getByText('Este periodo aún no ha terminado: sus estadísticas estarán el 1 de abril de 2026.')).toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Ver el último día' }))

        expect(screen.getByText('22 de marzo de 2026', { selector: 'output' })).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: 'Ver el último día' })).not.toBeInTheDocument()
    })

    it.each([
        ['mes', 'marzo de 2026', 'Las primeras estadísticas por mes estarán el 1 de abril de 2026.'],
        ['anio', '2026', 'Las primeras estadísticas por año estarán el 1 de enero de 2027.'],
    ])('says when the first statistics of that size (%s) will be there', (size, period, expected) => {
        provide({ current: null, previous: null, range: { firstDay: '2026-03-16', lastDay: '2026-03-22' } })

        render(<Statistics />, { route: `/estadisticas?periodo=${size}` })

        expect(screen.getByText(period, { selector: 'output' })).toBeInTheDocument()
        expect(screen.getByText(expected)).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Ver el último día' })).toBeInTheDocument()
    })

    it('explains that a closed period without statistics may be from before data was collected', () => {
        provide({ current: null })

        render(<Statistics />, { route: '/estadisticas?periodo=mes&fecha=2025-01-10' })

        expect(screen.getByText(/aún no estuviera recogiendo datos/)).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Ver el último día' })).toBeInTheDocument()
    })

    it('offers to retry when the statistic does not load', async () => {
        const reload = provide({ error: 'No se pudo cargar.' })
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('No se pudo cargar.')).toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalled()
    })

    it('announces the load while the statistic arrives', () => {
        provide({ loading: true })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('Cargando las estadísticas…')).toBeInTheDocument()
    })

    it('shows the lines with most problems and opens one on choosing it', async () => {
        provide({
            lines: [
                statistic({ lineId: 1 }, { incidenceCount: 1, affectedSeconds: 600 }),
                statistic({ lineId: 2 }, { incidenceCount: 4, affectedSeconds: 7200 }),
                statistic({ lineId: 3 }, { incidenceCount: 0, affectedSeconds: 0 }),
            ],
        })
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=lineas' })

        const rows = within(screen.getByRole('list', { name: /Líneas ordenadas por/ })).getAllByRole('listitem')
        expect(rows).toHaveLength(2)
        expect(within(rows[0]).getByText('L2')).toBeInTheDocument()
        expect(screen.getByText('Otra línea no tuvo incidencias.')).toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Ver las estadísticas de la línea L2' }))

        expect(sentence('En febrero de 2026, la línea L2 sumó').textContent).toContain('la línea L2')
        expect(screen.queryByRole('list', { name: /Líneas ordenadas por/ })).not.toBeInTheDocument()
    })

    it('splits the detail, the evolution and the lines in tabs and starts with the detail', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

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

    it('moves the tabs with the arrows, home and end, and only the chosen one is reached with Tab', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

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

    it('does not offer the lines tab when a line is already looked at and goes back to the detail if the view does not exist', () => {
        provide()

        render(<Statistics />, { route: `/estadisticas?periodo=mes&mapa=${MAP_ID}&linea=2&vista=lineas` })

        expect(screen.queryByRole('tab', { name: 'Líneas' })).not.toBeInTheDocument()
        expect(screen.getByRole('tab', { name: 'Cuándo y por qué' })).toHaveAttribute('aria-selected', 'true')
    })

    it('ignores a view that does not exist', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=otra' })

        expect(screen.getByRole('tab', { name: 'Cuándo y por qué' })).toHaveAttribute('aria-selected', 'true')
    })

    it('says in which part of the day most incidences start', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText(/Empiezan sobre todo por/).textContent).toBe('Empiezan sobre todo por la mañana (de 6 a 12 h): 5 de 5.')
    })

    it('draws no empty charts if no incidence started', () => {
        provide({ current: statistic({}, { countByStartHour: Array.from({ length: 24 }, () => 0), countByWeekday: [0, 0, 0, 0, 0, 0, 0] }) })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('Ninguna empezó en este periodo.')).toBeInTheDocument()
        expect(screen.queryByRole('list', { name: /de inicio|franja del día/ })).not.toBeInTheDocument()
    })

    it.each([
        [{ 20: 2 }, 'Empezaron 2: muy pocas para ver un patrón.'],
        [{ 3: 3, 20: 3 }, 'Repartidas a lo largo del día.'],
    ])('does not draw conclusions without enough incidences or without a clear part: %j', (counts: Record<number, number>, expected) => {
        provide({ current: statistic({}, { countByStartHour: Array.from({ length: 24 }, (_, hour) => counts[hour] ?? 0) }) })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText(expected)).toBeInTheDocument()
        expect(screen.queryByText(/sobre todo/)).not.toBeInTheDocument()
        expect(screen.getByRole('list', { name: 'Incidencias por franja del día' }).querySelector('[class*="peak"]')).toBeNull()
    })

    it('does not split a single day by day of the week', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas' })

        expect(screen.getByRole('list', { name: 'Incidencias por hora de inicio' })).toBeInTheDocument()
        expect(screen.queryByText('Por día de la semana')).not.toBeInTheDocument()
    })

    it('jumps to the period that contains the chosen date when typing stops', async () => {
        provide()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        const picker = screen.getByLabelText('Ir a una fecha')
        expect(picker).toHaveAttribute('max', '2026-03-22')
        expect(picker).toHaveAttribute('min', '2024-01-01')
        expect(picker).toHaveValue('2026-02-01')

        fireEvent.change(picker, { target: { value: '2025-11-17' } })

        expect(await screen.findByText('noviembre de 2025', { selector: 'output' })).toBeInTheDocument()
    })

    it('after choosing a date, the focus stays on the date', async () => {
        provide()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        const picker = screen.getByLabelText('Ir a una fecha')
        picker.focus()
        fireEvent.change(picker, { target: { value: '2025-11-17' } })
        await screen.findByText('noviembre de 2025', { selector: 'output' })

        expect(screen.getByLabelText('Ir a una fecha')).toHaveFocus()
        expect(screen.getByLabelText('Ir a una fecha')).toHaveValue('2025-11-01')
    })

    it('while the next period arrives, the one on screen stays', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })
        provide({ previousLoading: true })

        await user.click(screen.getByRole('button', { name: 'Periodo anterior' }))

        expect(screen.getByText('enero de 2026', { selector: 'output' })).toBeInTheDocument()
        expect(sentence('En febrero de 2026, Metro de Madrid sumó').closest('[aria-busy]')).toHaveAttribute('aria-busy', 'true')
        expect(screen.queryByText('Cargando las estadísticas…')).not.toBeInTheDocument()
    })

    it('with a line in the address, the figures of the whole map are not shown while the lines arrive', () => {
        provide({ detailLoading: true })
        render(<Statistics />, { route: `/estadisticas?mapa=${MAP_ID}&linea=2` })

        expect(screen.queryByText(/sumó/)).not.toBeInTheDocument()
        expect(resource.mock.calls.map(([key]) => key).filter(key => key.startsWith('statistic:') && key !== 'statistic:none')).toEqual([])
    })

    it('leaves a sticky bar with what is being looked at and opens the other controls from it', async () => {
        viewport(NARROW)
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        const bar = screen.getByRole('button', { name: /Cambiar mapa, línea o periodo\. Ahora: Metro de Madrid febrero de 2026/ })
        expect(bar).toHaveAttribute('aria-expanded', 'false')
        expect(screen.queryByLabelText('Ir a una fecha')).not.toBeInTheDocument()

        await user.click(bar)

        expect(bar).toHaveAttribute('aria-expanded', 'true')
        fireEvent.change(screen.getByLabelText('Ir a una fecha'), { target: { value: '2025-11-17' } })
        expect(await screen.findByText('noviembre de 2025', { selector: 'output' })).toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Ver las estadísticas' }))

        expect(bar).toHaveAttribute('aria-expanded', 'false')
    })

    it('changes the period from the sticky bar and does not allow one that is not over', async () => {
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

    it('the sticky bar says that it is loading while the map does not arrive', () => {
        viewport(NARROW)
        provide({ noDetail: true })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByRole('button', { name: /Ahora: Cargando… febrero de 2026/ })).toBeInTheDocument()
    })

    it('on phones it answers in two figures and keeps the rest behind «Más datos»', async () => {
        viewport(NARROW)
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('Incidencias')).toBeInTheDocument()
        expect(screen.getByText('Líneas afectadas')).toBeInTheDocument()
        expect(screen.queryByText('Afectaron al servicio')).not.toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Más datos' }))

        expect(screen.getByText('Afectaron al servicio')).toBeInTheDocument()
        expect(screen.getByText('Las incidencias informativas se cuentan, pero no afectan al servicio.')).toBeInTheDocument()
        expect(screen.getByText('Una incidencia que dura varios días se cuenta en cada uno de ellos.')).toBeInTheDocument()
    })

    it('on phones it splits the detail in sections shaped as questions and the lines one is open on a map', async () => {
        viewport(NARROW)
        provide({ lines: [statistic({ lineId: 2 }, { incidenceCount: 4, affectedSeconds: 7200 })] })
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.queryByRole('tab')).not.toBeInTheDocument()
        expect(screen.getByRole('button', { name: /¿Qué líneas fallan más\?/ })).toHaveAttribute('aria-expanded', 'true')
        expect(screen.getByRole('list', { name: /Líneas ordenadas por/ })).toBeInTheDocument()

        const when = screen.getByRole('button', { name: /¿Cuándo empiezan\?/ })
        expect(when).toHaveAttribute('aria-expanded', 'false')
        expect(when).toHaveTextContent('Sobre todo por la mañana: 5 de 5')
        expect(screen.getByRole('button', { name: /¿Por qué ocurren\?/ })).toHaveTextContent('Problema técnico: 4 de 5')
        expect(screen.queryByRole('list', { name: 'Incidencias por hora de inicio' })).not.toBeInTheDocument()

        await user.click(when)

        expect(screen.getByRole('list', { name: 'Incidencias por hora de inicio' })).toBeInTheDocument()

        await user.click(when)

        expect(screen.queryByRole('list', { name: 'Incidencias por hora de inicio' })).not.toBeInTheDocument()
    })

    it('on phones, when the map arrives the section of when they start closes again and the lines one opens', () => {
        viewport(NARROW)
        provide({ noDetail: true })
        const { rerender } = render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByRole('button', { name: /¿Cuándo empiezan?/ })).toHaveAttribute('aria-expanded', 'true')

        provide()
        rerender(<Statistics />)

        expect(screen.getByRole('button', { name: /¿Cuándo empiezan?/ })).toHaveAttribute('aria-expanded', 'false')
        expect(screen.getByRole('button', { name: /¿Qué líneas fallan más?/ })).toHaveAttribute('aria-expanded', 'true')
    })

    it('on phones, on looking at a line it opens «¿Cuándo empiezan?» and does not offer the ranking', () => {
        viewport(NARROW)
        provide()

        render(<Statistics />, { route: `/estadisticas?periodo=mes&mapa=${MAP_ID}&linea=2` })

        expect(screen.queryByRole('button', { name: /¿Qué líneas fallan más\?/ })).not.toBeInTheDocument()
        expect(screen.getByRole('button', { name: /¿Cuándo empiezan\?/ })).toHaveAttribute('aria-expanded', 'true')
    })

    it('on phones it says in full that there were no incidences in a section', async () => {
        viewport(NARROW)
        provide({ current: statistic({}, { incidenceCount: 0, affectedSeconds: 0, longestSeconds: 0, totalSeconds: 0, lastingIncidenceCount: 0, countByStartHour: Array.from({ length: 24 }, () => 0), countBySeverity: { CRITICAL: 0, HIGH: 0, MODERATE: 0, LOW: 0, INFORMATIONAL: 0 }, countByCause: { WEATHER: 0, MAINTENANCE: 0, STRIKE: 0, TECHNICAL_PROBLEM: 0, MEDICAL_EMERGENCY: 0, POLICE_ACTION: 0, HOLIDAY: 0, OTHER: 0 } }) })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByRole('button', { name: /¿Por qué ocurren\?/ })).toHaveTextContent('No hubo incidencias')
        expect(screen.getByRole('button', { name: /¿Cuándo empiezan\?/ })).toHaveTextContent('Ninguna empezó en este periodo')
    })

    it('shows only the rows with the highest values and the rest on request when there is a limit', async () => {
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

    it('does not offer to see more when every row fits', () => {
        render(<Breakdown label="Prueba" empty="Nada" limit={5} rows={[{ key: 'a', label: 'A', value: 1 }]} />)

        expect(screen.queryByRole('button')).not.toBeInTheDocument()
    })

    it('does not request the period of a half-typed date, one before the limit or a future one', async () => {
        provide()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })
        const picker = screen.getByLabelText('Ir a una fecha')

        for (const value of ['0002-01-01', '2030-01-01']) fireEvent.change(picker, { target: { value } })
        await new Promise(resolve => setTimeout(resolve, 700))

        expect(screen.getByText('febrero de 2026', { selector: 'output' })).toBeInTheDocument()
    })

    it('gives every value of a chart in a table for whoever cannot hover', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })

        await user.click(screen.getByText('Ver los valores'))

        const table = screen.getByRole('table', { name: 'Incidencias por periodo' })
        expect(within(table).getByRole('row', { name: 'enero de 2026 3' })).toBeInTheDocument()
    })

    it('ignores the date of the picker being cleared', () => {
        provide()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        fireEvent.change(screen.getByLabelText('Ir a una fecha'), { target: { value: '' } })

        expect(screen.getByText('febrero de 2026', { selector: 'output' })).toBeInTheDocument()
    })

    it('splits the incidences by part of the day under the chart by hours', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        const bands = within(screen.getByRole('list', { name: 'Incidencias por franja del día' })).getAllByRole('listitem')
        expect(bands.map(band => band.textContent)).toEqual(['Madrugada 0–6 h0', 'Mañana 6–12 h5', 'Tarde 12–18 h0', 'Noche 18–24 h0'])
    })

    it('draws the average in the evolution and explains it', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })

        expect(screen.getByText(/La línea discontinua es la media de estos periodos: 4./)).toBeInTheDocument()
    })

    it('does not draw the average with a single period with data', () => {
        provide({ previous: null })

        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })

        expect(screen.queryByText(/media de estos periodos/)).not.toBeInTheDocument()
    })

    it('draws a bar in each column at the height of the average', () => {
        const { container } = render(<ColumnChart label="Prueba" reference={2} columns={[
            { key: 'a', label: 'a', short: 'a', value: 4 },
            { key: 'b', label: 'b', short: 'b', value: 1 },
        ]} format={String} />)

        const lines = [...container.querySelectorAll('[class*="reference"]')] as HTMLElement[]
        expect(lines.map(line => line.style.bottom)).toEqual(['50%', '50%'])
    })

    it('writes the complete value of each column in its tooltip', () => {
        render(<ColumnChart label="Prueba" columns={[
            { key: 'a', label: '00:00', short: '0', value: 1 },
            { key: 'b', label: '01:00', short: '', value: null },
            { key: 'c', label: '02:00', short: '2', value: 3 },
        ]} format={String} />)

        const items = within(screen.getByRole('list', { name: 'Prueba' })).getAllByRole('listitem')
        expect(items.map(item => item.getAttribute('data-tip'))).toEqual(['00:00: 1', '01:00: sin datos', '02:00: 3'])
    })

    it.each([
        ['on desktop', []],
        ['on phones', [NARROW]],
    ])('on looking at a line it offers to go back to the whole map %s', async (_name, queries) => {
        viewport(...queries)
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: `/estadisticas?periodo=mes&mapa=${MAP_ID}&linea=2` })

        await user.click(screen.getByRole('button', { name: 'Ver todo el mapa' }))

        expect(screen.queryByRole('button', { name: 'Ver todo el mapa' })).not.toBeInTheDocument()
        expect(screen.getByText(/Metro de Madrid sumó/)).toBeInTheDocument()
    })

    it('does not offer to go back to the whole map when the map is already looked at', () => {
        provide()

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.queryByRole('button', { name: 'Ver todo el mapa' })).not.toBeInTheDocument()
    })

    describe('when a tap changes the summary from below', () => {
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

        it('brings the view to the summary on opening a line if the summary is above', async () => {
            viewport(NARROW)
            provide({ lines: [statistic({ lineId: 2 }, { incidenceCount: 4, affectedSeconds: 7200 })] })
            const user = userEvent.setup()
            render(<Statistics />, { route: '/estadisticas?periodo=mes' })
            aboveTheScreen(-50)

            await user.click(screen.getByRole('button', { name: 'Ver las estadísticas de la línea L2' }))

            expect(scroll).toHaveBeenCalledWith({ block: 'start' })
        })

        it('brings the view to the summary on choosing a period of the evolution', async () => {
            provide()
            const user = userEvent.setup()
            render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })
            aboveTheScreen(-50)

            await user.click(within(screen.getByRole('list', { name: 'Incidencias por periodo' })).getByRole('button', { name: /enero de 2026: 3/ }))

            expect(scroll).toHaveBeenCalledWith({ block: 'start' })
        })

        it('on phones, choosing a period of the evolution opens it and brings the view to the summary', async () => {
            viewport(NARROW)
            provide()
            const user = userEvent.setup()
            render(<Statistics />, { route: '/estadisticas?periodo=mes' })
            await user.click(screen.getByRole('button', { name: /¿Cómo ha ido hasta ahora?/ }))
            aboveTheScreen(-50)

            await user.click(within(screen.getByRole('list', { name: 'Incidencias por periodo' })).getByRole('button', { name: /enero de 2026: 3/ }))

            expect(screen.getByText('enero de 2026', { selector: 'output' })).toBeInTheDocument()
            expect(scroll).toHaveBeenCalledWith({ block: 'start' })
        })

        it('does not move if the summary is already seen', async () => {
            provide()
            const user = userEvent.setup()
            render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })
            aboveTheScreen(0)

            await user.click(within(screen.getByRole('list', { name: 'Incidencias por periodo' })).getByRole('button', { name: /enero de 2026: 3/ }))

            expect(scroll).not.toHaveBeenCalled()
        })

        it('does not move for changes that do not ask to see it, such as changing the tab', async () => {
            provide()
            const user = userEvent.setup()
            render(<Statistics />, { route: '/estadisticas?periodo=mes' })
            aboveTheScreen(-50)

            await user.click(screen.getByRole('tab', { name: 'Evolución' }))

            expect(scroll).not.toHaveBeenCalled()
        })

        it('does not fail in a browser without smooth scrolling', async () => {
            delete (Element.prototype as { scrollIntoView?: unknown }).scrollIntoView
            provide()
            const user = userEvent.setup()
            render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })
            aboveTheScreen(-50)

            await user.click(within(screen.getByRole('list', { name: 'Incidencias por periodo' })).getByRole('button', { name: /enero de 2026: 3/ }))

            expect(screen.getByText('enero de 2026', { selector: 'output' })).toBeInTheDocument()
        })
    })

    it('titles a clean period as without incidences and does not compare', () => {
        provide({ current: statistic({}, { incidenceCount: 0, affectedSeconds: 0, longestSeconds: 0, totalSeconds: 0, lastingIncidenceCount: 0 }) })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('Sin incidencias')).toBeInTheDocument()
    })

    it('changes the map and removes the line that was chosen', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: `/estadisticas?periodo=mes&mapa=${MAP_ID}&linea=2` })

        expect(sentence('En febrero de 2026, la línea L2')).toBeInTheDocument()
        expect(screen.queryByText(/cuenta una sola vez/)).not.toBeInTheDocument()

        await user.click(screen.getByRole('combobox', { name: /Mapa/ }))
        await user.click(await screen.findByRole('option', { name: /Cercanías Madrid/ }))

        expect(sentence('En febrero de 2026, Cercanías Madrid sumó')).toBeInTheDocument()
    })

    it('searches a line by its code and chooses it, and emptying the field goes back to the whole map', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })
        const field = screen.getByRole('combobox', { name: 'Línea' })

        expect(field).toHaveAttribute('placeholder', 'Todo el mapa. Busca una línea por su código')

        await user.type(field, 'L3')
        await user.click(screen.getByRole('option', { name: /L3 · Norte - Sur/ }))

        expect(sentence('En febrero de 2026, la línea L3').textContent).toContain('L3')
        expect(screen.getByRole('combobox', { name: 'Línea' })).toHaveValue('L3 · Norte - Sur')

        await user.clear(screen.getByRole('combobox', { name: 'Línea' }))

        expect(sentence('En febrero de 2026, Metro de Madrid')).toBeInTheDocument()
    })

    it('says in words about lines how many it finds and when there is none', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })
        const field = screen.getByRole('combobox', { name: 'Línea' })

        await user.type(field, 'L2')

        expect(screen.getByText('1 línea encontrada.')).toBeInTheDocument()

        await user.clear(field)
        await user.type(field, 'zzzz')

        expect(screen.getByText(/No encontramos ninguna línea con «zzzz»\. Prueba con su código/)).toBeInTheDocument()
    })

    it('offers every line on opening the list without typing', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        await user.click(screen.getByRole('combobox', { name: 'Línea' }))

        expect(screen.getAllByRole('option').map(option => option.textContent?.slice(0, 2))).toEqual(['L1', 'L2', 'L3'])
    })
})

describe('Punctuality in the statistics page', () => {
    const KNOWN = { punctuality: punctuality() }
    const OF_LINE = `/estadisticas?periodo=mes&mapa=${MAP_ID}&linea=2`

    function figure(label: string) {
        return screen.getByText(label, { selector: 'dt' }).parentElement
    }

    function rowsOf(name: string) {
        return within(screen.getByRole('list', { name })).getAllByRole('listitem').map(row => row.textContent?.replace(/\u00a0/g, ' '))
    }

    it('gives the score and says how many arrive on time and how late the others are', () => {
        provide(KNOWN)

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(figure('Fiabilidad')).toHaveTextContent('71de 100')
        expect(figure('Llegan a tiempo')).toHaveTextContent('60 %6 de 10 trenes')
        expect(figure('Los que llegan tarde')).toHaveTextContent('9 minde media')
    })

    it('calls the vehicles by their name', () => {
        provide({ ...KNOWN, maps: [MAP] })
        const buses = { ...MAP, lines: LINES.map(entry => ({ ...entry, type: 'BUS' as const })) }
        const answer = resource.getMockImplementation()
        resource.mockImplementation(((key: string, ...rest: [never]) => (key.startsWith('map:') ? { data: buses, error: '', loading: false } : answer?.(key, ...rest))) as typeof useResource)

        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=fiabilidad' })

        expect(figure('Llegan a tiempo')).toHaveTextContent('6 de 10 autobuses')
        expect(screen.getByText('Por la hora de salida de cada autobús.')).toBeInTheDocument()
    })

    it('does not say how late they are when none was', () => {
        provide({ punctuality: punctuality(arrivals({ onTimePercentage: 100, meanLatenessSeconds: null })) })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(figure('Llegan a tiempo')).toBeInTheDocument()
        expect(screen.queryByText('Los que llegan tarde')).not.toBeInTheDocument()
    })

    it('says nothing of a network whose vehicles nobody publishes', async () => {
        provide()
        const user = userEvent.setup()

        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=fiabilidad' })

        expect(screen.queryByText('Llegan a tiempo')).not.toBeInTheDocument()
        expect(screen.queryByRole('tab', { name: 'Fiabilidad' })).not.toBeInTheDocument()
        expect(screen.getByRole('tab', { name: 'Cuándo y por qué' })).toHaveAttribute('aria-selected', 'true')

        await user.click(screen.getByRole('tab', { name: 'Evolución' }))
        expect(screen.queryByRole('radio', { name: 'Puntualidad' })).not.toBeInTheDocument()

        await user.click(screen.getByRole('tab', { name: 'Líneas' }))
        expect(screen.queryByRole('radio', { name: 'Menos fiables' })).not.toBeInTheDocument()
    })

    it.each([
        ['on wide screens, of the map', [], '/estadisticas?periodo=mes&vista=fiabilidad', MAP.name.toUpperCase()],
        ['on phones, of a line', [NARROW], OF_LINE, 'LÍNEA L2'],
    ])('explains the score with its two parts and a stamp %s', (_name, matching, route, around) => {
        viewport(...matching)
        provide(KNOWN)

        render(<Statistics />, { route })

        const title = screen.getByRole('heading', { name: 'Por qué tiene un 71' })
        expect(rowsOf('De qué sale la nota')).toEqual([
            'Puntualidad6 de 10 trenes a tiempo60', 'ServicioDe 12 trenes, 1 cancelado y 2 con parte de su línea cortada, que cuentan la mitad83',
        ])
        expect(screen.getByText('La nota es la media de las dos: (60 + 83) / 2 = 71,5, que se queda en 71.')).toBeInTheDocument()
        expect([...(title.parentElement?.querySelectorAll('svg text') ?? [])].map(text => text.textContent)).toEqual(expect.arrayContaining([around, 'FIABILIDAD', '71', 'FEB 2026']))
    })

    it('leaves out of the stamp a name that does not fit', () => {
        const { container } = render(<Stamp score={100} name="Red de transporte de toda la provincia" granularity="DAY" periodStart="2026-12-31" />)

        expect(container.querySelector('textPath')).toHaveTextContent('TRAINFYRE')
    })

    it('tells in its tab how they arrive and at what times', async () => {
        provide(KNOWN)
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        await user.click(screen.getByRole('tab', { name: 'Fiabilidad' }))

        expect(rowsOf('Cómo llegan los trenes')).toEqual(['A tiempo5 min o menos6', 'De 5 a 10 min tarde2', 'Más de 15 min tarde1', 'Cancelados1'])
        expect(screen.getByText('De otros 2 trenes no se sabe cómo llegaron y no cuentan. Medido por TrainFyre en la última parada: no es una cifra oficial.')).toBeInTheDocument()
        expect(rowsOf('Los que llegan a tiempo por franja del día')).toEqual(['Madrugada0–6 hNo se sabe', 'Mañana6–12 h83 %5 de 6', 'Tarde12–18 h0 %0 de 4'])
    })

    it.each([
        ['one that is not known', 11, /^De otro tren no se sabe cómo llegó y no cuenta\. Medido/],
        ['none', 12, /^Medido por TrainFyre/],
    ])('counts apart %s', (_name, known, note) => {
        provide({ punctuality: punctuality(arrivals({ known })) })

        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=fiabilidad' })

        expect(screen.getByText(note)).toBeInTheDocument()
    })

    it('says that too few are known instead of giving a figure', () => {
        provide({ punctuality: punctuality(arrivals({ trips: 106, known: 42, onTimePercentage: null, meanLatenessSeconds: null, reliability: null })) })

        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=fiabilidad' })

        expect(screen.getByText('Solo se sabe cómo llegaron 42 de 106 trenes: hace falta al menos la mitad para dar una nota.')).toBeInTheDocument()
        expect(screen.queryByText('Llegan a tiempo')).not.toBeInTheDocument()
        expect(screen.queryByRole('heading', { name: /Por qué tiene/ })).not.toBeInTheDocument()
        expect(screen.queryByRole('list', { name: 'Cómo llegan los trenes' })).not.toBeInTheDocument()
    })

    it('waits for the punctuality, so that the figures do not move', () => {
        provide({ punctualityState: { loading: true } })

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByText('Cargando las estadísticas…')).toBeInTheDocument()
    })

    it.each([['on wide screens', []], ['on phones', [NARROW]]])('shows the rest and offers to retry when the punctuality does not load, %s', async (_name, matching) => {
        viewport(...matching)
        const reload = provide({ punctuality: undefined, punctualityState: { error: 'No llegó.' } })
        const user = userEvent.setup()
        render(<Statistics />, { route: `${OF_LINE}&vista=fiabilidad` })

        expect(screen.getByText('Tiempo afectado')).toBeInTheDocument()
        expect(screen.getByText('No llegó.')).toBeInTheDocument()

        await user.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalled()
    })

    it('on phones it is one of the two figures in view, and its section is open on a line', async () => {
        viewport(NARROW)
        provide(KNOWN)

        render(<Statistics />, { route: OF_LINE })

        expect(screen.getAllByRole('term').map(term => term.textContent)).toEqual(['Incidencias', 'Fiabilidad'])
        expect(screen.getByRole('button', { name: /¿Es fiable\?/ })).toHaveAttribute('aria-expanded', 'true')
        expect(screen.getByRole('button', { name: /¿Cuándo empiezan\?/ })).toHaveAttribute('aria-expanded', 'false')
        expect(rowsOf('Cómo llegan los trenes')).toHaveLength(4)
        expect(rowsOf('Los que llegan a tiempo por franja del día')).toHaveLength(3)
    })

    it('on phones its section is closed on a map', () => {
        viewport(NARROW)
        provide(KNOWN)

        render(<Statistics />, { route: '/estadisticas?periodo=mes' })

        expect(screen.getByRole('button', { name: /¿Qué líneas fallan más\?/ })).toHaveAttribute('aria-expanded', 'true')
        expect(screen.getByRole('button', { name: /¿Es fiable\?/ })).toHaveAttribute('aria-expanded', 'false')
    })

    it('measures the evolution by score, by punctuality and by how late they are', async () => {
        provide({ ...KNOWN, previousPunctuality: punctuality(arrivals({ onTimePercentage: 90, meanLatenessSeconds: 420, reliability: 95 }), { periodStart: '2026-01-01' }) })
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })

        await user.click(screen.getByRole('radio', { name: 'Fiabilidad' }))

        expect(within(screen.getByRole('list', { name: 'Fiabilidad por periodo' })).getByRole('button', { name: /enero de 2026: 95/ })).toBeInTheDocument()

        await user.click(screen.getByRole('radio', { name: 'Puntualidad' }))

        const chart = screen.getByRole('list', { name: 'Puntualidad por periodo' })
        expect(within(chart).getByRole('button', { name: /enero de 2026: 90/ })).toBeInTheDocument()
        // Over the whole, not over the highest one.
        expect([...chart.querySelectorAll<HTMLElement>('[class*="bar"]')].map(bar => bar.style.height)).toEqual(['90%', '60%'])
        expect(screen.getByText(/la media de estos periodos: 75\s%/)).toBeInTheDocument()

        await user.click(screen.getByRole('radio', { name: 'Retraso medio' }))

        expect(within(screen.getByRole('list', { name: 'Retraso medio de los que llegan tarde por periodo' })).getByRole('button', { name: /enero de 2026: 7 min/ })).toBeInTheDocument()
    })

    it('goes back to the incidences when what is measured is not known on what is looked at now', async () => {
        provide()
        const user = userEvent.setup()
        render(<Statistics />, { route: `${OF_LINE}&vista=evolucion` })
        await user.click(screen.getByRole('radio', { name: 'Tiempo afectado' }))

        await user.click(screen.getByRole('button', { name: 'Ver todo el mapa' }))

        expect(screen.getByRole('list', { name: 'Incidencias por periodo' })).toBeInTheDocument()
    })

    it('explains a period of the evolution without punctuality', async () => {
        provide(KNOWN)
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })

        await user.click(screen.getByRole('radio', { name: 'Puntualidad' }))

        expect(screen.getByText(/Una columna discontinua es un periodo del que se conocen muy pocas llegadas\./)).toBeInTheDocument()
    })

    it.each([
        ['announces its load', { loading: true }, 'Cargando las estadísticas…'],
        ['offers to retry it', { error: 'Sin evolución.' }, 'Sin evolución.'],
    ])('%s without losing what is measured', async (_name, punctualitySeries, text) => {
        provide({ ...KNOWN, punctualitySeries })
        const user = userEvent.setup()
        render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=evolucion' })

        await user.click(screen.getByRole('radio', { name: 'Puntualidad' }))

        expect(screen.getByText(text)).toBeInTheDocument()
        expect(screen.getByRole('radio', { name: 'Puntualidad' })).toBeChecked()
    })

    describe('in the ranking of lines', () => {
        async function byReliability(data: Data) {
            provide({ ...KNOWN, ...data })
            const user = userEvent.setup()
            render(<Statistics />, { route: '/estadisticas?periodo=mes&vista=lineas' })
            await user.click(screen.getByRole('radio', { name: 'Menos fiables' }))

            return user
        }

        it('sorts them from the lowest score and names the ones that have none', async () => {
            const user = await byReliability({
                linePunctuality: [
                    punctuality(arrivals(), { lineId: 1 }),
                    punctuality(arrivals({ onTimePercentage: 40, onTime: 4, meanLatenessSeconds: null, reliability: 61 }), { lineId: 2 }),
                    punctuality(arrivals({ known: 1, onTimePercentage: null, reliability: null }), { lineId: 3 }),
                    punctuality(NOTHING_RUNS, { lineId: 9 }),
                ],
            })

            expect(rowsOf('Líneas ordenadas por fiabilidad').map(row => row?.replace(/Ver$/, ''))).toEqual([
                expect.stringMatching(/^L2.*61 de fiabilidad40 % a tiempo$/),
                expect.stringMatching(/^L1.*71 de fiabilidad60 % a tiempo9 min de retraso medio$/),
            ])
            expect(screen.getByText('De L3 no se conocen bastantes trenes para saberlo.')).toBeInTheDocument()

            await user.click(screen.getByRole('button', { name: 'Ver las estadísticas de la línea L2' }))
            expect(sentence('En febrero de 2026, la línea L2')).toBeInTheDocument()
        })

        it('shows no list when it is not known of any', async () => {
            await byReliability({ linePunctuality: [punctuality(UNKNOWN, { lineId: 1 }), punctuality(UNKNOWN, { lineId: 3 })] })

            expect(screen.queryByRole('list', { name: 'Líneas ordenadas por fiabilidad' })).not.toBeInTheDocument()
            expect(screen.getByText('De L1 y L3 no se conocen bastantes trenes para saberlo.')).toBeInTheDocument()
        })

        it('can be sorted by reliability when no line had incidences', async () => {
            await byReliability({ lines: [ofLine(1, 0)], linePunctuality: [punctuality(arrivals(), { lineId: 1 })] })

            expect(rowsOf('Líneas ordenadas por fiabilidad')).toHaveLength(1)
        })

        it.each([
            ['announces the load', { loading: true }, 'Cargando la fiabilidad…'],
            ['offers to retry', { error: 'Sin líneas.' }, 'Sin líneas.'],
        ])('%s', async (_name, linePunctualityState, text) => {
            await byReliability({ linePunctualityState })

            expect(screen.getByText(text)).toBeInTheDocument()
        })

        it('goes back to the affected time on a map whose punctuality is not known', async () => {
            const user = userEvent.setup()
            const query = { mapId: MAP_ID, granularity: 'MONTH', date: '2026-02-01' } as const
            provide({ linePunctuality: [] })
            const { rerender } = render(<LineRanking statistics={[ofLine(1, 60)]} lines={LINES} punctuality={query} onOpen={vi.fn()} />)
            await user.click(screen.getByRole('radio', { name: 'Menos fiables' }))

            rerender(<LineRanking statistics={[ofLine(1, 60)]} lines={LINES} onOpen={vi.fn()} />)

            expect(screen.getByRole('radio', { name: 'Más tiempo afectado' })).toBeChecked()
            expect(rankingList()).toHaveAccessibleName('Líneas ordenadas por tiempo afectado')
        })
    })
})

describe('ColumnChart', () => {
    it('writes in view the value of the highest column and of the chosen one, and the one of all of them for screen readers', () => {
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

    it('marks no column as the highest if all of them are zero', () => {
        render(<ColumnChart label="Vacía" format={String} columns={[{ key: 'a', label: 'A', short: '', value: 0 }]} />)

        expect(screen.getByText('A: 0')).toBeInTheDocument()
    })

    it('makes each column a button when it can be chosen', async () => {
        const onSelect = vi.fn()
        const user = userEvent.setup()
        render(<ColumnChart label="Elegible" format={String} onSelect={onSelect} columns={[{ key: 'a', label: 'A', short: 'a', value: 1, selected: true }, { key: 'b', label: 'B', short: 'b', value: null }]} />)

        expect(screen.getByRole('button', { name: /A: 1/ })).toHaveAttribute('aria-pressed', 'true')

        await user.click(screen.getByRole('button', { name: 'B: sin datos' }))

        expect(onSelect).toHaveBeenCalledWith('b')
    })
})

describe('Breakdown', () => {
    it('only shows the rows with a value and says that there was nothing if all of them are zero', () => {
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

    it('shows only the first ones and unfolds them all on request', async () => {
        const user = userEvent.setup()
        render(<LineRanking statistics={statistics} lines={many} onOpen={vi.fn()} />)

        expect(within(rankingList()).getAllByRole('listitem')).toHaveLength(RANKING_LIMIT)

        await user.click(screen.getByRole('button', { name: `Ver las ${RANKING_LIMIT + 3} líneas` }))

        expect(within(rankingList()).getAllByRole('listitem')).toHaveLength(RANKING_LIMIT + 3)

        await user.click(screen.getByRole('button', { name: 'Ver solo las primeras' }))

        expect(within(rankingList()).getAllByRole('listitem')).toHaveLength(RANKING_LIMIT)
    })

    it('changes the sorting criterion', async () => {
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

    it('says that no line had incidences when all of them are clean', () => {
        render(<LineRanking lines={[line(1, 'A1')]} onOpen={vi.fn()} statistics={[statistic({ lineId: 1 }, { incidenceCount: 0, affectedSeconds: 0 })]} />)

        expect(screen.getByText('Ninguna línea tuvo incidencias en este periodo.')).toBeInTheDocument()
        expect(screen.queryByRole('list', { name: /Líneas ordenadas por/ })).not.toBeInTheDocument()
    })

    it('counts in plural the lines without incidences and leaves out the ones that are not on the map', () => {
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
