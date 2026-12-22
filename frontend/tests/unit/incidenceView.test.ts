import { describe, expect, it } from 'vitest'

import { activeFilters, emptyFilters, readIncidenceView, writeIncidenceView } from '../../src/model'

const read = (query: string) => readIncidenceView(new URLSearchParams(query))

describe('incidence list in the address', () => {
    it('without parameters it is the list of current ones, without filters and on the first page', () => {
        expect(read('')).toEqual({ filters: emptyFilters, page: 0, onlyActive: true })
    })

    it('reads filters, several lines, the history and the page (which starts at 1 in the address)', () => {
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
        ['gravedad=URGENTE', 'a severity that does not exist'],
        ['causa=toString', 'a cause that does not exist, even if it is an inherited name'],
        ['desde=19-12-2026', 'a date with another format'],
        ['hasta=2026-13-45', 'an impossible date'],
        ['linea=C1', 'lines without a map'],
        ['pagina=0', 'page zero'],
        ['pagina=-2', 'a negative page'],
        ['pagina=1.5', 'a page with decimals'],
        ['pagina=dos', 'a page that is not a number'],
        ['vista=otra', 'an unknown view'],
    ])('%s: ignores %s and leaves the default value', query => {
        expect(read(query)).toEqual({ filters: emptyFilters, page: 0, onlyActive: true })
    })

    it('the default list leaves the address clean', () => {
        expect(writeIncidenceView({ filters: emptyFilters, page: 0, onlyActive: true }).toString()).toBe('')
    })

    it('writing and reading again gives the same', () => {
        const view = read('texto=a b&mapa=10&linea=C1&linea=C4&gravedad=LOW&causa=OTHER&desde=2026-01-01&hasta=2026-01-02&vista=historial&pagina=2')

        expect(readIncidenceView(writeIncidenceView(view))).toEqual(view)
        expect(writeIncidenceView(view).get('pagina')).toBe('2')
    })

    it('counts the filters that are set; several lines count as one', () => {
        expect(activeFilters(emptyFilters)).toBe(0)
        expect(activeFilters({ ...emptyFilters, map: '10', line: ['C1', 'C4'], severity: 'LOW' })).toBe(3)
    })
})
