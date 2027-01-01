import { describe, expect, it } from 'vitest'

import { followedLines, leastReliableFirst, weekText } from '../../src/model'

import type { FollowedLine, LineType, NetworkLine, Punctuality, PunctualityFigures, Statistic, TransportMap } from '../../src/model'

const line = (id: number, type: LineType = 'RAIL'): NetworkLine => ({ id, externalId: String(id), shortName: `C${id}`, longName: `Línea ${id}`, type, color: '004B8D', textColor: 'FFFFFF' })

const map: TransportMap = {
    id: 'm1', provider: 'seed', externalId: '1', name: 'Cercanías', timezone: 'Europe/Madrid', country: 'ES', website: null,
    lastUpdatedAt: '2026-10-02T00:00:00Z', lines: [line(1), line(2), line(3)],
}

function figures(overrides: Partial<PunctualityFigures> = {}): PunctualityFigures {
    return {
        trips: 62, known: 55, onTime: 30, cancelled: 0, onTimePercentage: 54, meanLatenessSeconds: 600,
        delays: { UP_TO_3: 20, UP_TO_5: 10, UP_TO_10: 18, UP_TO_15: 5, OVER_15: 2 },
        affected: { CRITICAL: 0, HIGH: 0, MODERATE: 0, LOW: 0, INFORMATIONAL: 0 }, servicePercentage: 100, reliability: 77, ...overrides,
    }
}

const followed = (overrides: Partial<FollowedLine> = {}): FollowedLine => ({ line: line(1), map, figures: figures(), incidences: 3, ...overrides })

describe('The lines of the alerts of an account', () => {
    it('have their figures and how many incidences they had, if they are known', () => {
        const punctuality = [{ lineId: 2, whole: figures() }, { lineId: 1, whole: figures({ reliability: 90 }) }] as unknown as Punctuality[]
        const statistics = [{ lineId: null, metrics: { incidenceCount: 9 } }, { lineId: 2, metrics: { incidenceCount: 4 } }] as unknown as Statistic[]

        expect(followedLines(map, [2, 3, 99], punctuality, statistics)).toEqual([
            { line: map.lines[1], map, figures: figures(), incidences: 4 },
            { line: map.lines[2], map, figures: undefined, incidences: undefined },
        ])
    })

    it('go from the lowest score to the highest, and then the ones that have none', () => {
        const lines = [undefined, 90, null, 40].map((reliability, index) => followed({
            line: line(index), figures: reliability === undefined ? undefined : figures({ reliability }),
        }))

        expect(leastReliableFirst(lines).map(({ line: { id } }) => id)).toEqual([3, 1, 0, 2])
    })

    it.each<[string, Partial<FollowedLine>, string]>([
        ['its score', { figures: figures({ cancelled: 2 }) }, '54\u00a0% a tiempo · 10 min de retraso medio · 2 cancelados · 3 incidencias'],
        ['a score without trains late nor cancelled', { figures: figures({ onTimePercentage: 100, meanLatenessSeconds: null }), incidences: 0 }, '100\u00a0% a tiempo · 0 incidencias'],
        ['a score with one cancelled and no statistic', { figures: figures({ cancelled: 1, meanLatenessSeconds: null }), incidences: undefined }, '54\u00a0% a tiempo · 1 cancelado'],
        ['that too few are known', { figures: figures({ trips: 106, known: 42, reliability: null }) }, 'Sin nota: solo se sabe cómo llegaron 42 de 106 trenes · 3 incidencias'],
        ['that none is known', { line: line(1, 'BUS'), figures: figures({ known: 0, reliability: null }), incidences: 1 }, 'Sin nota: no se sabe cómo llegan sus autobuses · 1 incidencia'],
        ['that there is nothing of it', { figures: undefined, incidences: undefined }, 'Sin nota: no se sabe cómo llegan sus trenes'],
    ])('explain %s', (_name, overrides, expected) => {
        expect(weekText(followed(overrides))).toBe(expected)
    })
})
