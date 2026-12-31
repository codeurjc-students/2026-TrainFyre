import { describe, expect, it } from 'vitest'

import { bearingOf, delayLabel, trainLabel, trainsOf, updatedLabel, vehicleCount } from '../../src/model'

import type { LineItinerary, LineRoute, LineStop, RunningTrip, Train } from '../../src/model'

const stop = (id: string, position = 0): LineStop => ({ position, id, name: `Parada ${id}`, place: [id.charCodeAt(0) - 100, 40], transfers: [] })
const route = (ids: string): LineRoute => ({ title: `Hacia ${ids.at(-1)}`, stops: [...ids].map(stop) })

/** A line that goes and comes back, with a branch (`x`, `y`) where only some trips go. */
const line: LineItinerary = { routes: [route('abcd'), route('dcba')], apart: [stop('x'), stop('y')] }

function trip(ids: string, changes: Partial<RunningTrip> = {}): RunningTrip {
    return { tripExternalId: ids, stopExternalIds: [...ids], currentStop: 1, status: 'IN_TRANSIT', latitude: 40.5, longitude: -3.5, seenAt: '2026-12-31T10:00:00Z', ...changes }
}

const train = (changes: Partial<Train> = {}): Train => ({ id: 't', status: 'IN_TRANSIT', seenAt: '2026-12-31T10:00:00Z', ...changes })
const NOW = Date.parse('2026-12-31T10:00:59Z')

describe('the vehicles of a route', () => {
    it('are the ones that go its way, each one in the stop that it goes to', () => {
        const trips = [trip('abcd'), trip('dcba'), trip('bcd')]

        expect(trainsOf(trips, line, 0).map(({ id, stop: at }) => [id, at?.id])).toEqual([['abcd', 'b'], ['bcd', 'c']])
        expect(trainsOf(trips, line, 1).map(({ id }) => id)).toEqual(['dcba'])
    })

    it('are the same stops of the route and not copies, to be found in its list', () => {
        expect(trainsOf([trip('abcd')], line, 0)[0].stop).toBe(line.routes[0].stops[1])
    })

    it.each([
        ['goes to a branch', 'abxy', 0, 'Parada y'],
        ['ends before the last stop', 'abc', 0, 'Parada c'],
        ['ends as the route does', 'abcd', 0, undefined],
        ['ends in a stop that nobody knows', 'abq', 0, undefined],
    ])('say their destination only if it is another one: it %s', (_name, ids, index, destination) => {
        expect(trainsOf([trip(ids)], line, index)[0].destination).toBe(destination)
    })

    it('of a branch are in its stops, which are apart', () => {
        const [found] = trainsOf([trip('abxy', { currentStop: 2 })], line, 0)

        expect(found.stop).toBe(line.apart[0])
    })

    it('in a ring are in the right one of the two times that it passes by a stop', () => {
        const ring: LineItinerary = { routes: [route('abca')], apart: [] }

        expect(trainsOf([trip('abca', { currentStop: 3 })], ring, 0)[0].stop).toBe(ring.routes[0].stops[3])
    })

    it('are in every route if their way is not known, and also if the line has no routes', () => {
        const lost = trip('a', { currentStop: 0 })

        expect(trainsOf([lost], line, 0)).toHaveLength(1)
        expect(trainsOf([lost], line, 1)).toHaveLength(1)
        expect(trainsOf([lost], { routes: [], apart: [stop('a')] }, 0)[0].stop?.id).toBe('a')
    })

    it.each([
        ['where they were seen', {}, [-3.5, 40.5]],
        ['in their stop if they are stopped and their place is not known', { status: 'STOPPED', latitude: null, longitude: null }, [-2, 40]],
        ['nowhere if they move and their place is not known', { latitude: undefined, longitude: undefined }, undefined],
        ['nowhere if they are stopped nobody knows where', { status: 'STOPPED', latitude: null, currentStop: null }, undefined],
    ] as const)('are drawn %s', (_name, changes, place) => {
        expect(trainsOf([trip('abcd', changes)], line, 0)[0].place).toEqual(place)
    })

    it.each([
        ['the stop that they go to', { currentStop: 1 }, [-2, 40]],
        ['the next one if they are stopped', { status: 'STOPPED', currentStop: 1 }, [-1, 40]],
        ['the first one if they are stopped nobody knows where', { status: 'STOPPED', currentStop: null }, [-3, 40]],
        ['nowhere known if they move and their stop is not known', { currentStop: undefined }, undefined],
    ] as const)('look at %s', (_name, changes, towards) => {
        expect(trainsOf([trip('abcd', changes)], line, 0)[0].towards).toEqual(towards)
    })

    it('without stops are not lost: they are only drawn', () => {
        expect(trainsOf([trip('', { currentStop: null })], line, 0)[0]).toMatchObject({ stop: undefined, destination: undefined, place: [-3.5, 40.5] })
    })
})

