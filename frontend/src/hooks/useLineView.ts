import { useMemo, useState } from 'react'

import { lineItinerary, trainsOf } from '../model'
import { useMapStops } from './useMapCatalog'
import { useRunningTrips } from './useRunningTrips'

import type { LineItinerary, LineRoute, NetworkLine, Train, TransportMap } from '../model'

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
    /** Chooses a stop; the one that is already chosen stops being so. */
    readonly onStop: (stopId: string) => void
}

/** The line that is open, or `undefined` if there is none. The stops of a map are only requested with the first one. */
export function useLineView(map: TransportMap | undefined, line: NetworkLine | undefined): LineView | undefined {
    const { data, error, reload } = useMapStops(line && map?.id)
    const trips = useRunningTrips(map, line)
    const [picked, setPicked] = useState({ lineId: line?.id, routeIndex: 0 })
    // It outlives a change of line: whoever changes lines in a stop is still in it.
    const [stopId, setStopId] = useState<string>()
    const itinerary = useMemo(() => (data && map && line ? lineItinerary(data, map, line) : undefined), [data, map, line])
    const trains = useMemo(() => (itinerary ? trainsOf(trips, itinerary, picked.routeIndex) : []), [trips, itinerary, picked.routeIndex])

    if (picked.lineId !== line?.id) setPicked({ lineId: line?.id, routeIndex: 0 })
    if (!line && stopId) setStopId(undefined)

    if (!line) return undefined

    return {
        line,
        itinerary,
        error,
        reload,
        routeIndex: picked.routeIndex,
        route: itinerary?.routes[picked.routeIndex],
        onRoute: routeIndex => setPicked({ lineId: line.id, routeIndex }),
        trains,
        stopId,
        onStop: id => setStopId(current => (current === id ? undefined : id)),
    }
}
