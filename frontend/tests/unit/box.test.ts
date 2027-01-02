import { describe, expect, it } from 'vitest'

import { boxAddress, boxCode, boxKindOf, themeOf } from '../../src/model'

import type { NetworkLine, TransportMap } from '../../src/model'

const map = { provider: 'renfe', externalId: '10', name: 'Renfe Cercanías Madrid' } as TransportMap
const line = { externalId: 'C3', shortName: 'C3' } as NetworkLine

describe('the boxes for other webs', () => {
    it('are only the ones that exist', () => {
        expect(boxKindOf('/insertar/estado')).toBe('estado')
        expect(['/insertar', '/insertar/otro', '/insertar/estado/otro', '/insertar/toString', '/'].map(path => boxKindOf(path))).toEqual(Array.from({ length: 5 }))
    })

    it('have an address with the map, the line if there is one and the theme if it is fixed', () => {
        expect(boxAddress({ kind: 'estado', map })).toBe('/insertar/estado?proveedor=renfe&mapa=10')
        expect(boxAddress({ kind: 'estado', map, line, theme: 'dark' })).toBe('/insertar/estado?proveedor=renfe&mapa=10&linea=C3&tema=oscuro')
    })

    it('follow the theme of the reader unless the address fixes one that exists', () => {
        expect(['tema=oscuro', 'tema=claro', 'tema=rosa', ''].map(query => themeOf(new URLSearchParams(query)))).toEqual(['dark', 'light', undefined, undefined])
    })
})

describe('the code to put a box in another web', () => {
    it('leads to the site that gives it and says what it shows', () => {
        const code = boxCode({ kind: 'estado', map, line }, 'https://trainfyre.live')

        expect(code).toMatch(/^<iframe .*><\/iframe>$/)
        expect(code).toContain('src="https://trainfyre.live/insertar/estado?proveedor=renfe&amp;mapa=10&amp;linea=C3"')
        expect(code).toContain('title="Estado de la línea C3, Renfe Cercanías Madrid"')
        expect(boxCode({ kind: 'estado', map }, 'https://otra.example')).toContain('title="Estado de Renfe Cercanías Madrid"')
    })

    it('stays one element whatever the name of the map is', () => {
        const code = boxCode({ kind: 'estado', map: { ...map, name: '"><script>alert(1)</script>' } }, 'https://trainfyre.live')

        expect(code).not.toContain('<script>')
        expect(code).toContain('title="Estado de &quot;&gt;&lt;script&gt;alert(1)&lt;/script&gt;"')
    })
})