describe('what is said of a vehicle', () => {
    it.each([
        [null, ''],
        [undefined, ''],
        [0, 'En hora'],
        [59, 'En hora'],
        [-59, 'En hora'],
        [60, '1 min de retraso'],
        [299, '4 min de retraso'],
        [3900, '1 h 5 min de retraso'],
        [-60, '1 min de adelanto'],
    ])('with a delay of %s seconds: «%s»', (seconds, label) => {
        expect(delayLabel(seconds)).toBe(label)
    })

    it.each([
        ['En camino', train({ platform: '3' })],
        ['Llegando', train({ status: 'ARRIVING' })],
        ['Llegando por la vía 2', train({ status: 'ARRIVING', platform: '2' })],
        ['Parado', train({ status: 'STOPPED', platform: null })],
        ['Parado en la vía 1', train({ status: 'STOPPED', platform: '1' })],
        ['En camino · a Parada x', train({ destination: 'Parada x' })],
        ['En camino', train({ seenAt: '2026-12-31T09:59:00Z' })],
        ['En camino · visto hace 3 min', train({ seenAt: '2026-12-31T09:57:30Z' })],
    ])('«%s»', (label, seen) => {
        expect(trainLabel(seen, NOW)).toBe(label)
    })

    it.each([
        ['Actualizado hace menos de 1 min', ['2026-12-31T09:50:00Z', '2026-12-31T10:00:00Z']],
        ['Actualizado hace menos de 2 min', ['2026-12-31T09:59:59Z']],
        // The clock of the device is behind the one of the server.
        ['Actualizado hace menos de 1 min', ['2026-12-31T10:05:00Z']],
    ])('all together, by the one seen the last: «%s»', (label, hours) => {
        expect(updatedLabel(hours.map(seenAt => train({ seenAt })), NOW)).toBe(label)
    })

    it('they are counted by the name of what runs on the line', () => {
        expect(vehicleCount(1, 'RAIL')).toBe('1 tren')
        expect(vehicleCount(3, 'BUS')).toBe('3 autobuses')
    })
})

describe('which way a vehicle looks', () => {
    const north = [[-3, 40], [-3, 40], [-3, 41]] as [number, number][]
    const east = [[-3, 41], [-2, 41]] as [number, number][]

    it.each([
        ['along the path, to the north', { place: [-3.01, 40.5], towards: [-3, 41] }, [north, east], 0],
        ['along the path the other way', { place: [-3.01, 40.5], towards: [-3, 40] }, [north, east], 180],
        ['along the closest stretch', { place: [-2.5, 41.01], towards: [-2, 41] }, [north, east], 90],
        ['as the path goes if its next stop is not known', { place: [-2.5, 41.01] }, [north, east], 90],
        ['straight to its stop without a path', { place: [-3, 40], towards: [-3, 39] }, [], 180],
        ['nowhere without a path or a stop', { place: [-3, 40] }, [], undefined],
        ['nowhere if its place is not known', { towards: [-3, 39] }, [north], undefined],
    ] as const)('%s', (_name, seen, paths, degrees) => {
        const bearing = bearingOf(seen, paths)

        if (degrees === undefined) expect(bearing).toBeUndefined()
        else expect(bearing).toBeCloseTo(degrees)
    })
})
