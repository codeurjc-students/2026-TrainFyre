import { describe, expect, it } from 'vitest'

import { sourceGroups, sourcesHeadline } from '../../src/model'

import type { SourceRow, SourceStatus } from '../../src/model'

/** Local time, as the one of whoever looks at the page. */
const NOW = new Date('2027-01-10T12:00:00')
const MINUTE = 60_000
const HOUR = 60 * MINUTE

const ago = (milliseconds: number) => new Date(NOW.getTime() - milliseconds).toISOString()

function source(changes: Partial<SourceStatus> = {}): SourceStatus {
    return { provider: 'renfe', kind: 'ALERTS', lastReadAt: ago(0), lastErrorAt: null, lastError: null, validUntil: null, ...changes }
}

const timetable = (changes: Partial<SourceStatus> = {}) => source({ kind: 'TIMETABLE', validUntil: '2027-01-26', ...changes })

const rowOf = (status: SourceStatus): SourceRow => sourceGroups([status], NOW)[0].rows[0]

describe('the state of a source', () => {
    it.each([
        ['ALERTS', 5 * MINUTE],
        ['VEHICLE_POSITIONS', 5 * MINUTE],
        ['TRIP_UPDATES', 5 * MINUTE],
        ['TIMETABLE', 25 * HOUR],
    ] as const)('%s fails when its last correct reading is older than %i ms', (kind, limit) => {
        expect(rowOf(source({ kind, lastReadAt: ago(limit) })).state).toBe('OK')
        expect(rowOf(source({ kind, lastReadAt: ago(limit + 1) })).state).toBe('FAILING')
    })

    it('fails if it has never been read correctly', () => {
        expect(rowOf(source({ lastReadAt: null, lastErrorAt: ago(0), lastError: 'INVALID' }))).toMatchObject({
            state: 'FAILING', age: 'Nunca se ha leído bien', reason: 'Lo que envía no se puede leer.',
        })
    })

    it.each([
        ['2027-01-09', 'REVIEW', 'Caducó ayer.'],
        ['2026-05-27', 'REVIEW', 'Caducó el 27 may 2026.'],
        ['2027-01-10', 'REVIEW', 'Caduca hoy.'],
        ['2027-01-16', 'REVIEW', 'Caduca el 16 ene.'],
        ['2027-01-17', 'OK', ''],
    ])('a timetable valid until %s is %s', (validUntil, state, reason) => {
        expect(rowOf(timetable({ validUntil }))).toMatchObject({ state, reason })
    })

    it('says until when a timetable is valid, if it is known', () => {
        expect(rowOf(timetable()).note).toBe('Vale hasta el 26 ene.')
        expect(rowOf(timetable({ validUntil: null }))).toMatchObject({ state: 'OK', note: '' })
    })

    it('an incomplete timetable is to be checked, because its complete days are used', () => {
        expect(rowOf(timetable({ lastReadAt: null, validUntil: null, lastErrorAt: ago(7 * MINUTE), lastError: 'INCOMPLETE' }))).toMatchObject({
            state: 'REVIEW', age: 'Leída hace 7 min', reason: 'Llega incompleto.', note: 'Se usan solo los días completos.',
        })
    })

    it('an incomplete timetable also fails if it is not read again', () => {
        expect(rowOf(timetable({ lastReadAt: null, lastErrorAt: ago(26 * HOUR), lastError: 'INCOMPLETE' })).state).toBe('FAILING')
    })

    it('an incomplete timetable is forgotten when a complete one arrives', () => {
        expect(rowOf(timetable({ lastErrorAt: ago(12 * HOUR), lastError: 'INCOMPLETE' }))).toMatchObject({ state: 'OK', reason: '' })
    })

    it('says why it fails and when it was last tried', () => {
        expect(rowOf(source({ lastReadAt: ago(23 * MINUTE), lastErrorAt: ago(0), lastError: 'UNREACHABLE' }))).toMatchObject({
            state: 'FAILING', age: 'Leída hace 23 min', reason: 'El proveedor no responde.', note: 'Último intento: hoy a las 12:00.',
        })
    })

    it('fails without an error if what arrives is always the same', () => {
        expect(rowOf(source({ lastReadAt: ago(HOUR), lastErrorAt: ago(2 * HOUR), lastError: 'UNREACHABLE' }))).toMatchObject({
            state: 'FAILING', reason: 'No llegan datos nuevos.', note: '',
        })
    })

    it('tells the last failure of a source that works again', () => {
        expect(rowOf(source({ lastErrorAt: ago(20 * HOUR), lastError: 'UNREACHABLE' }))).toMatchObject({
            state: 'OK', reason: '', note: 'Último fallo: ayer a las 16:00.',
        })
    })
})

describe('the sources of each provider', () => {
    const all = [
        source({ provider: 'emt-madrid' }),
        source({ provider: 'nuevo' }),
        source({ provider: 'renfe' }),
        timetable({ provider: 'renfe', validUntil: '2026-05-27' }),
        source({ provider: 'renfe', kind: 'VEHICLE_POSITIONS', lastReadAt: ago(HOUR) }),
    ]

    it('put first what needs attention, and name an unknown provider by its identifier', () => {
        const groups = sourceGroups(all, NOW)

        expect(groups.map(group => group.name)).toEqual(['Renfe Cercanías', 'EMT Madrid', 'nuevo'])
        expect(groups[0].rows.map(row => row.name)).toEqual(['Posiciones', 'Mapas y horarios', 'Incidencias'])
    })

    it.each([
        [all.slice(0, 3), 'Todas las fuentes están al día'],
        [all.slice(0, 4), '1 de 4 fuentes por revisar'],
        [all, 'Falla 1 fuente y hay otra por revisar'],
        [[all[4]], 'Falla 1 fuente'],
        [[all[4], all[4], all[3], all[3]], 'Fallan 2 fuentes y hay otras 2 por revisar'],
    ])('are summed up in a sentence', (statuses, headline) => {
        expect(sourcesHeadline(sourceGroups(statuses, NOW))).toBe(headline)
    })
})
