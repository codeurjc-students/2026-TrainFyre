import { describe, expect, it } from 'vitest'

import { arrivalRows, commonType, daypartFigures, latenessOf, percentText, rankByPunctuality, toPunctuality, unknownLinesNote, vehicleWord } from '../../src/model'

import type { LineType, NetworkLine, Punctuality, PunctualityFigures, PunctualityResponse } from '../../src/model'

function figures(overrides: Partial<PunctualityFigures> = {}): PunctualityFigures {
    return {
        trips: 10, known: 8, onTime: 5, cancelled: 1, onTimePercentage: 62, meanLatenessSeconds: 540,
        delays: { UP_TO_3: 4, UP_TO_5: 1, UP_TO_10: 1, UP_TO_15: 0, OVER_15: 1 }, ...overrides,
    }
}

function punctuality(lineId: number | null, whole: PunctualityFigures): Punctuality {
    return { mapId: 'm', lineId, granularity: 'DAY', periodStart: '2026-12-31', whole, byDayPart: { EARLY_MORNING: figures({ trips: 0 }), MORNING: whole, AFTERNOON: whole, NIGHT: figures({ trips: 0 }) } }
}

function response(): PunctualityResponse {
    const { meanLatenessSeconds: _, ...known } = figures()
    const whole = { ...known, meanLateness: 'PT9M' }
    const quiet = { ...known, onTimePercentage: null, meanLateness: null }

    return { mapId: 'm', lineId: 3, granularity: 'DAY', periodStart: '2026-12-31', whole, byDayPart: { EARLY_MORNING: quiet, MORNING: whole, AFTERNOON: whole, NIGHT: whole } }
}

describe('toPunctuality', () => {
    it('converts the mean delay to seconds, or leaves it unknown', () => {
        const { lineId, whole, byDayPart } = toPunctuality(response())

        expect(lineId).toBe(3)
        expect(whole).toEqual(figures())
        expect(byDayPart.EARLY_MORNING.meanLatenessSeconds).toBeNull()
    })

    it.each([
        ['without the whole', { whole: undefined }],
        ['without the parts of the day', { byDayPart: undefined }],
        ['without one of them', { byDayPart: { MORNING: response().whole } }],
    ])('rejects a response %s', (_name, broken) => {
        expect(() => toPunctuality({ ...response(), ...broken } as unknown as PunctualityResponse)).toThrow('La API devolvió una puntualidad no válida.')
    })
})

describe('How they arrive', () => {
    it('goes from on time to cancelled', () => {
        expect(arrivalRows(figures()).map(({ label, count }) => [label, count])).toEqual([
            ['A tiempo', 5], ['De 5 a 10 min tarde', 1], ['De 10 a 15 min tarde', 0], ['Más de 15 min tarde', 1], ['Cancelados', 1],
        ])
    })

    it('leaves out the parts of the day in which nothing runs', () => {
        expect(daypartFigures(punctuality(null, figures())).map(({ title, range }) => `${title} ${range}`)).toEqual(['Mañana 6–12 h', 'Tarde 12–18 h'])
    })

    it.each([
        ['the mean delay', figures(), 540],
        ['zero if all of the ones that arrived were on time', figures({ meanLatenessSeconds: null }), 0],
        ['nothing if too few are known', figures({ meanLatenessSeconds: null, onTimePercentage: null }), null],
        ['nothing if none arrived', figures({ meanLatenessSeconds: null, onTimePercentage: 0, known: 2, cancelled: 2 }), null],
    ])('says how late they are: %s', (_name, given, expected) => {
        expect(latenessOf(given)).toBe(expected)
    })
})

describe('rankByPunctuality', () => {
    it('goes from the least to the most punctual, then by how late they are, without the unknown ones', () => {
        const ranked = rankByPunctuality([
            punctuality(7, figures({ onTimePercentage: 90 })),
            punctuality(6, figures({ onTimePercentage: 50, meanLatenessSeconds: null })),
            punctuality(5, figures({ onTimePercentage: 50, meanLatenessSeconds: 300 })),
            punctuality(4, figures({ onTimePercentage: 50, meanLatenessSeconds: 600 })),
            punctuality(1, figures({ onTimePercentage: null })),
        ])

        expect(ranked.map(({ lineId }) => lineId)).toEqual([4, 5, 6, 7])
    })
})

describe('Words', () => {
    it('keeps the percent sign with its number', () => {
        expect(percentText(51)).toBe('51\u00a0%')
    })

    it.each([
        [['C9'], 'De C9 no se conocen bastantes trenes para saberlo.'],
        [['C1', 'C4a', 'C9'], 'De C1, C4a y C9 no se conocen bastantes trenes para saberlo.'],
    ])('names the lines %j that it is not known of', (codes, expected) => {
        expect(unknownLinesNote(codes, 'trenes')).toBe(expected)
    })

    it.each<[LineType[], LineType]>([
        [['RAIL'], 'RAIL'],
        [['BUS', 'RAIL', 'RAIL'], 'RAIL'],
        [['RAIL', 'TRAM'], 'OTHER'],
        [[], 'OTHER'],
    ])('lines of %j run %s', (types, expected) => {
        expect(commonType(types.map(type => ({ type }) as NetworkLine))).toBe(expected)
    })

    it('says one or several', () => {
        expect([vehicleWord(1, 'BUS'), vehicleWord(3, 'BUS')]).toEqual(['autobús', 'autobuses'])
    })
})
