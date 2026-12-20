import { describe, expect, it } from 'vitest'

import {
    compareMetrics,
    describeChange,
    formatSeconds,
    formatSecondsShort,
    hourLabel,
    incidencesText,
    isClosed,
    lastClosedPeriod,
    peakIndex,
    periodEndOf,
    periodLabel,
    periodPhrase,
    periodReference,
    periodsUntil,
    periodStartOf,
    rankLines,
    shiftPeriod,
    shortPeriodLabel,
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
    it('convierte las duraciones ISO a segundos y conserva el resto', () => {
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
        ['sin mapa', { mapId: '' }],
        ['con una granularidad desconocida', { granularity: 'DECADE' as Granularity }],
        ['con una fecha que no es ISO', { periodStart: '1/3/2026' }],
        ['con un fin que no es ISO', { periodEnd: 'marzo' }],
    ])('rechaza una estadística %s', (_name, overrides) => {
        expect(() => toStatistic(response(overrides))).toThrow('estadística no válida')
    })

    it('rechaza un histograma que no tiene 24 horas o 7 días', () => {
        const base = response()

        expect(() => toStatistic({ ...base, metrics: { ...base.metrics, countByStartHour: [0] } })).toThrow('estadística no válida')
        expect(() => toStatistic({ ...base, metrics: { ...base.metrics, countByWeekday: [0, 1] } })).toThrow('estadística no válida')
    })
})

describe('Periodos', () => {
    it.each<[Granularity, string, string]>([
        ['DAY', '2026-03-18', '2026-03-18'],
        ['WEEK', '2026-03-18', '2026-03-16'],
        ['WEEK', '2026-03-16', '2026-03-16'],
        ['WEEK', '2026-03-22', '2026-03-16'],
        ['WEEK', '2026-01-01', '2025-12-29'],
        ['MONTH', '2026-03-18', '2026-03-01'],
        ['YEAR', '2026-03-18', '2026-01-01'],
    ])('el %s de %s empieza el %s', (granularity, date, expected) => {
        expect(periodStartOf(granularity, date)).toBe(expected)
    })

    it.each<[Granularity, string, string]>([
        ['DAY', '2026-03-18', '2026-03-18'],
        ['WEEK', '2026-03-16', '2026-03-22'],
        ['WEEK', '2025-12-29', '2026-01-04'],
        ['MONTH', '2026-02-01', '2026-02-28'],
        ['MONTH', '2028-02-01', '2028-02-29'],
        ['YEAR', '2026-01-01', '2026-12-31'],
    ])('el %s que empieza el %s termina el %s', (granularity, start, expected) => {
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
    ])('desplaza un %s desde %s en %i pasos hasta %s', (granularity, start, steps, expected) => {
        expect(shiftPeriod(granularity, start, steps)).toBe(expected)
    })

    it.each<[Granularity, string, string]>([
        ['DAY', '2026-03-23', '2026-03-22'],
        ['WEEK', '2026-03-23', '2026-03-16'],
        ['WEEK', '2026-03-22', '2026-03-09'],
        ['MONTH', '2026-04-01', '2026-03-01'],
        ['MONTH', '2026-03-31', '2026-02-01'],
        ['YEAR', '2026-01-01', '2025-01-01'],
    ])('el último %s cerrado en %s empieza el %s', (granularity, today, expected) => {
        expect(lastClosedPeriod(granularity, today)).toBe(expected)
    })

    it('lista los periodos que terminan en uno, del más antiguo al más reciente', () => {
        expect(periodsUntil('MONTH', '2026-03-01', 4)).toEqual(['2025-12-01', '2026-01-01', '2026-02-01', '2026-03-01'])
        expect(periodsUntil('DAY', '2026-03-01', 1)).toEqual(['2026-03-01'])
    })

    it('sabe si un periodo ha terminado antes de hoy', () => {
        expect(isClosed('MONTH', '2026-03-01', '2026-04-01')).toBe(true)
        expect(isClosed('MONTH', '2026-03-01', '2026-03-31')).toBe(false)
        expect(isClosed('DAY', '2026-03-22', '2026-03-23')).toBe(true)
        expect(isClosed('DAY', '2026-03-23', '2026-03-23')).toBe(false)
    })

    it('rechaza una fecha que no es ISO', () => {
        expect(() => periodStartOf('DAY', '18/03/2026')).toThrow('Fecha no válida')
    })
})

