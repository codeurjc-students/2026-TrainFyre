import { loadDepartures } from '../api'
import { useLiveList } from './useLiveList'

import type { Departure, NetworkLine, TransportMap } from '../model'

/** From here on, some of them have already left. */
export const DEPARTURES_EXPIRY_MS = 60_000

/** What leaves a stop of a line next, in all its directions, if it is known. */
export function useDepartures(map: TransportMap | undefined, line: NetworkLine | undefined, stopId: string | undefined): readonly Departure[] {
    return useLiveList(
        `departures:${map?.id}/${line?.id}/${stopId}`,
        map && line && stopId ? signal => loadDepartures(map, line, stopId, signal) : undefined,
        DEPARTURES_EXPIRY_MS,
    )
}
