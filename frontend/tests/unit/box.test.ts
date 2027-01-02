import { describe, expect, it } from 'vitest'

import { boxAddress, boxCode, boxKindOf, boxTitle, guideAddress, offeredKinds, readBoxOptions } from '../../src/model'

import type { NetworkLine, TransportMap } from '../../src/model'

const map = { provider: 'renfe', externalId: '10', name: 'Renfe Cercanías Madrid' } as TransportMap
const line = { externalId: 'C3', shortName: 'C3' } as NetworkLine

describe('the boxes for other webs', () => {
    it('are only the ones that exist', () => {
        const kinds = ['estado', 'resumen', 'incidencias', 'puntualidad', 'comparativa']

        expect(kinds.map(kind => boxKindOf(`/insertar/${kind}`))).toEqual(kinds)
        expect(['/insertar', '/insertar/otro', '/insertar/estado/otro', '/insertar/toString', '/'].map(path => boxKindOf(path))).toEqual(Array.from({ length: 5 }))
    })

    it('have an address with the map, the line if there is one and the theme if it is fixed', () => {
        expect(boxAddress({ kind: 'estado', map })).toBe('/insertar/estado?proveedor=renfe&mapa=10')
        expect(boxAddress({ kind: 'estado', map, line, theme: 'dark' })).toBe('/insertar/estado?proveedor=renfe&mapa=10&linea=C3&tema=oscuro')
    })

    it('say which period they are of only if they are of one, and never a date', () => {
        expect(boxAddress({ kind: 'incidencias', map, period: 'WEEK' })).toBe('/insertar/incidencias?proveedor=renfe&mapa=10&periodo=semana')
        expect(boxAddress({ kind: 'incidencias', map })).toBe('/insertar/incidencias?proveedor=renfe&mapa=10&periodo=mes')
        expect(boxAddress({ kind: 'estado', map, period: 'WEEK' })).toBe('/insertar/estado?proveedor=renfe&mapa=10')
    })

    it('read their theme and their period: the ones of the reader and of the last month unless the address says another that exists', () => {
        const read = (query: string) => readBoxOptions(new URLSearchParams(query))

        expect(['tema=oscuro', 'tema=claro', 'tema=rosa', ''].map(query => read(query).theme)).toEqual(['dark', 'light', undefined, undefined])
        expect(['periodo=semana', 'periodo=mes', 'periodo=anio', ''].map(query => read(query).period)).toEqual(['WEEK', 'MONTH', 'MONTH', 'MONTH'])
        expect(['recuadro=incidencias', 'recuadro=otro', ''].map(query => read(query).kind)).toEqual(['incidencias', 'estado', 'estado'])
    })

    it('are offered only if there is something to show in them', () => {
        expect(offeredKinds({ ofLine: false, arrivals: true })).toEqual(['estado', 'resumen', 'incidencias', 'puntualidad', 'comparativa'])
        expect(offeredKinds({ ofLine: true, arrivals: true })).not.toContain('comparativa')
        expect(offeredKinds({ ofLine: false, arrivals: false })).not.toContain('puntualidad')
    })

    it('have a guide that opens with what is already chosen', () => {
        expect(guideAddress({ kind: 'incidencias', map, line, period: 'WEEK', theme: 'light' })).toBe('/insertar?recuadro=incidencias&proveedor=renfe&mapa=10&linea=C3&tema=claro&periodo=semana')
    })
})

describe('the code to put a box in another web', () => {
    it('leads to the site that gives it and says what it shows', () => {
        const code = boxCode({ kind: 'estado', map, line }, 'https://trainfyre.live')

        expect(code).toMatch(/^<iframe .*><\/iframe>$/)
        expect(code).toContain('src="https://trainfyre.live/insertar/estado?proveedor=renfe&amp;mapa=10&amp;linea=C3"')
        expect(code).toContain('title="Estado de la línea C3, Renfe Cercanías Madrid"')
        expect(boxTitle({ kind: 'estado', map })).toBe('Estado de Renfe Cercanías Madrid')
        expect(boxTitle({ kind: 'incidencias', map, line })).toBe('Incidencias de la línea C3, Renfe Cercanías Madrid')
        expect(boxTitle({ kind: 'comparativa', map })).toBe('Comparativa de las líneas de Renfe Cercanías Madrid')
    })

    it('stays one element whatever the name of the map is', () => {
        const code = boxCode({ kind: 'estado', map: { ...map, name: '"><script>alert(1)</script>' } }, 'https://trainfyre.live')

        expect(code).not.toContain('<script>')
        expect(code).toContain('title="Estado de &quot;&gt;&lt;script&gt;alert(1)&lt;/script&gt;"')
    })
})
