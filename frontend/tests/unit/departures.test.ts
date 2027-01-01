import { describe, expect, it } from 'vitest'

import { departuresOf, departureTexts } from '../../src/model'

import type { Departure, LineDeparture, LineItinerary, LineRoute, LineStop } from '../../src/model'

const stop = (id: string, position = 0): LineStop => ({ position, id, name: `Parada ${id}`, place: [-3, 40], transfers: [] })
const route = (ids: string): LineRoute => ({ title: `Hacia ${ids.at(-1)}`, stops: [...ids].map((id, position) => stop(id, position)) })
const line: LineItinerary = { routes: [route('abcd'), route('dcba')], apart: [stop('x')] }

const departure = (id: string, ids = 'abcd', status: Departure['status'] = 'SCHEDULED'): Departure => ({
    tripExternalId: id, stopExternalIds: [...ids], stop: 1, plannedAt: '2026-12-31T10:00:00Z', expectedAt: '2026-12-31T10:00:00Z', status,
})
const idsOf = (departures: Departure[], routeIndex = 0) => departuresOf(departures, line, routeIndex).map(({ id }) => id)

describe('the next departures in a direction', () => {
    it('are only the ones that go its way', () => {
        const all = [departure('1'), departure('2', 'dcba'), departure('3', 'abc')]

        expect(idsOf(all)).toEqual(['1', '3'])
        expect(idsOf(all, 1)).toEqual(['2'])
    })

    it('are four, and the cancelled ones between them', () => {
        const all = [departure('1'), departure('x', 'abcd', 'CANCELLED'), departure('2'), departure('3'), departure('4'), departure('y', 'abcd', 'CANCELLED'), departure('5')]

        expect(idsOf(all)).toEqual(['1', 'x', '2', '3', '4'])
    })

    it.each([
        ['ends as the route does', 'abcd', undefined],
        ['ends before', 'abc', 'Parada c'],
        ['goes to a stop of only some trips', 'abx', 'Parada x'],
    ])('say their destination only if it is another one: it %s', (_name, ids, destination) => {
        expect(departuresOf([departure('1', ids)], line, 0)[0].destination).toBe(destination)
    })
})

const NOW = Date.parse('2026-12-31T10:00:00Z')

function texts(expectedAt: string, changes: Partial<LineDeparture> = {}, zone = 'Europe/Madrid') {
    return departureTexts({ id: '1', plannedAt: expectedAt, expectedAt, status: 'SCHEDULED', ...changes }, NOW, zone)
}

describe('what is said of a departure', () => {
    it.each([
        ['2026-12-31T09:59:50Z', '10:59', 'Ahora'],
        ['2026-12-31T10:00:59Z', '11:00', 'Ahora'],
        ['2026-12-31T10:01:00Z', '11:01', 'en 1 min'],
        ['2026-12-31T10:59:59Z', '11:59', 'en 59 min'],
        ['2026-12-31T11:00:00Z', '12:00', ''],
    ])('is its hour in the place and, in the next hour, how long is left: %s', (at, time, wait) => {
        expect(texts(at)).toMatchObject({ day: '', time, wait })
    })

    it('is also its day if it is not today', () => {
        expect(texts('2027-01-01T05:05:00Z')).toMatchObject({ day: 'Mañana', time: '06:05', wait: '' })
    })

    it('is not its day if it leaves in the next hour', () => {
        expect(departureTexts({ id: '1', plannedAt: '', expectedAt: '2026-12-31T23:10:00Z', status: 'SCHEDULED' }, Date.parse('2026-12-31T22:50:00Z'), 'Europe/Madrid'))
            .toMatchObject({ day: '', time: '00:10', wait: 'en 20 min' })
    })

    it.each([
        ['late', 'EXPECTED', '2026-12-31T10:03:10Z', '3 min de retraso'],
        ['late by less than a minute', 'EXPECTED', '2026-12-31T10:06:01Z', 'En hora'],
        ['of the timetable', 'SCHEDULED', '2026-12-31T10:07:00Z', 'Según horario'],
        ['that nobody has seen', 'UNCONFIRMED', '2026-12-31T10:07:00Z', 'Sin confirmar'],
    ] as const)('is what is known of one %s', (_name, status, plannedAt, note) => {
        expect(texts('2026-12-31T10:07:00Z', { plannedAt, status }).note).toBe(note)
    })

    it('is that it is cancelled, and then nobody waits for it', () => {
        expect(texts('2026-12-31T10:07:00Z', { status: 'CANCELLED' })).toEqual({ day: '', time: '11:07', wait: '', note: 'Cancelado' })
    })
})
