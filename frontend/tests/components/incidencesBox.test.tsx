// @vitest-environment jsdom
import { cleanup, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { ApiError, clearMapCache, clearStatisticsCache, getDailyStatistics, getLineStatistics, getStatisticRange } from '../../src/api'
import { loadMapBySource } from '../../src/api/client'
import Box from '../../src/Box'
import { render } from './render'

import type { NetworkLine, Statistic, TransportMap } from '../../src/model'

vi.mock('../../src/api/client', async importOriginal => ({ ...await importOriginal<typeof import('../../src/api/client')>(), loadMapBySource: vi.fn() }))
vi.mock('../../src/api/statistics', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/statistics')>(),
    getDailyStatistics: vi.fn(),
    getLineStatistics: vi.fn(),
    getStatisticRange: vi.fn(),
}))

const line = { id: 3, externalId: 'C3', shortName: 'C3', longName: 'Chamartín - Aranjuez', type: 'RAIL', color: '952585', textColor: 'FFFFFF' } as NetworkLine
const map = {
    id: '22222222-2222-4222-8222-222222222201', provider: 'seed', externalId: '1', name: 'Cercanías', timezone: 'Europe/Madrid', country: 'ES', website: null,
    lastUpdatedAt: '2026-10-02T00:00:00Z', bounds: null, lines: [line],
} as TransportMap

function statistic(date: string, incidenceCount = 0, lineId: number | null = 3): Statistic {
    return {
        mapId: map.id, lineId, granularity: 'DAY', periodStart: date, periodEnd: date,
        metrics: { incidenceCount, countByCause: { MAINTENANCE: incidenceCount }, affectedSeconds: incidenceCount * 3600 },
    } as unknown as Statistic
}

const december = (incidences: Record<number, number>, from = 1) => Array.from({ length: 32 - from }, (_, index) => {
    const day = from + index

    return statistic(`2026-12-${String(day).padStart(2, '0')}`, incidences[day])
})

const LINE = '/insertar/incidencias?proveedor=seed&mapa=1&linea=C3'
const MAP = '/insertar/incidencias?proveedor=seed&mapa=1&periodo=semana'

beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'], now: new Date('2027-01-02T10:00:00Z') })
    clearMapCache()
    clearStatisticsCache()
    vi.mocked(loadMapBySource).mockResolvedValue(map)
    vi.mocked(getStatisticRange).mockResolvedValue({ firstDay: '2026-11-01', lastDay: '2027-01-01' })
    vi.mocked(getDailyStatistics).mockResolvedValue(december({ 3: 1, 9: 2 }))
    vi.mocked(getLineStatistics).mockResolvedValue([statistic('2026-12-21', 2), statistic('2026-12-21', 0, 4)])
})

afterEach(() => {
    cleanup()
    vi.resetAllMocks()
    vi.useRealTimers()
})

describe('the box with the incidences of a period', () => {
    it('shows the last month that is over: its days, the most repeated cause and the time of a line', async () => {
        render(<Box />, { route: LINE })

        expect(await screen.findByRole('heading', { name: '2 de 31 días con incidencias' })).toBeInTheDocument()
        expect(getDailyStatistics).toHaveBeenCalledWith({ mapId: map.id, lineId: 3, granularity: 'MONTH', date: '2026-12-01' }, expect.anything())
        expect(getLineStatistics).not.toHaveBeenCalled()
        expect(screen.getByText('Del 1 al 31 de diciembre de 2026')).toBeInTheDocument()
        expect(screen.getByRole('img', { name: 'Días con incidencias: 3 y 9' })).toBeInTheDocument()
        expect(screen.getByText('Mantenimiento')).toBeInTheDocument()
        expect(screen.getByText('3 de 3 incidencias')).toBeInTheDocument()
        expect(screen.getByText('3 h')).toBeInTheDocument()
        expect(screen.queryByText('Sin datos')).not.toBeInTheDocument()
        expect(screen.getByRole('link', { name: /^Ver en TrainFyre/ })).toHaveAttribute('href', `/estadisticas?mapa=${map.id}&linea=3&periodo=mes&fecha=2026-12-01`)
    })

    it('shows the last week of a map, with how many lines were affected', async () => {
        vi.mocked(getDailyStatistics).mockResolvedValue(december({ 21: 4 }).slice(20, 27))
        render(<Box />, { route: MAP })

        expect(await screen.findByRole('heading', { name: '1 de 7 días con incidencias' })).toBeInTheDocument()
        expect(await screen.findByText('1 de 2')).toBeInTheDocument()
        expect(screen.queryByText('Tiempo afectado')).not.toBeInTheDocument()
        expect(screen.getByText('lun')).toBeInTheDocument()
    })

    it('says since when there is data if the month is not whole', async () => {
        vi.mocked(getDailyStatistics).mockResolvedValue(december({ 24: 1, 29: 1 }, 23))
        render(<Box />, { route: LINE })

        expect(await screen.findByText('Solo hay datos desde el 23 de diciembre.')).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: '2 de 9 días con incidencias' })).toBeInTheDocument()
        expect(screen.getByText('Sin datos')).toBeInTheDocument()
    })

    it('says that there were no incidences without a cause', async () => {
        vi.mocked(getDailyStatistics).mockResolvedValue(december({}))
        render(<Box />, { route: LINE })

        expect(await screen.findByRole('heading', { name: 'Ningún día con incidencias' })).toBeInTheDocument()
        expect(screen.queryByText('Causa más repetida')).not.toBeInTheDocument()
        expect(screen.getByRole('img', { name: 'Ningún día con incidencias' })).toBeInTheDocument()
    })

    it.each([
        ['the map has no statistics yet', () => vi.mocked(getStatisticRange).mockRejectedValue(new ApiError(404, 'Not found'))],
        ['no day of the period has them', () => vi.mocked(getDailyStatistics).mockResolvedValue([])],
    ])('says that there is no data if %s', async (_name, without) => {
        without()
        render(<Box />, { route: LINE })

        expect(await screen.findByText('Todavía no hay datos de este periodo.')).toBeInTheDocument()
    })
})
