import { useMemo, useState } from 'react'

import { departuresOf, lineItinerary, stopOnLine, trainsOf } from '../model'
import { useDepartures } from './useDepartures'
import { useMapStops } from './useMapCatalog'
import { useRunningTrips } from './useRunningTrips'

import type { LineDeparture, LineItinerary, LineRoute, MapStops, NetworkLine, Train, TransportMap } from '../model'

/** The line that is open: its stops, the route on screen and the chosen stop, which the list and the map share. */
export interface LineView {
    readonly line: NetworkLine
    /** Until its stops arrive, nothing. */
    readonly itinerary?: LineItinerary
    readonly error: string
    readonly reload: () => void
    readonly routeIndex: number
    readonly route?: LineRoute
    readonly onRoute: (index: number) => void
    /** The vehicles that go the way of the route, if they are known. */
    readonly trains: readonly Train[]
    readonly stopId?: string
    /** What leaves the chosen stop next, the way of the route, if it is known. */
    readonly departures: readonly LineDeparture[]
    /** Chooses a stop; the one that is already chosen stops being so. */
    readonly onStop: (stopId: string) => void
}

/**
 * The route on screen and the chosen stop. The stop outlives a change of line, because whoever changes lines in a stop is
 * still in it: the new line opens the way that stops there, and at its platform of the station.
 */
function useLinePlace(line: NetworkLine | undefined, network: MapStops | undefined, itinerary: LineItinerary | undefined) {
    const [picked, setPicked] = useState({ lineId: line?.id, routeIndex: 0 })
    const [stopId, setStopId] = useState<string>()
    const here = network && itinerary && stopId ? stopOnLine(network, itinerary, stopId) : undefined

    if (picked.lineId !== line?.id) {
        setPicked({ lineId: line?.id, routeIndex: here?.routeIndex ?? 0 })
        if (here) setStopId(here.stopId)
    }
    if (!line && stopId) setStopId(undefined)

    return {
        routeIndex: picked.routeIndex,
        onRoute: (routeIndex: number) => setPicked({ lineId: line?.id, routeIndex }),
        stopId,
        onStop: (id: string) => setStopId(current => (current === id ? undefined : id)),
        /** The line goes by the stop. */
        stopsThere: here?.stopId === stopId,
    }
}

/** The line that is open, or `undefined` if there is none. The stops of a map are only requested with the first one. */
export function useLineView(map: TransportMap | undefined, line: NetworkLine | undefined): LineView | undefined {
    const { data, error, reload } = useMapStops(line && map?.id)
    const trips = useRunningTrips(map, line)
    const itinerary = useMemo(() => (data && map && line ? lineItinerary(data, map, line) : undefined), [data, map, line])
    const { stopsThere, ...place } = useLinePlace(line, data, itinerary)
    const { routeIndex, stopId } = place
    const next = useDepartures(map, line, stopsThere ? stopId : undefined)
    const trains = useMemo(() => (itinerary ? trainsOf(trips, itinerary, routeIndex) : []), [trips, itinerary, routeIndex])
    const departures = useMemo(() => (itinerary ? departuresOf(next, itinerary, routeIndex) : []), [next, itinerary, routeIndex])

    if (!line) return undefined

    return {
        line,
        itinerary,
        error,
        reload,
        ...place,
        route: itinerary?.routes[routeIndex],
        trains,
        departures,
    }
}
