/** Where the vehicles of a line are now, on its route and on the map. Pure logic: what is not known is left out. */
import { ageLabel } from './datetime'
import { knownStops, wayOf } from './lineWay'
import { formatSeconds } from './statistics'

import type { LineItinerary, LineStop } from './lineStops'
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

/** Where to draw it: where it was seen or, if that is not known, the stop where it is. */
function placeOf({ status, latitude, longitude }: RunningTrip, stop: LineStop | undefined): Train['place'] {
    if (typeof latitude === 'number' && typeof longitude === 'number') return [longitude, latitude]

    return status === 'STOPPED' ? stop?.place : undefined
}

/** The vehicles that go the way of a route. Without routes, all of them. */
export function trainsOf(trips: readonly RunningTrip[], itinerary: LineItinerary, routeIndex: number): Train[] {
    const known = knownStops(itinerary)

    return trips.flatMap(trip => {
        const { tripExternalId, stopExternalIds: ids, status, platform, delaySeconds, seenAt } = trip
        const way = wayOf(ids, itinerary, routeIndex)

        if (!way) return []

        // It may not be known at which stop it is: it then has none, before the first one.
        const current = trip.currentStop ?? -1
        const stop = way.stops[current]
        const next = status === 'STOPPED' ? current + 1 : current

        return [{
            id: tripExternalId,
            status,
            stop,
            place: placeOf(trip, stop),
            towards: known.get(ids[next])?.place,
            destination: way.destination,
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

/** How old the last reading is; a vehicle that is not in it says its own. It is always said, so nothing moves when it changes. */
export function updatedLabel(trains: readonly Train[], now: number): string {
    const age = Math.max(0, now - Math.max(...trains.map(({ seenAt }) => Date.parse(seenAt))))

    return `Actualizado hace menos de ${Math.floor(age / MINUTE_MS) + 1} min`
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

/** «tren» or «autobuses», as it is said of that many. */
export function vehicleWord(count: number, type: LineType): string {
    return VEHICLES[type][count === 1 ? 0 : 1]
}

/** «1 tren» or «3 autobuses». */
export function vehicleCount(count: number, type: LineType): string {
    return `${count} ${vehicleWord(count, type)}`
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
