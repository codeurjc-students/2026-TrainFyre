import { describe, expect, it } from 'vitest'

import { normalizeText, searchMaps } from '../../src/model'

import type { TransportMapSummary } from '../../src/model'

function summary(id: string, name: string, country = 'ES', provider = 'seed', externalId = id): TransportMapSummary {
    return { id, provider, externalId, name, timezone: 'Europe/Madrid', country, website: null, lastUpdatedAt: '2026-10-02T00:00:00Z' }
}

const metroMadrid = summary('a', 'Metro de Madrid')
const metroBarcelona = summary('b', 'Metro de Barcelona')
const cercanias = summary('c', 'Cercanías Madrid')
const buses = summary('d', 'Autobuses urbanos', 'PT', 'emt', '77')
const maps = [metroMadrid, metroBarcelona, cercanias, buses]

const ids = (found: TransportMapSummary[]) => found.map(map => map.id)

describe('normalization of the text', () => {
    it.each([
        ['Cercanías', 'cercanias'],
        ['  METRO   de-Madrid ', 'metro de madrid'],
        ['Ñandú', 'nandu'],
        ['', ''],
        ['¿¡!?', ''],
    ])('converts "%s" to "%s"', (input, expected) => {
        expect(normalizeText(input)).toBe(expected)
    })
})

describe('map search', () => {
    it('finds a map with an approximate idea of its name, in any order', () => {
        expect(ids(searchMaps(maps, 'metro madrid'))).toEqual(['a'])
        expect(ids(searchMaps(maps, 'madrid metro'))).toEqual(['a'])
    })

    it('ignores accents and case', () => {
        expect(ids(searchMaps(maps, 'CERCANIAS'))).toEqual(['c'])
        expect(ids(searchMaps(maps, 'cercanías'))).toEqual(['c'])
    })

    it('finds by the start of a word or by a piece of it', () => {
        expect(ids(searchMaps(maps, 'zzzz'))).toEqual([])
        expect(ids(searchMaps(maps, 'barc'))).toEqual(['b'])
        expect(ids(searchMaps(maps, 'celona'))).toEqual(['b'])
    })

    it.each([
        ['one letter too many', 'metroo madrid'],
        ['one letter missing', 'metro madri'],
        ['one letter changed', 'metro madrod'],
    ])('tolerates one typo: %s', (_name, query) => {
        expect(ids(searchMaps(maps, query))).toContain('a')
    })

    it('does not tolerate typos in short words or more than one', () => {
        expect(ids(searchMaps(maps, 'mitro'))).toContain('a')
        expect(ids(searchMaps(maps, 'mxtxo'))).toEqual([])
        expect(ids(searchMaps(maps, 'bus'))).toEqual(['d'])
        expect(ids(searchMaps(maps, 'tub'))).toEqual([])
    })

    it('sorts first the most exact matches and, if equal, by name', () => {
        expect(ids(searchMaps(maps, 'metro'))).toEqual(['b', 'a'])
        expect(ids(searchMaps(maps, 'madrid'))).toEqual(['c', 'a'])
    })

    it('also searches in the country and the provider, but behind the name', () => {
        expect(ids(searchMaps(maps, 'pt'))).toEqual(['d'])
        expect(ids(searchMaps(maps, 'emt'))).toEqual(['d'])
        expect(ids(searchMaps(maps, '77'))).toEqual(['d'])
        expect(ids(searchMaps([summary('x', 'Tranvía', 'ES'), summary('y', 'España')], 'es'))).toEqual(['y', 'x'])
    })

    it('requires every word to appear', () => {
        expect(ids(searchMaps(maps, 'metro sevilla'))).toEqual([])
    })

    it('without text it returns all of them, first the preferred ones and then by name', () => {
        expect(ids(searchMaps(maps, ''))).toEqual(['d', 'c', 'b', 'a'])
        expect(ids(searchMaps(maps, '   ', ['a', 'c']))).toEqual(['a', 'c', 'd', 'b'])
    })

    it('breaks ties by preference when they match equally well', () => {
        expect(ids(searchMaps(maps, 'metro', ['a']))).toEqual(['a', 'b'])
    })
})
