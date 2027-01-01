import { describe, expect, it } from 'vitest'

import {
    affectedLines,
    closestDay,
    compareResults,
    describeChange,
    formatSeconds,
    formatSecondsShort,
    hourLabel,
    incidencesText,
    isClosed,
    latestPeriod,
    periodEndOf,
    periodLabel,
    ofPeriod,
    periodPhrase,
    periodReference,
    periodsUntil,
    periodStartOf,
    rankLines,
    shiftPeriod,
    shortPeriodLabel,
    stampPeriod,
    averageOf,
    daypartCounts,
    peakDaypart,
    toStatistic,
    topCause,
    whenSummary,
    whySummary,
    comparisonHeadline,
} from '../../src/model'

import type { Granularity, Statistic, StatisticMetrics, StatisticResponse } from '../../src/model'

const MAP_ID = '00000000-0000-4000-8000-000000000001'

function response(overrides: Partial<StatisticResponse> = {}): StatisticResponse {
    return {
        mapId: MAP_ID,
        lineId: null,
        granularity: 'MONTH',
        periodStart: '2026-03-01',
        periodEnd: '2026-03-31',
        metrics: {
            incidenceCount: 5,
            countBySeverity: { CRITICAL: 0, HIGH: 1, MODERATE: 2, LOW: 1, INFORMATIONAL: 1 },
            countByCause: {
                WEATHER: 1, MAINTENANCE: 1, STRIKE: 1, TECHNICAL_PROBLEM: 2,
                MEDICAL_EMERGENCY: 0, POLICE_ACTION: 0, HOLIDAY: 0, OTHER: 0,
            },
            countByStartHour: Array.from({ length: 24 }, (_, hour) => (hour === 8 ? 3 : 0)),
            countByWeekday: [2, 0, 0, 0, 2, 0, 0],
            lastingIncidenceCount: 4,
            totalDuration: 'PT2H',
            longestIncidence: 'PT1H',
            affectedTime: 'PT1H30M',
        },
        ...overrides,
    }
}

function metrics(incidenceCount: number, affectedSeconds: number): StatisticMetrics {
    return { ...toStatistic(response()).metrics, incidenceCount, affectedSeconds }
}

function line(lineId: number, incidenceCount: number, affectedSeconds: number): Statistic {
    return { ...toStatistic(response({ lineId })), metrics: metrics(incidenceCount, affectedSeconds) }
}

describe('toStatistic', () => {
    it('converts the ISO durations to seconds and keeps the rest', () => {
        const statistic = toStatistic(response())

        expect(statistic.metrics.totalSeconds).toBe(7200)
        expect(statistic.metrics.longestSeconds).toBe(3600)
        expect(statistic.metrics.affectedSeconds).toBe(5400)
        expect(statistic.metrics.incidenceCount).toBe(5)
        expect(statistic.metrics.countBySeverity.HIGH).toBe(1)
        expect(statistic.periodStart).toBe('2026-03-01')
        expect(statistic.lineId).toBeNull()
    })

    it.each([
        ['without a map', { mapId: '' }],
        ['with an unknown granularity', { granularity: 'DECADE' as Granularity }],
        ['with a date that is not ISO', { periodStart: '1/3/2026' }],
        ['with an end that is not ISO', { periodEnd: 'marzo' }],
    ])('rejects a statistic %s', (_name, overrides) => {
        expect(() => toStatistic(response(overrides))).toThrow('estadística no válida')
    })

    it('rejects a histogram that does not have 24 hours or 7 days', () => {
        const base = response()

        expect(() => toStatistic({ ...base, metrics: { ...base.metrics, countByStartHour: [0] } })).toThrow('estadística no válida')
        expect(() => toStatistic({ ...base, metrics: { ...base.metrics, countByWeekday: [0, 1] } })).toThrow('estadística no válida')
    })
})

