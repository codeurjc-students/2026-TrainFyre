import { describe, expect, it } from 'vitest'

import { lineItinerary, stopOnLine } from '../../src/model'

import type { MapStop, MapStops, NetworkLine, StopSequence, TransportMap } from '../../src/model'

function line(id: number): NetworkLine {
    return { id, externalId: `x${id}`, shortName: `L${id}`, longName: 'A - B', type: 'METRO', color: '004B8D', textColor: 'FFFFFF' }
}

const map = { id: 'm', lines: [line(1), line(2), line(3)] } as TransportMap
const L1 = map.lines[0]

const stop = (externalId: string, stationExternalId?: string): MapStop => ({ externalId, stationExternalId, name: `Parada ${externalId}`, latitude: 40, longitude: -3 })
const sequence = (stops: string, headsign?: string): StopSequence => ({ headsign, stopExternalIds: [...stops] })

/** Line 1 with these sequences; the other lines only have the stops that are given. */
function network(stopSequences: StopSequence[], { stops = [...'abcdef'].map(id => stop(id)), all = 'abcdef', others = {} as Record<number, string> } = {}): MapStops {
    return {
        stops,
        lines: [
            { lineId: 1, externalId: 'x1', stopSequences, stopExternalIds: [...all] },
            ...Object.entries(others).map(([lineId, ids]) => ({ lineId: Number(lineId), externalId: `x${lineId}`, stopSequences: [], stopExternalIds: [...ids] })),
        ],
    }
}

const titles = (stops: MapStops) => lineItinerary(stops, map, L1).routes.map(route => route.title)

describe('the routes of a line', () => {
    it('are its sequences, with their stops in order, their name and their place as longitude and latitude', () => {
        const { routes } = lineItinerary(network([sequence('abc', 'Norte')]), map, L1)

        expect(routes).toHaveLength(1)
        expect(routes[0].stops.map(({ id, name }) => [id, name])).toEqual([['a', 'Parada a'], ['b', 'Parada b'], ['c', 'Parada c']])
        expect(routes[0].stops[0].place).toEqual([-3, 40])
    })

    it.each([
        ['what the trains announce', [sequence('abc', 'Norte'), sequence('cba', 'Sur')], ['Hacia Norte', 'Hacia Sur']],
        ['the last stop, if they announce nothing', [sequence('abc'), sequence('cba')], ['Hacia Parada c', 'Hacia Parada a']],
        ['the last stop, if both ways announce the same', [sequence('abc', 'Circular'), sequence('cba', 'Circular')], ['Hacia Parada c', 'Hacia Parada a']],
        ['both ends, if two sections end in the same stop', [sequence('abc'), sequence('fec'), sequence('cba'), sequence('cef')], ['De Parada a a Parada c', 'De Parada f a Parada c', 'De Parada c a Parada a', 'De Parada c a Parada f']],
        ['the first stop after leaving, in a ring', [sequence('abca', 'Anillo'), sequence('acba', 'Anillo')], ['Hacia Parada a por Parada b', 'Hacia Parada a por Parada c']],
    ])('are named by %s', (_name, sequences, expected) => {
        expect(titles(network(sequences))).toEqual(expected)
    })

    it('do not include the stops that the map does not have, nor a sequence that ends up empty', () => {
        const { routes } = lineItinerary(network([sequence('azb'), sequence('z')]), map, L1)

        expect(routes.map(route => route.stops.map(({ id }) => id))).toEqual([['a', 'b']])
    })

    it('are none if the map says nothing about the line', () => {
        expect(lineItinerary({ stops: [], lines: [] }, map, L1)).toEqual({ routes: [], apart: [] })
    })
})

describe('the transfers of a stop', () => {
    const transfers = (stops: MapStops) => lineItinerary(stops, map, L1).routes[0].stops.map(item => item.transfers.map(({ shortName }) => shortName))

    it('are the other lines that stop there, in the order of the map', () => {
        expect(transfers(network([sequence('ab')], { others: { 3: 'a', 2: 'a' } }))).toEqual([['L2', 'L3'], []])
    })

    it('are also the ones that stop in another platform of the same station', () => {
        const stops = [stop('a', 'S'), stop('b'), stop('c', 'S')]

        expect(transfers(network([sequence('ab')], { stops, others: { 2: 'c' } }))).toEqual([['L2'], []])
    })
})

describe('the stops apart', () => {
    it('are the ones of the line that are in none of its routes', () => {
        const { apart } = lineItinerary(network([sequence('abc'), sequence('cbd')], { others: { 2: 'e' } }), map, L1)

        expect(apart.map(({ id }) => id)).toEqual(['e', 'f'])
        expect(apart[0].transfers).toEqual([map.lines[1]])
    })
})

describe('a stop in another line of its map', () => {
    /** Line 1 goes and comes back by other platforms, and some of its trips also stop at `f`. */
    const stops = network([sequence('ab', 'Norte'), sequence('cd', 'Sur')], { stops: [stop('a', 'A'), stop('b'), stop('c', 'A'), stop('d'), stop('e', 'D'), stop('f'), stop('g', 'A'), stop('h')], all: 'abcdf' })
    const itinerary = lineItinerary(stops, map, L1)

    it.each([
        ['the same one, in the route that stops there', 'c', { stopId: 'c', routeIndex: 1 }],
        ['the same one, although only some trips stop there', 'f', { stopId: 'f', routeIndex: 0 }],
        ['another platform of its station', 'g', { stopId: 'a', routeIndex: 0 }],
        ['none, if the line does not go there', 'h', undefined],
        ['none, if nobody knows it', 'z', undefined],
    ])('is %s', (_name, id, expected) => {
        expect(stopOnLine(stops, itinerary, id)).toEqual(expected)
    })
})