describe('Etiquetas de periodo', () => {
    it.each<[Granularity, string, string]>([
        ['DAY', '2026-03-18', '18 de marzo de 2026'],
        ['WEEK', '2026-03-16', 'semana del 16 al 22 de marzo de 2026'],
        ['WEEK', '2026-03-30', 'semana del 30 de marzo al 5 de abril de 2026'],
        ['WEEK', '2025-12-29', 'semana del 29 de diciembre de 2025 al 4 de enero de 2026'],
        ['MONTH', '2026-03-01', 'marzo de 2026'],
        ['YEAR', '2026-01-01', '2026'],
    ])('describe el %s que empieza el %s', (granularity, start, expected) => {
        expect(periodLabel(granularity, start)).toBe(expected)
    })

    it.each<[Granularity, string, string]>([
        ['DAY', '2026-03-18', '18 mar'],
        ['WEEK', '2026-03-16', '16 mar'],
        ['MONTH', '2026-03-01', 'mar'],
        ['MONTH', '2026-01-01', 'ene 26'],
        ['YEAR', '2026-01-01', '2026'],
    ])('abrevia el %s que empieza el %s', (granularity, start, expected) => {
        expect(shortPeriodLabel(granularity, start)).toBe(expected)
    })
})

describe('Frase del periodo', () => {
    it.each<[Granularity, string, string]>([
        ['DAY', '2026-03-18', 'El 18 de marzo de 2026'],
        ['WEEK', '2026-03-16', 'En la semana del 16 al 22 de marzo de 2026'],
        ['MONTH', '2026-03-01', 'En marzo de 2026'],
        ['YEAR', '2026-01-01', 'En 2026'],
    ])('empieza una frase sobre el %s que empieza el %s', (granularity, start, expected) => {
        expect(periodPhrase(granularity, start)).toBe(expected)
    })
})

describe('Periodo como complemento', () => {
    it.each<[Granularity, string, string]>([
        ['DAY', '2026-03-18', 'el 18 de marzo de 2026'],
        ['WEEK', '2026-03-16', 'la semana del 16 al 22 de marzo de 2026'],
        ['MONTH', '2026-03-01', 'marzo de 2026'],
        ['YEAR', '2026-01-01', '2026'],
    ])('refiere el %s que empieza el %s', (granularity, start, expected) => {
        expect(periodReference(granularity, start)).toBe(expected)
    })
})

describe('Formato', () => {
    it.each([
        [0, '0 min'],
        [20, 'menos de 1 min'],
        [60, '1 min'],
        [2700, '45 min'],
        [7200, '2 h'],
        [9000, '2 h 30 min'],
        [360_000, '100 h'],
    ])('da %i segundos como «%s»', (seconds, expected) => {
        expect(formatSeconds(seconds)).toBe(expected)
    })

    it.each([
        [0, '0 min'],
        [2700, '45 min'],
        [3600, '1 h'],
        [7200, '2 h'],
        [91_800, '25,5 h'],
        [3700, '1 h'],
    ])('da %i segundos en pocas letras como «%s»', (seconds, expected) => {
        expect(formatSecondsShort(seconds)).toBe(expected)
    })

    it('escribe incidencias en singular y plural', () => {
        expect(incidencesText(1)).toBe('1 incidencia')
        expect(incidencesText(0)).toBe('0 incidencias')
        expect(incidencesText(3)).toBe('3 incidencias')
    })

    it('escribe las horas con dos cifras', () => {
        expect(hourLabel(8)).toBe('08:00')
        expect(hourLabel(23)).toBe('23:00')
    })
})

describe('Comparación', () => {
    it('resta el periodo anterior', () => {
        expect(compareMetrics(metrics(5, 7200), metrics(3, 9000))).toEqual({ incidences: 2, affectedSeconds: -1800 })
    })

    it.each([
        [2, '2 más'],
        [-1, '1 menos'],
        [0, 'igual'],
    ])('describe un cambio de %i como «%s»', (delta, expected) => {
        expect(describeChange(delta, amount => String(amount))).toBe(expected)
    })
})

describe('Titular de la comparación', () => {
    it.each([
        [metrics(9, 600), metrics(5, 6000), 'Menos tiempo afectado que'],
        [metrics(5, 6000), metrics(9, 600), 'Más tiempo afectado que'],
        [metrics(3, 600), metrics(5, 600), 'Menos incidencias que'],
        [metrics(8, 600), metrics(5, 600), 'Más incidencias que'],
        [metrics(5, 600), metrics(5, 600), 'Igual que'],
    ])('dice qué se compara y da %#: %s', (current, previous, expected) => {
        expect(comparisonHeadline(current, previous)).toBe(expected)
    })
})

