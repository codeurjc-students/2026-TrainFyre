import { describe, expect, it } from 'vitest'

import { lineAddress, readLineAddress } from '../../src/model'

import type { NetworkLine, TransportMap } from '../../src/model'

const map = { provider: 'renfe', externalId: '10' } as TransportMap
const line = { externalId: 'C 4/a' } as NetworkLine

describe('the address of a line', () => {
    it('says the map by its source and the line, and is read back', () => {
        const address = lineAddress(map, line)

        expect(address).toBe('/?proveedor=renfe&mapa=10&linea=C+4%2Fa')
        expect(readLineAddress(new URLSearchParams(address.slice(2)))).toEqual({ provider: 'renfe', mapExternalId: '10', lineExternalId: 'C 4/a' })
    })

    it.each(['', 'proveedor=renfe&mapa=10', 'mapa=10&linea=C4', 'proveedor=renfe&mapa=%20&linea=C4'])('is not one if something is missing: «%s»', query => {
        expect(readLineAddress(new URLSearchParams(query))).toBeUndefined()
    })
})