describe('Periods', () => {
    it.each<[Granularity, string, string]>([
        ['DAY', '2026-03-18', '2026-03-18'],
        ['WEEK', '2026-03-18', '2026-03-16'],
        ['WEEK', '2026-03-16', '2026-03-16'],
        ['WEEK', '2026-03-22', '2026-03-16'],
        ['WEEK', '2026-01-01', '2025-12-29'],
        ['MONTH', '2026-03-18', '2026-03-01'],
        ['YEAR', '2026-03-18', '2026-01-01'],
    ])('the %s of %s starts on %s', (granularity, date, expected) => {
        expect(periodStartOf(granularity, date)).toBe(expected)
    })

    it.each<[Granularity, string, string]>([
        ['DAY', '2026-03-18', '2026-03-18'],
        ['WEEK', '2026-03-16', '2026-03-22'],
        ['WEEK', '2025-12-29', '2026-01-04'],
        ['MONTH', '2026-02-01', '2026-02-28'],
        ['MONTH', '2028-02-01', '2028-02-29'],
        ['YEAR', '2026-01-01', '2026-12-31'],
    ])('the %s that starts on %s ends on %s', (granularity, start, expected) => {
        expect(periodEndOf(granularity, start)).toBe(expected)
    })

    it.each<[Granularity, string, number, string]>([
        ['DAY', '2026-03-01', -1, '2026-02-28'],
        ['DAY', '2026-03-18', 3, '2026-03-21'],
        ['WEEK', '2026-03-16', -1, '2026-03-09'],
        ['WEEK', '2025-12-29', 1, '2026-01-05'],
        ['MONTH', '2026-01-01', -1, '2025-12-01'],
        ['MONTH', '2026-03-01', 11, '2027-02-01'],
        ['YEAR', '2026-01-01', -2, '2024-01-01'],
    ])('moves a %s from %s by %i steps to %s', (granularity, start, steps, expected) => {
        expect(shiftPeriod(granularity, start, steps)).toBe(expected)
    })

    it.each([
        ['the last one when the device goes right', '2026-12-26', '2026-12-25'],
        ['the last one when the device is ahead', '2030-01-01', '2026-12-25'],
        ['its own day when it has statistics', '2026-12-20', '2026-12-20'],
        ['the first one when the device is behind', '2026-03-03', '2026-12-16'],
        ['the first one when the date cannot be read', 'NaN-NaN-NaN', '2026-12-16'],
    ])('the closest day with statistics is %s', (_name, day, expected) => {
        expect(closestDay({ firstDay: '2026-12-16', lastDay: '2026-12-25' }, day)).toBe(expected)
    })

    it.each<[Granularity, string, string]>([
        ['DAY', '2026-12-26', '2026-12-25'],
        ['WEEK', '2026-12-26', '2026-12-14'],
        ['MONTH', '2026-12-26', '2026-11-01'],
        ['YEAR', '2026-12-26', '2025-01-01'],
        ['WEEK', '2026-08-31', '2026-08-31'],
        ['MONTH', '2026-08-31', '2026-08-01'],
        ['WEEK', '2024-01-01', '2024-09-30'],
    ])('the latest %s that is over seen from %s starts on %s', (granularity, day, expected) => {
        expect(latestPeriod(granularity, { firstDay: '2024-10-02', lastDay: '2026-12-25' }, day)).toBe(expected)
    })

    it.each<[Granularity, string]>([
        ['MONTH', '2026-12-01'],
        ['YEAR', '2026-01-01'],
    ])('while no %s with statistics is over, the latest one is the first, still in progress', (granularity, expected) => {
        expect(latestPeriod(granularity, { firstDay: '2026-12-16', lastDay: '2026-12-25' }, '2026-12-26')).toBe(expected)
    })

    it('lists the periods that end in one, from the oldest to the most recent', () => {
        expect(periodsUntil('MONTH', '2026-03-01', 4)).toEqual(['2025-12-01', '2026-01-01', '2026-02-01', '2026-03-01'])
        expect(periodsUntil('DAY', '2026-03-01', 1)).toEqual(['2026-03-01'])
    })

    it('knows whether every day of a period has statistics already', () => {
        expect(isClosed('MONTH', '2026-03-01', '2026-03-31')).toBe(true)
        expect(isClosed('MONTH', '2026-03-01', '2026-03-30')).toBe(false)
        expect(isClosed('DAY', '2026-03-22', '2026-03-22')).toBe(true)
        expect(isClosed('DAY', '2026-03-23', '2026-03-22')).toBe(false)
    })

    it('rejects a date that is not ISO', () => {
        expect(() => periodStartOf('DAY', '18/03/2026')).toThrow('Fecha no válida')
    })
})

