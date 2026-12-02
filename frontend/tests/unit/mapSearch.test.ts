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

describe('normalización del texto', () => {
    it.each([
        ['Cercanías', 'cercanias'],
        ['  METRO   de-Madrid ', 'metro de madrid'],
        ['Ñandú', 'nandu'],
        ['', ''],
        ['¿¡!?', ''],
    ])('convierte "%s" en "%s"', (input, expected) => {
        expect(normalizeText(input)).toBe(expected)
    })
})

describe('búsqueda de mapas', () => {
    it('encuentra un mapa con una idea aproximada de su nombre, en cualquier orden', () => {
        expect(ids(searchMaps(maps, 'metro madrid'))).toEqual(['a'])
        expect(ids(searchMaps(maps, 'madrid metro'))).toEqual(['a'])
    })

    it('ignora tildes y mayúsculas', () => {
        expect(ids(searchMaps(maps, 'CERCANIAS'))).toEqual(['c'])
        expect(ids(searchMaps(maps, 'cercanías'))).toEqual(['c'])
    })

    it('encuentra por el principio de una palabra o por un trozo de ella', () => {
        expect(ids(searchMaps(maps, 'zzzz'))).toEqual([])
        expect(ids(searchMaps(maps, 'barc'))).toEqual(['b'])
        expect(ids(searchMaps(maps, 'celona'))).toEqual(['b'])
    })

    it.each([
        ['una letra de más', 'metroo madrid'],
        ['una letra de menos', 'metro madri'],
        ['una letra cambiada', 'metro madrod'],
    ])('tolera una errata: %s', (_name, query) => {
        expect(ids(searchMaps(maps, query))).toContain('a')
    })

    it('no tolera erratas en palabras cortas ni más de una', () => {
        expect(ids(searchMaps(maps, 'mitro'))).toContain('a')
        expect(ids(searchMaps(maps, 'mxtxo'))).toEqual([])
        expect(ids(searchMaps(maps, 'bus'))).toEqual(['d'])
        expect(ids(searchMaps(maps, 'tub'))).toEqual([])
    })

    it('ordena primero las coincidencias más exactas y, a igualdad, por nombre', () => {
        expect(ids(searchMaps(maps, 'metro'))).toEqual(['b', 'a'])
        expect(ids(searchMaps(maps, 'madrid'))).toEqual(['c', 'a'])
    })

    it('busca también en el país y en el proveedor, pero detrás del nombre', () => {
        expect(ids(searchMaps(maps, 'pt'))).toEqual(['d'])
        expect(ids(searchMaps(maps, 'emt'))).toEqual(['d'])
        expect(ids(searchMaps(maps, '77'))).toEqual(['d'])
        expect(ids(searchMaps([summary('x', 'Tranvía', 'ES'), summary('y', 'España')], 'es'))).toEqual(['y', 'x'])
    })

    it('exige que aparezcan todas las palabras', () => {
        expect(ids(searchMaps(maps, 'metro sevilla'))).toEqual([])
    })

    it('sin texto devuelve todos, primero los preferidos y luego por nombre', () => {
        expect(ids(searchMaps(maps, ''))).toEqual(['d', 'c', 'b', 'a'])
        expect(ids(searchMaps(maps, '   ', ['a', 'c']))).toEqual(['a', 'c', 'd', 'b'])
    })

    it('desempata por preferencia cuando coinciden igual de bien', () => {
        expect(ids(searchMaps(maps, 'metro', ['a']))).toEqual(['a', 'b'])
    })
})
