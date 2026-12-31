import { useMemo, useState } from 'react'

import { lineItinerary } from '../model'
import { useMapStops } from './useMapCatalog'

import type { LineItinerary, LineRoute, NetworkLine, TransportMap } from '../model'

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
    readonly stopId?: string
    /** Chooses a stop; the one that is already chosen stops being so. */
    readonly onStop: (stopId: string) => void
}

/** The line that is open, or `undefined` if there is none. The stops of a map are only requested with the first one. */
export function useLineView(map: TransportMap | undefined, line: NetworkLine | undefined): LineView | undefined {
    const { data, error, reload } = useMapStops(line && map?.id)
    const [picked, setPicked] = useState({ lineId: line?.id, routeIndex: 0 })
    // It outlives a change of line: whoever changes lines in a stop is still in it.
    const [stopId, setStopId] = useState<string>()
    const itinerary = useMemo(() => (data && map && line ? lineItinerary(data, map, line) : undefined), [data, map, line])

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
        stopId,
        onStop: id => setStopId(current => (current === id ? undefined : id)),
    }
}