describe('Period labels', () => {
    it.each<[Granularity, string, string]>([
        ['DAY', '2026-03-18', '18 de marzo de 2026'],
        ['WEEK', '2026-03-16', 'semana del 16 al 22 de marzo de 2026'],
        ['WEEK', '2026-03-30', 'semana del 30 de marzo al 5 de abril de 2026'],
        ['WEEK', '2025-12-29', 'semana del 29 de diciembre de 2025 al 4 de enero de 2026'],
        ['MONTH', '2026-03-01', 'marzo de 2026'],
        ['YEAR', '2026-01-01', '2026'],
    ])('describes the %s that starts on %s', (granularity, start, expected) => {
        expect(periodLabel(granularity, start)).toBe(expected)
    })

    it.each<[Granularity, string, string]>([
        ['DAY', '2026-03-18', '18 mar'],
        ['WEEK', '2026-03-16', '16 mar'],
        ['MONTH', '2026-03-01', 'mar'],
        ['MONTH', '2026-01-01', 'ene 26'],
        ['YEAR', '2026-01-01', '2026'],
    ])('abbreviates the %s that starts on %s', (granularity, start, expected) => {
        expect(shortPeriodLabel(granularity, start)).toBe(expected)
    })

    it.each<[Granularity, string, string]>([
        ['DAY', '2026-12-31', '31 DIC 2026'],
        ['WEEK', '2026-12-21', '21–27 DIC'],
        ['WEEK', '2026-12-28', '28 DIC–3 ENE'],
        ['MONTH', '2026-12-01', 'DIC 2026'],
        ['YEAR', '2026-01-01', '2026'],
    ])('stamps the %s that starts on %s as «%s»', (granularity, start, expected) => {
        expect(stampPeriod(granularity, start)).toBe(expected)
    })
})

describe('Sentence of the period', () => {
    it.each<[Granularity, string, string]>([
        ['DAY', '2026-03-18', 'El 18 de marzo de 2026'],
        ['WEEK', '2026-03-16', 'En la semana del 16 al 22 de marzo de 2026'],
        ['MONTH', '2026-03-01', 'En marzo de 2026'],
        ['YEAR', '2026-01-01', 'En 2026'],
    ])('starts a sentence about the %s that starts on %s', (granularity, start, expected) => {
        expect(periodPhrase(granularity, start)).toBe(expected)
    })
})

describe('Something of a period', () => {
    it.each<[Granularity, string, string]>([
        ['DAY', '2026-03-18', 'del 18 de marzo de 2026'],
        ['WEEK', '2026-03-16', 'de la semana del 16 al 22 de marzo de 2026'],
        ['MONTH', '2026-03-01', 'de marzo de 2026'],
        ['YEAR', '2026-01-01', 'de 2026'],
    ])('joins the preposition with the %s that starts on %s', (granularity, start, expected) => {
        expect(ofPeriod(granularity, start)).toBe(expected)
    })
})

describe('Period as a complement', () => {
    it.each<[Granularity, string, string]>([
        ['DAY', '2026-03-18', 'el 18 de marzo de 2026'],
        ['WEEK', '2026-03-16', 'la semana del 16 al 22 de marzo de 2026'],
        ['MONTH', '2026-03-01', 'marzo de 2026'],
        ['YEAR', '2026-01-01', '2026'],
    ])('refers to the %s that starts on %s', (granularity, start, expected) => {
        expect(periodReference(granularity, start)).toBe(expected)
    })
})

