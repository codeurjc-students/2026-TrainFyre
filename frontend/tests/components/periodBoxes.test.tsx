// @vitest-environment jsdom
import { cleanup, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { clearMapCache, clearStatisticsCache, getDailyStatistics, getLinePunctuality, getLineStatistics, getPunctuality, getStatisticRange } from '../../src/api'
import { loadMapBySource } from '../../src/api/client'
import Box from '../../src/Box'
import { render } from './render'

import type { NetworkLine, Punctuality, PunctualityFigures, Statistic, TransportMap } from '../../src/model'

vi.mock('../../src/api/client', async importOriginal => ({ ...await importOriginal<typeof import('../../src/api/client')>(), loadMapBySource: vi.fn() }))
vi.mock('../../src/api/statistics', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/statistics')>(),
    getDailyStatistics: vi.fn(),
    getLinePunctuality: vi.fn(),
    getLineStatistics: vi.fn(),
    getPunctuality: vi.fn(),
    getStatisticRange: vi.fn(),
}))

const line = (id: number) => ({ id, externalId: `C${id}`, shortName: `C${id}`, longName: `Línea ${id}: Norte - Sur ${id}`, type: 'RAIL', color: '952585', textColor: 'FFFFFF' }) as NetworkLine
const map = {
    id: '22222222-2222-4222-8222-222222222201', provider: 'seed', externalId: '1', name: 'Cercanías', timezone: 'Europe/Madrid', country: 'ES', website: null,
    lastUpdatedAt: '2026-10-02T00:00:00Z', bounds: null, lines: [1, 2, 3, 4, 5, 6, 7].map(id => line(id)),
} as TransportMap

function statistic(date: string, incidenceCount: number, lineId: number | null = null): Statistic {
    return {
        mapId: map.id, lineId, granularity: 'DAY', periodStart: date, periodEnd: date,
        metrics: { incidenceCount, countByCause: { MAINTENANCE: incidenceCount }, affectedSeconds: incidenceCount * 3600 },
    } as unknown as Statistic
}

const WHOLE: PunctualityFigures = {
    trips: 120, known: 100, onTime: 66, cancelled: 4, onTimePercentage: 66, meanLatenessSeconds: 900,
    delays: { UP_TO_3: 40, UP_TO_5: 26, UP_TO_10: 10, UP_TO_15: 12, OVER_15: 8 },
    affected: { CRITICAL: 0, HIGH: 0, MODERATE: 0, LOW: 0, INFORMATIONAL: 0 }, servicePercentage: 96, reliability: 81,
}
const UNKNOWN: PunctualityFigures = { ...WHOLE, known: 0, onTime: 0, cancelled: 0, onTimePercentage: null, meanLatenessSeconds: null, reliability: null }

const arrivals = (whole: PunctualityFigures, lineId: number | null = null) => ({ mapId: map.id, lineId, granularity: 'MONTH', periodStart: '2026-12-01', whole }) as Punctuality

const DECEMBER = Array.from({ length: 31 }, (_, index) => statistic(`2026-12-${String(index + 1).padStart(2, '0')}`, index < 3 ? 2 : 0))
const address = (kind: string, rest = '') => `/insertar/${kind}?proveedor=seed&mapa=1${rest}`

/** The figure that goes with a name. */
const valueOf = async (name: string) => (await screen.findByText(name)).nextElementSibling?.textContent

beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'], now: new Date('2027-01-02T10:00:00Z') })
    clearMapCache()
    clearStatisticsCache()
    vi.mocked(loadMapBySource).mockResolvedValue(map)
    vi.mocked(getStatisticRange).mockResolvedValue({ firstDay: '2026-11-01', lastDay: '2027-01-01' })
    vi.mocked(getDailyStatistics).mockResolvedValue(DECEMBER)
    vi.mocked(getLineStatistics).mockResolvedValue(map.lines.map(({ id }) => statistic('2026-12-01', id === 7 ? 0 : id, id)))
    vi.mocked(getPunctuality).mockResolvedValue(arrivals(WHOLE))
    vi.mocked(getLinePunctuality).mockResolvedValue(map.lines.map(({ id }) => arrivals({ ...WHOLE, reliability: 90 - id }, id)))
})

afterEach(() => {
    cleanup()
    vi.resetAllMocks()
    vi.useRealTimers()
})

