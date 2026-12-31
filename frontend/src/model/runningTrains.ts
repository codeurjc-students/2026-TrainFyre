/** Where the vehicles of a line are now, on its route and on the map. Pure logic: what is not known is left out. */
import { ageLabel } from './datetime'
import { formatSeconds } from './statistics'

import type { LineItinerary, LineRoute, LineStop } from './lineStops'
import type { GeoPath, LineType, RunningTrip } from './types'

/** A vehicle of the line in the direction on screen. */
export interface Train {
    readonly id: string
    readonly status: RunningTrip['status']
    /** The stop where it is or, if it moves, the one it goes to. */
    readonly stop?: LineStop
    /** Where to draw it on the map. */
    readonly place?: readonly [number, number]
    /** Where it goes from there, to know which way it looks. */
    readonly towards?: readonly [number, number]
    /** Its last stop, if it is not the one of the route. */
    readonly destination?: string
    readonly platform?: string | null
    /** Negative if it is early. */
    readonly delaySeconds?: number | null
    readonly seenAt: string
}

/** Follows a trip along a route, always forward: for each stop of the trip, the one of the route, if it is in it. */
function follow(route: LineRoute, ids: readonly string[]): (LineStop | undefined)[] {
    let next = 0

    return ids.map(id => {
        const found = route.stops.findIndex((stop, index) => index >= next && stop.id === id)

        if (found < 0) return undefined

        next = found + 1

        return route.stops[found]
    })
}

/** With only one stop in common there is no direction. */
const MIN_TO_KNOW_THE_WAY = 2

/** Whether a trip goes the way of a route: no other has more of its stops in the same order. If nobody knows it, it goes in all. */
function goesBy(chosen: number, matches: readonly number[]): boolean {
    const best = Math.max(...matches)

    return best < MIN_TO_KNOW_THE_WAY || matches[chosen] === best
}

/** Where to draw it: where it was seen or, if that is not known, the stop where it is. */
function placeOf({ status, latitude, longitude }: RunningTrip, stop: LineStop | undefined): Train['place'] {
    if (typeof latitude === 'number' && typeof longitude === 'number') return [longitude, latitude]

    return status === 'STOPPED' ? stop?.place : undefined
}

/** The vehicles that go the way of a route. Without routes, all of them. */
export function trainsOf(trips: readonly RunningTrip[], { routes, apart }: LineItinerary, routeIndex: number): Train[] {
    const known = new Map([...apart, ...routes.flatMap(route => route.stops)].map(stop => [stop.id, stop]))
    const end = routes[routeIndex]?.stops.at(-1)?.id

    return trips.flatMap(trip => {
        const { tripExternalId, stopExternalIds: ids, status, platform, delaySeconds, seenAt } = trip
        const paths = routes.map(route => follow(route, ids))

        if (routes.length > 0 && !goesBy(routeIndex, paths.map(path => path.filter(Boolean).length))) return []

        // It may not be known at which stop it is: it then has none, before the first one.
        const current = trip.currentStop ?? -1
        const stop = paths[routeIndex]?.[current] ?? apart.find(({ id }) => id === ids[current])
        const next = status === 'STOPPED' ? current + 1 : current
        const last = ids.at(-1) ?? ''

        return [{
            id: tripExternalId,
            status,
            stop,
            place: placeOf(trip, stop),
            towards: known.get(ids[next])?.place,
            destination: last === end ? undefined : known.get(last)?.name,
            platform,
            delaySeconds,
            seenAt,
        }]
    })
}

const SECONDS_PER_MINUTE = 60

/** How late it is, in whole minutes; nothing if it is not known. */
export function delayLabel(seconds: number | null | undefined): string {
    if (typeof seconds !== 'number') return ''

    const minutes = Math.floor(Math.abs(seconds) / SECONDS_PER_MINUTE)

    if (minutes === 0) return 'En hora'

    return `${formatSeconds(minutes * SECONDS_PER_MINUTE)} de ${seconds > 0 ? 'retraso' : 'adelanto'}`
}

