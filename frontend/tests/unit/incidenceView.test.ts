import { describe, expect, it } from 'vitest'

import { activeFilters, emptyFilters, readIncidenceView, writeIncidenceView } from '../../src/model'

const read = (query: string) => readIncidenceView(new URLSearchParams(query))

describe('listado de incidencias en la dirección', () => {
    it('sin parámetros es la lista de vigentes, sin filtros y en la primera página', () => {
        expect(read('')).toEqual({ filters: emptyFilters, page: 0, onlyActive: true })
    })

    it('lee filtros, varias líneas, el historial y la página (que en la dirección empieza en 1)', () => {
        expect(read('texto=obras&mapa=10&linea=C1&linea=C4&gravedad=HIGH&causa=STRIKE&desde=2026-12-01&hasta=2026-12-19&vista=historial&pagina=3')).toEqual({
            filters: {
                text: 'obras',
                map: '10',
                line: ['C1', 'C4'],
                severity: 'HIGH',
                cause: 'STRIKE',
                from: '2026-12-01',
                to: '2026-12-19',
            },
            page: 2,
            onlyActive: false,
        })
    })

    it.each([
        ['gravedad=URGENTE', 'una gravedad que no existe'],
        ['causa=toString', 'una causa que no existe, aunque sea un nombre heredado'],
        ['desde=19-12-2026', 'una fecha con otro formato'],
        ['hasta=2026-13-45', 'una fecha imposible'],
        ['linea=C1', 'líneas sin mapa'],
        ['pagina=0', 'la página cero'],
        ['pagina=-2', 'una página negativa'],
        ['pagina=1.5', 'una página con decimales'],
        ['pagina=dos', 'una página que no es un número'],
        ['vista=otra', 'una vista desconocida'],
    ])('%s: ignora %s y deja el valor por defecto', query => {
        expect(read(query)).toEqual({ filters: emptyFilters, page: 0, onlyActive: true })
    })

    it('la lista por defecto deja la dirección limpia', () => {
        expect(writeIncidenceView({ filters: emptyFilters, page: 0, onlyActive: true }).toString()).toBe('')
    })

    it('escribir y volver a leer da lo mismo', () => {
        const view = read('texto=a b&mapa=10&linea=C1&linea=C4&gravedad=LOW&causa=OTHER&desde=2026-01-01&hasta=2026-01-02&vista=historial&pagina=2')

        expect(readIncidenceView(writeIncidenceView(view))).toEqual(view)
        expect(writeIncidenceView(view).get('pagina')).toBe('2')
    })

    it('cuenta los filtros puestos; varias líneas cuentan como uno', () => {
        expect(activeFilters(emptyFilters)).toBe(0)
        expect(activeFilters({ ...emptyFilters, map: '10', line: ['C1', 'C4'], severity: 'LOW' })).toBe(3)
    })
})