describe('the box with the summary of a period', () => {
    it('gives the score of a line and what it comes from', async () => {
        render(<Box />, { route: address('resumen', '&linea=C3') })

        expect(await screen.findByRole('heading', { name: '81 de 100 en fiabilidad' })).toBeInTheDocument()
        expect(await valueOf('Trenes a tiempo')).toBe('66\u00a0%')
        expect(await valueOf('Cancelados')).toBe('4 de 120')
        expect(await valueOf('Incidencias')).toBe('6')
        expect(screen.queryByText('Líneas afectadas')).not.toBeInTheDocument()
        expect(screen.getByText('Medido por TrainFyre')).toBeInTheDocument()
    })

    it('says also how many lines of a map were affected', async () => {
        render(<Box />, { route: address('resumen') })

        expect(await valueOf('Líneas afectadas')).toBe('6 de 7')
    })

    it('tells the incidences if there is no score, without talking about it', async () => {
        vi.mocked(getPunctuality).mockResolvedValue(arrivals(UNKNOWN))
        render(<Box />, { route: address('resumen', '&linea=C3') })

        expect(await screen.findByRole('heading', { name: '6 incidencias' })).toBeInTheDocument()
        expect(await valueOf('Días con incidencias')).toBe('3 de 31')
        expect(await valueOf('Tiempo afectado')).toBe('6 h')
        expect(screen.queryByText(/fiabilidad|a tiempo|Cancelados/)).not.toBeInTheDocument()
        expect(screen.getByText('Datos de TrainFyre')).toBeInTheDocument()
    })
})

describe('the box with the punctuality of a period', () => {
    it('says how many arrived on time and how late the others were', async () => {
        render(<Box />, { route: address('puntualidad', '&linea=C3') })

        expect(await screen.findByRole('heading', { name: '66\u00a0% de los trenes a tiempo' })).toBeInTheDocument()
        expect(screen.getByText('Los que llegan tarde, 15 min de media')).toBeInTheDocument()
        expect(within(screen.getByRole('list', { name: 'Cómo llegan los trenes' })).getAllByRole('listitem')).toHaveLength(5)
        expect(screen.getByRole('link', { name: /^Ver en TrainFyre/ })).toHaveAttribute('href', `/estadisticas?mapa=${map.id}&linea=3&periodo=mes&fecha=2026-12-01&vista=fiabilidad`)
    })

    it('does not talk about how late they were if nobody was', async () => {
        vi.mocked(getPunctuality).mockResolvedValue(arrivals({ ...WHOLE, onTime: 100, cancelled: 0, onTimePercentage: 100, meanLatenessSeconds: null }))
        render(<Box />, { route: address('puntualidad') })

        expect(await screen.findByRole('heading', { name: '100\u00a0% de los trenes a tiempo' })).toBeInTheDocument()
        expect(screen.queryByText(/llegan tarde/)).not.toBeInTheDocument()
    })

    it('says that it is not known, instead of giving a figure', async () => {
        vi.mocked(getPunctuality).mockResolvedValue(arrivals(UNKNOWN))
        render(<Box />, { route: address('puntualidad') })

        expect(await screen.findByText('No se sabe cómo llegaron los trenes en este periodo.')).toBeInTheDocument()
    })
})

describe('the box that compares the lines of a map', () => {
    it('has the five least reliable ones, from the worst', async () => {
        render(<Box />, { route: address('comparativa') })

        expect(await screen.findByRole('heading', { name: 'Las líneas menos fiables' })).toBeInTheDocument()

        const rows = within(screen.getByRole('list', { name: 'Las líneas menos fiables' })).getAllByRole('listitem')

        expect(rows.map(row => row.textContent)).toEqual([7, 6, 5, 4, 3].map(id => `C${id}Norte - Sur ${id}${90 - id}`))
        expect(screen.getByRole('link', { name: /^Ver las 7 líneas/ })).toHaveAttribute('href', `/estadisticas?mapa=${map.id}&periodo=mes&fecha=2026-12-01&vista=lineas`)
    })

    it('warns of the lines without a score, which could be the worst', async () => {
        vi.mocked(getLinePunctuality).mockResolvedValue([arrivals(WHOLE, 1), arrivals(UNKNOWN, 2), arrivals(UNKNOWN, 3)])
        render(<Box />, { route: address('comparativa') })

        expect(await screen.findByText('De otras 2 líneas no se sabe bastante para darles nota.')).toBeInTheDocument()
    })

    it('has the ones with most incidences if none has a score', async () => {
        vi.mocked(getLinePunctuality).mockResolvedValue(map.lines.map(({ id }) => arrivals(UNKNOWN, id)))
        render(<Box />, { route: address('comparativa') })

        const list = await screen.findByRole('list', { name: 'Las líneas con más incidencias' })

        expect(within(list).getAllByRole('listitem').map(row => row.textContent)).toEqual([6, 5, 4, 3, 2].map(id => `C${id}Norte - Sur ${id}${id}`))
    })

    it('says that no line had incidences', async () => {
        vi.mocked(getLinePunctuality).mockResolvedValue([])
        vi.mocked(getLineStatistics).mockResolvedValue([statistic('2026-12-01', 0, 1)])
        render(<Box />, { route: address('comparativa') })

        expect(await screen.findByText('Ninguna línea tuvo incidencias en este periodo.')).toBeInTheDocument()
    })
})

it.each(['resumen', 'incidencias', 'puntualidad', 'comparativa'])('the box «%s» lets try again what could not be loaded', async kind => {
    for (const request of [getDailyStatistics, getPunctuality, getLinePunctuality, getLineStatistics]) vi.mocked(request).mockRejectedValue(new Error('Sin respuesta'))
    render(<Box />, { route: address(kind) })

    expect(await screen.findByRole('button', { name: 'Volver a cargar' })).toBeInTheDocument()
})
