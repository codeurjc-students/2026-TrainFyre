import { describe, expect, it } from 'vitest'

import { searchLines } from '../../src/model'

import type { NetworkLine } from '../../src/model'

function line(shortName: string, longName: string): NetworkLine {
    return { id: Number.parseInt(shortName, 10) || 0, externalId: shortName, shortName, longName, type: 'BUS', color: '004B8D', textColor: 'FFFFFF' }
}

const lines = [
    line('127', 'Cuatro Caminos - Ciudad Universitaria'),
    line('27', 'Embajadores - Plaza de Castilla'),
    line('5', 'Puerta del Sol - Estación de Chamartín'),
    line('N27', 'Cibeles - Aeropuerto'),
    line('E1', 'Línea 27: Atocha - Valdebernardo'),
]

const codes = (query: string) => searchLines(lines, query).map(found => found.shortName)

describe('search of a line by its code or its name', () => {
    it.each([
        ['without text it keeps the order of the network', ' ', ['127', '27', '5', 'N27', 'E1']],
        ['the exact code goes before the ones that contain it', '27', ['27', '127', 'N27']],
        ['the name is searched without accents or capitals', 'CHAMARTIN', ['5']],
        ['every word has to match, in any order', 'castilla embajadores', ['27']],
        ['a typo is tolerated', 'castila', ['27']],
        ['the code and the name can be mixed', '5 sol', ['5']],
        ['nothing is made up when it does not match', 'zaragoza', []],
    ])('%s', (_case, query, expected) => {
        expect(codes(query)).toEqual(expected)
    })
})