describe('Franja del día', () => {
    const hours = (counts: Record<number, number>) => Array.from({ length: 24 }, (_, hour) => counts[hour] ?? 0)

    it.each([
        [{ 2: 4, 8: 1 }, 'la madrugada', 'de 0 a 6 h', 4],
        [{ 7: 2, 11: 3, 13: 1 }, 'la mañana', 'de 6 a 12 h', 5],
        [{ 12: 2, 17: 2, 18: 1 }, 'la tarde', 'de 12 a 18 h', 4],
        [{ 18: 1, 23: 4 }, 'la noche', 'de 18 a 24 h', 5],
        [{ 3: 2, 9: 2 }, 'la madrugada', 'de 0 a 6 h', 2],
    ])('da la franja con más incidencias en %j', (counts, name, range, count) => {
        expect(peakDaypart(hours(counts))).toMatchObject({ name, hours: range, count })
    })

    it('suma las incidencias de cada franja con su rótulo', () => {
        expect(daypartCounts(hours({ 0: 1, 5: 1, 6: 2, 12: 3, 23: 4 })).map(part => [part.title, part.range, part.count])).toEqual([
            ['Madrugada', '0–6 h', 2], ['Mañana', '6–12 h', 2], ['Tarde', '12–18 h', 3], ['Noche', '18–24 h', 4],
        ])
    })

    it('no da franja si no empezó ninguna incidencia', () => {
        expect(peakDaypart(hours({}))).toBeUndefined()
    })
})

describe('Ranking y picos', () => {
    it('ordena por tiempo afectado y desempata por incidencias y por línea', () => {
        const ranked = rankLines([line(3, 1, 600), line(1, 5, 600), line(2, 9, 60), line(4, 1, 600)], 'affected')

        expect(ranked.map(statistic => statistic.lineId)).toEqual([1, 3, 4, 2])
    })

    it('ordena por incidencias y desempata por tiempo afectado', () => {
        const ranked = rankLines([line(1, 2, 60), line(2, 9, 10), line(3, 2, 600)], 'incidences')

        expect(ranked.map(statistic => statistic.lineId)).toEqual([2, 3, 1])
    })

    it('pone al final lo que no es de una línea cuando todo lo demás empata', () => {
        const ranked = rankLines([line(2, 1, 60), { ...line(1, 1, 60), lineId: null }, { ...line(3, 1, 60), lineId: null }], 'affected')

        expect(ranked.map(statistic => statistic.lineId)).toEqual([null, null, 2])
    })

    it('no modifica la lista que recibe', () => {
        const original = [line(1, 1, 10), line(2, 2, 20)]

        rankLines(original, 'affected')

        expect(original.map(statistic => statistic.lineId)).toEqual([1, 2])
    })

    it('encuentra el valor más alto o ninguno si todo es cero', () => {
        expect(peakIndex([0, 3, 1, 3])).toBe(1)
        expect(peakIndex([0, 0, 0])).toBe(-1)
    })
})

describe('Causa principal y resúmenes', () => {
    const causes = (overrides: Record<string, number> = {}) => ({ WEATHER: 0, MAINTENANCE: 0, STRIKE: 0, TECHNICAL_PROBLEM: 0, MEDICAL_EMERGENCY: 0, POLICE_ACTION: 0, HOLIDAY: 0, OTHER: 0, ...overrides })

    it('da la causa con más incidencias y el total', () => {
        expect(topCause(causes({ STRIKE: 2, TECHNICAL_PROBLEM: 5, OTHER: 1 }))).toEqual({ cause: 'TECHNICAL_PROBLEM', count: 5, total: 8 })
    })

    it('da la primera causa si empatan y ninguna si no hubo', () => {
        expect(topCause(causes({ STRIKE: 2, WEATHER: 2 }))?.cause).toBe('WEATHER')
        expect(topCause(causes())).toBeUndefined()
    })

    it('resume en una línea cuándo empiezan y por qué ocurren', () => {
        const hours = Array.from({ length: 24 }, () => 0)
        hours[15] = 4
        hours[3] = 1

        expect(whenSummary({ ...metrics(5, 600), countByStartHour: hours })).toBe('Sobre todo por la tarde: 4 de 5')
        expect(whySummary({ ...metrics(5, 600), countByCause: causes({ MAINTENANCE: 3, WEATHER: 2 }) })).toBe('Mantenimiento: 3 de 5')
    })

    it('dice que no hay datos cuando no hubo nada', () => {
        const none = { ...metrics(0, 0), countByStartHour: Array.from({ length: 24 }, () => 0), countByCause: causes() }

        expect(whenSummary(none)).toBe('Ninguna empezó con duración')
        expect(whySummary(none)).toBe('No hubo incidencias')
    })
})

describe('Media', () => {
    it('promedia los valores que existen y no cuenta los que faltan', () => {
        expect(averageOf([2, null, 4, 6])).toBe(4)
    })

    it('no da media si no hay ningún valor', () => {
        expect(averageOf([])).toBeUndefined()
        expect(averageOf([null, null])).toBeUndefined()
    })
})