describe('Format', () => {
    it.each([
        [0, '0 min'],
        [20, 'menos de 1 min'],
        [60, '1 min'],
        [2700, '45 min'],
        [7200, '2 h'],
        [9000, '2 h 30 min'],
        [360_000, '100 h'],
    ])('gives %i seconds as «%s»', (seconds, expected) => {
        expect(formatSeconds(seconds)).toBe(expected)
    })

    it.each([
        [0, '0 min'],
        [2700, '45 min'],
        [3600, '1 h'],
        [7200, '2 h'],
        [91_800, '25,5 h'],
        [3700, '1 h'],
    ])('gives %i seconds in a few letters as «%s»', (seconds, expected) => {
        expect(formatSecondsShort(seconds)).toBe(expected)
    })

    it('writes incidences in singular and plural', () => {
        expect(incidencesText(1)).toBe('1 incidencia')
        expect(incidencesText(0)).toBe('0 incidencias')
        expect(incidencesText(3)).toBe('3 incidencias')
    })

    it('writes the hours with two digits', () => {
        expect(hourLabel(8)).toBe('08:00')
        expect(hourLabel(23)).toBe('23:00')
    })
})

describe('Comparison', () => {
    it('subtracts the previous period, by the time that a line was affected', () => {
        expect(compareResults({ statistic: line(1, 5, 7200) }, { statistic: line(1, 3, 9000) })).toEqual({ incidences: 2, affected: -1800 })
    })

    it('subtracts the previous period, by the lines of a map that were affected', () => {
        const day = line(1, 9, 86_400)
        const quiet = line(2, 0, 0)

        expect(compareResults({ statistic: day, lines: [day, day, quiet] }, { statistic: day, lines: [day, quiet, quiet] }))
            .toEqual({ incidences: 0, affected: 1 })
    })

    it('counts as affected only the lines with time affected', () => {
        expect(affectedLines([line(1, 2, 600), line(2, 1, 0), line(3, 0, 0)])).toEqual({ affected: 1, total: 3 })
        expect(affectedLines([])).toEqual({ affected: 0, total: 0 })
    })

    it.each([
        [2, '2 más'],
        [-1, '1 menos'],
        [0, 'igual'],
    ])('describes a change of %i as «%s»', (delta, expected) => {
        expect(describeChange(delta, amount => String(amount))).toBe(expected)
    })
})

describe('Headline of the comparison', () => {
    it.each([
        [{ incidences: 4, affected: -5400 }, 'tiempo afectado', 'Menos tiempo afectado que'],
        [{ incidences: -4, affected: 5400 }, 'tiempo afectado', 'Más tiempo afectado que'],
        [{ incidences: -7, affected: 215 }, 'líneas afectadas', 'Más líneas afectadas que'],
        [{ incidences: -2, affected: 0 }, 'líneas afectadas', 'Menos incidencias que'],
        [{ incidences: 3, affected: 0 }, 'tiempo afectado', 'Más incidencias que'],
        [{ incidences: 0, affected: 0 }, 'tiempo afectado', 'Igual que'],
    ])('of %j in %s says «%s»', (change, measure, expected) => {
        expect(comparisonHeadline(change, measure)).toBe(expected)
    })
})

describe('Part of the day', () => {
    const hours = (counts: Record<number, number>) => Array.from({ length: 24 }, (_, hour) => counts[hour] ?? 0)

    it.each([
        [{ 2: 4, 8: 1 }, 'la madrugada', 'de 0 a 6 h', 4],
        [{ 7: 2, 11: 3, 13: 1 }, 'la mañana', 'de 6 a 12 h', 5],
        [{ 12: 2, 17: 2, 18: 1 }, 'la tarde', 'de 12 a 18 h', 4],
        [{ 18: 1, 23: 4 }, 'la noche', 'de 18 a 24 h', 5],
    ])('gives the part when more than half of them start in %j', (counts, name, range, count) => {
        expect(peakDaypart(hours(counts))).toMatchObject({ name, hours: range, count })
    })

    it('adds the incidences of each part with its label', () => {
        expect(daypartCounts(hours({ 0: 1, 5: 1, 6: 2, 12: 3, 23: 4 })).map(part => [part.title, part.range, part.count])).toEqual([
            ['Madrugada', '0–6 h', 2], ['Mañana', '6–12 h', 2], ['Tarde', '12–18 h', 3], ['Noche', '18–24 h', 4],
        ])
    })

    it.each([
        ['no incidence started', {}],
        ['there are fewer than five', { 20: 4 }],
        ['none has more than half', { 3: 3, 9: 3 }],
    ])('gives no part if %s', (_name, counts) => {
        expect(peakDaypart(hours(counts))).toBeUndefined()
    })
})

