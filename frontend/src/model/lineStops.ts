import type { MapStop, MapStops, NetworkLine, TransportMap } from './types'

export interface LineStop {
    /** Its place in the list, from zero: a ring passes twice by the same stop. */
    readonly position: number
    readonly id: string
    readonly name: string
    /** `[longitude, latitude]`, as in the paths. */
    readonly place: readonly [number, number]
    /** The other lines of the map that stop here, or in another platform of the same station. */
    readonly transfers: readonly NetworkLine[]
}

/** The stops of a line in one direction. */
export interface LineRoute {
    /** Where it goes, in words that tell it apart from the other routes of the line. */
    readonly title: string
    readonly stops: readonly LineStop[]
}

/** Where a line goes. */
export interface LineItinerary {
    readonly routes: readonly LineRoute[]
    /** The stops where only some trips stop: they are in no route. */
    readonly apart: readonly LineStop[]
}

interface Route {
    readonly headsign?: string | null
    readonly stops: readonly LineStop[]
}

const lastOf = ({ stops }: Route) => stops.at(-1)!.name

/** The ways of naming a route, from the shortest one. The last one is for the rings, which start and end in the same stop. */
const NAMINGS: readonly ((route: Route) => string)[] = [
    route => `Hacia ${route.headsign ?? lastOf(route)}`,
    route => `Hacia ${lastOf(route)}`,
    route => `De ${route.stops[0].name} a ${lastOf(route)}`,
    route => `Hacia ${lastOf(route)} por ${route.stops[1]?.name}`,
]

/** The shortest names that tell every route apart. */
function titlesOf(routes: readonly Route[]): string[] {
    const options = NAMINGS.map(naming => routes.map(route => naming(route)))

    return options.find(titles => new Set(titles).size === titles.length) ?? options[0]
}

const stationOf = (stop: MapStop) => stop.stationExternalId ?? stop.externalId

/** The lines that stop in each station (or stop, if it belongs to none). */
function linesByStation({ lines }: MapStops, stops: ReadonlyMap<string, MapStop>): Map<string, Set<number>> {
    const stations = new Map<string, Set<number>>()

    for (const { lineId, stopExternalIds } of lines) {
        for (const id of stopExternalIds) {
            const stop = stops.get(id)

            if (stop) stations.set(stationOf(stop), (stations.get(stationOf(stop)) ?? new Set()).add(lineId))
        }
    }

    return stations
}

/**
 * Where to find a stop of the map in a line: the same stop or, if the line has another platform of its station, that one,
 * and the first route that stops there. Nothing if the line does not go there.
 */
export function stopOnLine({ stops }: MapStops, { routes, apart }: LineItinerary, stopId: string): { readonly stopId: string, readonly routeIndex: number } | undefined {
    const stations = new Map(stops.map(stop => [stop.externalId, stationOf(stop)]))
    const own = [...routes.flatMap((route, routeIndex) => route.stops.map(({ id }) => ({ stopId: id, routeIndex }))), ...apart.map(({ id }) => ({ stopId: id, routeIndex: 0 }))]

    return own.find(stop => stop.stopId === stopId) ?? own.find(stop => stations.get(stop.stopId) === stations.get(stopId))
}

export function lineItinerary(network: MapStops, map: TransportMap, line: NetworkLine): LineItinerary {
    const own = network.lines.find(candidate => candidate.lineId === line.id)

    if (!own) return { routes: [], apart: [] }

    const stops = new Map(network.stops.map(stop => [stop.externalId, stop]))
    const stations = linesByStation(network, stops)
    const lineStops = (ids: readonly string[]): LineStop[] => ids.flatMap((id, position) => {
        const stop = stops.get(id)

        return stop ? [{
            position,
            id,
            name: stop.name,
            place: [stop.longitude, stop.latitude] as const,
            transfers: map.lines.filter(other => other.id !== line.id && stations.get(stationOf(stop))?.has(other.id)),
        }] : []
    })
    const routes = own.stopSequences
        .map(({ headsign, stopExternalIds }) => ({ headsign, stops: lineStops(stopExternalIds) }))
        .filter(route => route.stops.length > 0)
    const titles = titlesOf(routes)
    const inRoutes = new Set(own.stopSequences.flatMap(({ stopExternalIds }) => stopExternalIds))

    return {
        routes: routes.map((route, index) => ({ title: titles[index], stops: route.stops })),
        apart: lineStops(own.stopExternalIds.filter(id => !inRoutes.has(id))),
    }
}
