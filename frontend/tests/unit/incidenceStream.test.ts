import { describe, expect, it } from 'vitest'

import { EMPTY_STREAM, appendIncidencePage, bySeverityThenRecent, mergeOrder } from '../../src/model'

import type { Incidence, Page, Severity } from '../../src/model'

function incidence(n: number, severity: Severity = 'LOW', timestamp = '2026-12-01T09:00:00Z'): Incidence {
    return {
        id: `00000000-0000-4000-8000-${String(n).padStart(12, '0')}`,
        affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['101'] },
        occurrence: { timestamp, duration: 'PT2H' },
        description: { name: `Aviso ${n}`, summary: 'Resumen' },
        classification: { severity, cause: 'OTHER' },
    }
}

function page(content: Incidence[], totalElements: number, number = 0): Page<Incidence> {
    return { content, page: number, size: 2, totalElements }
}

describe('descarga del listado por páginas', () => {
    it('acumula las páginas, conoce el total desde la primera y avanza el número de página', () => {
        const first = appendIncidencePage(EMPTY_STREAM, page([incidence(1), incidence(2)], 3))

        expect(first).toMatchObject({ total: 3, nextPage: 1, complete: false })
        expect(first.rows).toHaveLength(2)

        const second = appendIncidencePage(first, page([incidence(3)], 3, 1))

        expect(second).toMatchObject({ total: 3, nextPage: 2, complete: true })
        expect(second.rows.map(row => row.description.name)).toEqual(['Aviso 1', 'Aviso 2', 'Aviso 3'])
    })

    it('ignora las incidencias repetidas, también dentro de la misma página', () => {
        const first = appendIncidencePage(EMPTY_STREAM, page([incidence(1), incidence(1), incidence(2)], 3))
        const second = appendIncidencePage(first, page([incidence(2), incidence(3)], 3, 1))

        expect(second.rows).toHaveLength(3)
        expect(second.complete).toBe(true)
    })

    it('termina con una página vacía si ya está todo', () => {
        const done = appendIncidencePage(EMPTY_STREAM, page([], 0))

        expect(done.complete).toBe(true)
        expect(done.rows).toEqual([])
    })

    it('se detiene con error si una página llega vacía y faltan incidencias', () => {
        const first = appendIncidencePage(EMPTY_STREAM, page([incidence(1)], 5))

        expect(() => appendIncidencePage(first, page([], 5, 1))).toThrow(/inconsistente/)
    })

    it('se detiene con error si el servidor repite una página', () => {
        const first = appendIncidencePage(EMPTY_STREAM, page([incidence(1), incidence(2)], 5))

        expect(() => appendIncidencePage(first, page([incidence(1), incidence(2)], 5, 1))).toThrow(/repitió una página/)
    })

    it('rechaza una incidencia mal formada', () => {
        expect(() => appendIncidencePage(EMPTY_STREAM, page([{ id: 'x' } as unknown as Incidence], 1))).toThrow(/incompleta/)
    })
})

describe('orden estable de las incidencias', () => {
    const low = incidence(1, 'LOW')
    const high = incidence(2, 'HIGH')
    const critical = incidence(3, 'CRITICAL')
    const ids = (items: readonly Incidence[]) => items.map(item => item.id)

    it('sin conservar posiciones, ordena todo de nuevo', () => {
        expect(ids(mergeOrder([low.id], [low, high, critical], bySeverityThenRecent, false))).toEqual([critical.id, high.id, low.id])
    })

    it('conservando posiciones, lo que ya se veía mantiene su sitio y lo nuevo va detrás, ordenado entre sí', () => {
        const merged = mergeOrder([low.id, high.id], [critical, high, low, incidence(4, 'MODERATE')], bySeverityThenRecent, true)

        expect(ids(merged)).toEqual([low.id, high.id, critical.id, incidence(4).id])
    })

    it('conservando posiciones, descarta lo que ya no coincide', () => {
        expect(ids(mergeOrder([low.id, high.id], [high], bySeverityThenRecent, true))).toEqual([high.id])
    })

    it('conservando posiciones sin nada previo, ordena lo que hay', () => {
        expect(ids(mergeOrder([], [low, high], bySeverityThenRecent, true))).toEqual([high.id, low.id])
    })
})
