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

describe('paged download of the list', () => {
    it('accumulates the pages, knows the total from the first one and advances the page number', () => {
        const first = appendIncidencePage(EMPTY_STREAM, page([incidence(1), incidence(2)], 3))

        expect(first).toMatchObject({ total: 3, nextPage: 1, complete: false })
        expect(first.rows).toHaveLength(2)

        const second = appendIncidencePage(first, page([incidence(3)], 3, 1))

        expect(second).toMatchObject({ total: 3, nextPage: 2, complete: true })
        expect(second.rows.map(row => row.description.name)).toEqual(['Aviso 1', 'Aviso 2', 'Aviso 3'])
    })

    it('ignores repeated incidences, also within the same page', () => {
        const first = appendIncidencePage(EMPTY_STREAM, page([incidence(1), incidence(1), incidence(2)], 3))
        const second = appendIncidencePage(first, page([incidence(2), incidence(3)], 3, 1))

        expect(second.rows).toHaveLength(3)
        expect(second.complete).toBe(true)
    })

    it('ends with an empty page if everything is already there', () => {
        const done = appendIncidencePage(EMPTY_STREAM, page([], 0))

        expect(done.complete).toBe(true)
        expect(done.rows).toEqual([])
    })

    it('ends without an error if some are deleted while it downloads and a page arrives empty', () => {
        const first = appendIncidencePage(EMPTY_STREAM, page([incidence(1), incidence(2)], 5))
        const second = appendIncidencePage(first, page([], 5, 1))

        expect(second.complete).toBe(true)
        expect(second.rows).toHaveLength(2)
    })

    it('goes on if one arrives while it downloads and the others move to the next page', () => {
        const first = appendIncidencePage(EMPTY_STREAM, page([incidence(2), incidence(3)], 4))
        const moved = appendIncidencePage(first, page([incidence(2), incidence(3)], 6, 1))

        expect(moved).toMatchObject({ nextPage: 2, complete: false })
        expect(appendIncidencePage(moved, page([incidence(4), incidence(5)], 6, 2))).toMatchObject({ complete: true, total: 6 })
    })

    it('rejects a malformed incidence', () => {
        expect(() => appendIncidencePage(EMPTY_STREAM, page([{ id: 'x' } as unknown as Incidence], 1))).toThrow(/incompleta/)
    })
})

describe('stable order of the incidences', () => {
    const low = incidence(1, 'LOW')
    const high = incidence(2, 'HIGH')
    const critical = incidence(3, 'CRITICAL')
    const ids = (items: readonly Incidence[]) => items.map(item => item.id)

    it('without keeping positions, sorts everything again', () => {
        expect(ids(mergeOrder([low.id], [low, high, critical], bySeverityThenRecent, false))).toEqual([critical.id, high.id, low.id])
    })

    it('keeping positions, what was already seen keeps its place and the new data goes behind, sorted among itself', () => {
        const merged = mergeOrder([low.id, high.id], [critical, high, low, incidence(4, 'MODERATE')], bySeverityThenRecent, true)

        expect(ids(merged)).toEqual([low.id, high.id, critical.id, incidence(4).id])
    })

    it('keeping positions, discards what no longer matches', () => {
        expect(ids(mergeOrder([low.id, high.id], [high], bySeverityThenRecent, true))).toEqual([high.id])
    })

    it('keeping positions without anything previous, sorts what there is', () => {
        expect(ids(mergeOrder([], [low, high], bySeverityThenRecent, true))).toEqual([high.id, low.id])
    })
})