function movementLabel({ status, platform }: Train): string {
    if (status === 'STOPPED') return platform ? `Parado en la vía ${platform}` : 'Parado'
    if (status === 'ARRIVING') return platform ? `Llegando por la vía ${platform}` : 'Llegando'

    return 'En camino'
}

const MINUTE_MS = 60_000
/** From here on, a reading is old next to the ones of the rest and it is said. */
const OLD_MS = 2 * MINUTE_MS

/** How old the reading of the vehicle seen the longest ago is. It is always said, so nothing moves when it changes. */
export function seenLabel(trains: readonly Train[], now: number): string {
    const oldest = Math.max(0, ...trains.map(({ seenAt }) => now - Date.parse(seenAt)))

    return `${trains.length === 1 ? 'Visto' : 'Vistos'} hace menos de ${Math.floor(oldest / MINUTE_MS) + 1} min`
}

/** What it does, where it goes if it is not where the rest go, and how old this is if it is no longer of now. */
export function trainLabel(train: Train, now: number): string {
    const age = now - Date.parse(train.seenAt)

    return [
        movementLabel(train),
        train.destination && `a ${train.destination}`,
        age >= OLD_MS && `visto ${ageLabel(age)}`,
    ].filter(Boolean).join(' · ')
}

/** What runs on a line of each type, one and several. */
const VEHICLES: Readonly<Record<LineType, readonly [string, string]>> = {
    TRAM: ['tranvía', 'tranvías'],
    METRO: ['tren', 'trenes'],
    RAIL: ['tren', 'trenes'],
    BUS: ['autobús', 'autobuses'],
    FERRY: ['barco', 'barcos'],
    OTHER: ['vehículo', 'vehículos'],
}

/** «1 tren» or «3 autobuses». */
export function vehicleCount(count: number, type: LineType): string {
    return `${count} ${VEHICLES[type][count === 1 ? 0 : 1]}`
}

type Point = readonly [number, number]

/** The degrees of longitude are shorter than the ones of latitude: a flat plane where both measure the same. */
function flatten([longitude, latitude]: Point, around: number): Point {
    return [longitude * Math.cos(around * Math.PI / 180), latitude]
}

function distanceToSegment([x, y]: Point, [ax, ay]: Point, [bx, by]: Point): number {
    const [dx, dy] = [bx - ax, by - ay]
    const along = Math.max(0, Math.min(1, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)))

    return Math.hypot(x - ax - along * dx, y - ay - along * dy)
}

/**
 * Which way a vehicle looks, in degrees from the north and clockwise: along the stretch of the path that it is on,
 * towards where it goes. Without a path near, straight to there; `undefined` if nothing tells it.
 */
export function bearingOf({ place, towards }: Pick<Train, 'place' | 'towards'>, paths: readonly GeoPath[]): number | undefined {
    if (!place) return undefined

    const flat = (point: Point) => flatten(point, place[1])
    const here = flat(place)
    const there = towards && flat(towards)
    const stretches = paths.flatMap(path => path.slice(1).map((end, index) => [flat(path[index]), flat(end)] as const))
        .filter(([start, end]) => start[0] !== end[0] || start[1] !== end[1])
    const [closest] = stretches
        .map(stretch => ({ stretch, away: distanceToSegment(here, ...stretch) }))
        .sort((a, b) => a.away - b.away)
    const ahead = there && [there[0] - here[0], there[1] - here[1]] as const
    const track = closest && [closest.stretch[1][0] - closest.stretch[0][0], closest.stretch[1][1] - closest.stretch[0][1]] as const
    const way = track ?? ahead

    if (!way) return undefined

    // The path is drawn in one direction, and the vehicle can go in the other.
    const back = track && ahead && track[0] * ahead[0] + track[1] * ahead[1] < 0
    const degrees = Math.atan2(way[0], way[1]) * 180 / Math.PI

    return (degrees + (back ? 180 : 0) + 360) % 360
}
