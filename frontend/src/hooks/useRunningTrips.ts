import { loadRunningTrips } from '../api'
import { useLiveList } from './useLiveList'

import type { NetworkLine, RunningTrip, TransportMap } from '../model'

/** From here on, where a vehicle was says nothing of where it is. */
export const TRIPS_EXPIRY_MS = 5 * 60_000

/** The trips of a line that are running now, if they are known. */
export function useRunningTrips(map: TransportMap | undefined, line: NetworkLine | undefined): readonly RunningTrip[] {
    return useLiveList(
        `trips:${map?.id}/${line?.id}`,
        map && line && (signal => loadRunningTrips(map, line, signal)),
        TRIPS_EXPIRY_MS,
    )
}
