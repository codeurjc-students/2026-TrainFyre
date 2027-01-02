import { describe, expect, it } from 'vitest'

import { periodDays, periodDaysLabel, periodRangeLabel, statisticsAddress } from '../../src/model'

import type { Cause, Statistic } from '../../src/model'

function day(date: string, causes: Partial<Record<Cause, number>> = {}, affectedSeconds = 0): Statistic {
    return {
        mapId: 'm',
        lineId: 3,
        granularity: 'DAY',
        periodStart: date,
        periodEnd: date,
        metrics: {
            incidenceCount: Object.values(causes).reduce((sum, count) => sum + count, 0),
            countByCause: { WEATHER: 0, MAINTENANCE: 0, TECHNICAL_PROBLEM: 0, ...causes },
            affectedSeconds,
        },
    } as unknown as Statistic
}

const WEEK = ['2026-12-21', '2026-12-22', '2026-12-23', '2026-12-24', '2026-12-25', '2026-12-26', '2026-12-27']

describe('the days of a period', () => {
    it('says which ones had incidences and adds up what happened', () => {
        const statistics = WEEK.map(date => day(date))

        statistics[0] = day(WEEK[0], { MAINTENANCE: 1 }, 3600)
        statistics[4] = day(WEEK[4], { MAINTENANCE: 2, WEATHER: 1 }, 1800)

        const days = periodDays('WEEK', '2026-12-21', statistics)

        expect(days.marks.map(({ state }) => state)).toEqual(['incidences', 'quiet', 'quiet', 'quiet', 'incidences', 'quiet', 'quiet'])
        expect(days).toMatchObject({ affected: 2, known: 7, incidences: 4, affectedSeconds: 5400, missing: undefined })
        expect(days.cause).toEqual({ cause: 'MAINTENANCE', count: 3, total: 4 })
    })

    it('has every day of the month, and a day without a statistic is not a day without incidences', () => {
        const days = periodDays('MONTH', '2026-12-01', [day('2026-12-30'), day('2026-12-31', { WEATHER: 1 })])

        expect(days.marks).toHaveLength(31)
        expect(days.marks[0]).toEqual({ date: '2026-12-01', state: 'unknown' })
        expect(days).toMatchObject({ affected: 1, known: 2 })
    })

    it.each([
        ['the first ones', ['2026-12-23', '2026-12-24', '2026-12-25', '2026-12-26', '2026-12-27'], 'Solo hay datos desde el 23 de diciembre.'],
        ['the last ones', ['2026-12-21', '2026-12-22'], 'Solo hay datos hasta el 22 de diciembre.'],
        ['both', ['2026-12-23', '2026-12-24'], 'Solo hay datos del 23 de diciembre al 24 de diciembre.'],
        ['both, except one', ['2026-12-23'], 'Solo hay datos del 23 de diciembre.'],
        ['one in the middle', WEEK.filter(date => date !== '2026-12-24'), 'Faltan los datos de 1 día.'],
        ['some in the middle', WEEK.filter(date => date < '2026-12-23' || date > '2026-12-24'), 'Faltan los datos de 2 días.'],
    ])('says which days are missing: %s', (_name, dates, text) => {
        expect(periodDays('WEEK', '2026-12-21', dates.map(date => day(date))).missing).toBe(text)
    })

    it('has no cause if there were no incidences', () => {
        expect(periodDays('WEEK', '2026-12-21', WEEK.map(date => day(date))).cause).toBeUndefined()
    })

    it('counts in words the days that had incidences among the ones that are known', () => {
        const label = (affected: number, known: number) => periodDaysLabel({ affected, known })

        expect([label(7, 31), label(1, 7), label(0, 7), label(1, 1)]).toEqual([
            '7 de 31 días con incidencias', '1 de 7 días con incidencias', 'Ningún día con incidencias', '1 de 1 día con incidencias',
        ])
    })
})

describe('the first and the last day of a period', () => {
    it.each([
        ['MONTH', '2026-12-01', 'Del 1 al 31 de diciembre de 2026'],
        ['WEEK', '2026-12-21', 'Del 21 al 27 de diciembre de 2026'],
        ['WEEK', '2026-11-30', 'Del 30 de noviembre al 6 de diciembre de 2026'],
        ['WEEK', '2026-12-28', 'Del 28 de diciembre de 2026 al 3 de enero de 2027'],
    ] as const)('%s of %s: «%s»', (granularity, start, label) => {
        expect(periodRangeLabel(granularity, start)).toBe(label)
    })
})

describe('the address of some statistics', () => {
    it('opens the same map, line and period that are being looked at', () => {
        expect(statisticsAddress({ mapId: 'm', lineId: 3, granularity: 'MONTH', date: '2026-12-01' })).toBe('/estadisticas?mapa=m&linea=3&periodo=mes&fecha=2026-12-01')
        expect(statisticsAddress({ mapId: 'm', granularity: 'WEEK', date: '2026-12-21' })).toBe('/estadisticas?mapa=m&periodo=semana&fecha=2026-12-21')
        expect(statisticsAddress({ mapId: 'm', granularity: 'WEEK', date: '2026-12-21' }, 'lineas')).toBe('/estadisticas?mapa=m&periodo=semana&fecha=2026-12-21&vista=lineas')
    })
})
