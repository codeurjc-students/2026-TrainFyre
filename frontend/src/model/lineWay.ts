/** Which trips go the way of a route. Pure logic. */
import type { LineItinerary, LineRoute, LineStop } from './lineStops'

/** A trip along a route. */
export interface Way {
    /** For each stop of the trip, the one of the route or, if only some trips stop there, that one. */
    readonly stops: readonly (LineStop | undefined)[]
    /** Its last stop, if it is not the one of the route. */
    readonly destination?: string
}

/** All the stops of a line, also the ones of its other routes. */
export function knownStops({ routes, apart }: LineItinerary): ReadonlyMap<string, LineStop> {
    return new Map([...apart, ...routes.flatMap(route => route.stops)].map(stop => [stop.id, stop]))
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

/** How a trip goes along a route, or `undefined` if it goes along another one. Without routes, all of them go. */
export function wayOf(ids: readonly string[], itinerary: LineItinerary, routeIndex: number): Way | undefined {
    const { routes, apart } = itinerary
    const paths = routes.map(route => follow(route, ids))

    if (routes.length > 0 && !goesBy(routeIndex, paths.map(path => path.filter(Boolean).length))) return undefined

    const last = ids.at(-1) ?? ''

    return {
        stops: ids.map((id, index) => paths[routeIndex]?.[index] ?? apart.find(stop => stop.id === id)),
        destination: last === routes[routeIndex]?.stops.at(-1)?.id ? undefined : knownStops(itinerary).get(last)?.name,
    }
}
