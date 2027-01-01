import { describe, expect, it } from 'vitest'

import { dayShare, mapShare } from '../../src/model'

import type { Incidence, NetworkDescription, NetworkLine, TransportMap } from '../../src/model'

const line = (id: number): NetworkLine => ({ id, externalId: String(id), shortName: `L${id}`, longName: `Line ${id}`, type: 'BUS', color: '004B8D', textColor: 'FFFFFF' })

/** A map with `total` lines whose first `affected` ones are affected, and as many others that it does not know. */
function network(affected: number, total: number, unknown = 0): NetworkDescription {
    const lines = Array.from({ length: total }, (_, index) => line(index + 1))

    return {
        map: { id: 'm1', provider: 'seed', externalId: '1', name: 'EMT Madrid', timezone: 'Europe/Madrid', country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z', lines } as TransportMap,
        mapName: 'EMT Madrid',
        lines: [
            ...lines.slice(0, affected).map(known => ({ externalId: known.externalId, label: known.shortName, line: known })),
            ...Array.from({ length: unknown }, (_, index) => ({ externalId: `x${index}`, label: `x${index}` })),
        ],
    }
}

describe('Part of the map', () => {
    it.each([
        ['the percentage and the lines', network(219, 238), '92\u00a0%: 219 de sus 238 líneas'],
        ['a single line', network(1, 9), '11\u00a0%: 1 de sus 9 líneas'],
        ['less than one in a hundred', network(1, 238), 'Menos del 1\u00a0%: 1 de sus 238 líneas'],
        ['almost all, without rounding it up', network(237, 238), '99\u00a0%: 237 de sus 238 líneas'],
        ['all of them', network(9, 9), '100\u00a0%: 9 de sus 9 líneas'],
        ['the only line', network(1, 1), '100\u00a0%: su única línea'],
        ['only the lines that the map knows', network(2, 4, 3), '50\u00a0%: 2 de sus 4 líneas'],
    ])('says %s', (_name, description, expected) => {
        expect(mapShare(description)).toBe(expected)
    })

    it.each([
        ['the map', { ...network(1, 9), map: undefined }],
        ['any of the lines', network(0, 9, 2)],
    ])('says nothing without knowing %s', (_name, description) => {
        expect(mapShare(description)).toBeUndefined()
    })
})

describe('Part of the day', () => {
    const now = new Date('2027-01-01T05:00:00Z')

    function incidence(timestamp: string, duration: string, openEnded = false): Incidence {
        return {
            id: 'i1',
            affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['1'] },
            occurrence: { timestamp, duration, openEnded },
            description: { name: 'Avería', summary: 'Tren averiado' },
            classification: { severity: 'HIGH', cause: 'OTHER' },
        }
    }

    it.each([
        ['it started yesterday', '2026-12-31T20:30:00Z', 'PT11H15M', '36\u00a0%: 8 h 45 min de hoy'],
        ['it ends tomorrow', '2027-01-01T17:00:00Z', 'PT48H', '25\u00a0%: 6 h de hoy'],
        ['it lasts the whole day', '2026-12-30T00:00:00Z', 'P5D', '100\u00a0%: 24 h de hoy'],
        ['it is over within the day', '2027-01-01T01:00:00Z', 'PT1H', '4\u00a0%: 1 h de hoy'],
        ['it is very short', '2027-01-01T01:00:00Z', 'PT10M', 'Menos del 1\u00a0%: 10 min de hoy'],
    ])('only counts today, in the clocks of the map, when %s', (_name, timestamp, duration, expected) => {
        expect(dayShare(incidence(timestamp, duration), network(1, 9).map, now)).toBe(expected)
    })

    it('is known once it is over, although its end was not announced', () => {
        expect(dayShare(incidence('2027-01-01T01:00:00Z', 'PT1H', true), network(1, 9).map, now)).toBe('4\u00a0%: 1 h de hoy')
    })

    it.each([
        ['its end is not known', incidence('2027-01-01T01:00:00Z', 'PT20H', true)],
        ['it has no duration', incidence('2027-01-01T01:00:00Z', 'PT0S')],
        ['it was another day', incidence('2026-12-30T10:00:00Z', 'PT1H')],
        ['it has not started and is for another day', incidence('2027-01-03T10:00:00Z', 'PT1H')],
    ])('says nothing if %s', (_name, shown) => {
        expect(dayShare(shown, network(1, 9).map, now)).toBeUndefined()
    })

    it('uses the offset with which it was stored if the map is not known', () => {
        expect(dayShare(incidence('2027-01-01T01:00:00+01:00', 'PT12H'), undefined, now)).toBe('50\u00a0%: 12 h de hoy')
    })
})