describe('Ranking', () => {
    it('sorts by affected time and breaks ties by incidences and by line', () => {
        const ranked = rankLines([line(3, 1, 600), line(1, 5, 600), line(2, 9, 60), line(4, 1, 600)], 'affected')

        expect(ranked.map(statistic => statistic.lineId)).toEqual([1, 3, 4, 2])
    })

    it('sorts by incidences and breaks ties by affected time', () => {
        const ranked = rankLines([line(1, 2, 60), line(2, 9, 10), line(3, 2, 600)], 'incidences')

        expect(ranked.map(statistic => statistic.lineId)).toEqual([2, 3, 1])
    })

    it('puts at the end what is not of a line when everything else ties', () => {
        const ranked = rankLines([line(2, 1, 60), { ...line(1, 1, 60), lineId: null }, { ...line(3, 1, 60), lineId: null }], 'affected')

        expect(ranked.map(statistic => statistic.lineId)).toEqual([null, null, 2])
    })

    it('does not modify the list it receives', () => {
        const original = [line(1, 1, 10), line(2, 2, 20)]

        rankLines(original, 'affected')

        expect(original.map(statistic => statistic.lineId)).toEqual([1, 2])
    })
})

describe('Main cause and summaries', () => {
    const causes = (overrides: Record<string, number> = {}) => ({ WEATHER: 0, MAINTENANCE: 0, STRIKE: 0, TECHNICAL_PROBLEM: 0, MEDICAL_EMERGENCY: 0, POLICE_ACTION: 0, HOLIDAY: 0, OTHER: 0, ...overrides })

    it('gives the cause with most incidences and the total', () => {
        expect(topCause(causes({ STRIKE: 2, TECHNICAL_PROBLEM: 5, OTHER: 1 }))).toEqual({ cause: 'TECHNICAL_PROBLEM', count: 5, total: 8 })
    })

    it('gives the first cause if tied and none if there were none', () => {
        expect(topCause(causes({ STRIKE: 2, WEATHER: 2 }))?.cause).toBe('WEATHER')
        expect(topCause(causes())).toBeUndefined()
    })

    it('summarizes in one line when they start and why they happen', () => {
        const hours = Array.from({ length: 24 }, () => 0)
        hours[15] = 4
        hours[3] = 1

        expect(whenSummary({ ...metrics(5, 600), countByStartHour: hours })).toBe('Sobre todo por la tarde: 4 de 5')
        expect(whySummary({ ...metrics(5, 600), countByCause: causes({ MAINTENANCE: 3, WEATHER: 2 }) })).toBe('Mantenimiento: 3 de 5')
    })

    it.each([
        [[1], 'Solo empezó 1: no basta para ver un patrón'],
        [[1, 3], 'Empezaron 4: muy pocas para ver un patrón'],
        [[3, 0, 3], 'Repartidas a lo largo del día'],
        [[0, 0, 3, 6], 'Sobre todo por la noche: 6 de 9'],
    ])('draws conclusions only with enough incidences: %j is «%s»', (parts, expected) => {
        const hours = Array.from({ length: 24 }, (_, hour) => (hour % 6 === 0 ? parts[hour / 6] ?? 0 : 0))

        expect(whenSummary({ ...metrics(9, 600), countByStartHour: hours })).toBe(expected)
    })

    it('says that there is no data when there was nothing', () => {
        const none = { ...metrics(0, 0), countByStartHour: Array.from({ length: 24 }, () => 0), countByCause: causes() }

        expect(whenSummary(none)).toBe('Ninguna empezó en este periodo')
        expect(whySummary(none)).toBe('No hubo incidencias')
    })
})

describe('Average', () => {
    it('averages the values that exist and does not count the missing ones', () => {
        expect(averageOf([2, null, 4, 6])).toBe(4)
    })

    it('gives no average if there is no value', () => {
        expect(averageOf([])).toBeUndefined()
        expect(averageOf([null, null])).toBeUndefined()
    })
})
