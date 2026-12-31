import { useState } from 'react'

import { loadRunningTrips } from '../api'
import { REFRESH_MS, useAutoRefresh } from './useAutoRefresh'
import { useNow } from './useNow'
import { useResource } from './useResource'

import type { NetworkLine, RunningTrip, TransportMap } from '../model'

/** The server reads where the vehicles are as often as this. */
export const TRIPS_REFRESH_MS = 20_000
/** From here on, where a vehicle was says nothing of where it is. */
export const TRIPS_EXPIRY_MS = 5 * 60_000

const NO_TRIPS: readonly RunningTrip[] = []

/**
 * The trips of a line that are running now, renewed while the page is in view. They are an extra: if they cannot be
 * known, the line is shown without them and nothing is said. A line without any is asked less often, because most of
 * the providers do not say where their vehicles are.
 */
export function useRunningTrips(map: TransportMap | undefined, line: NetworkLine | undefined): readonly RunningTrip[] {
    const key = map && line ? `trips:${map.id}/${line.id}` : 'trips:none'
    const { data, updatedAt, loading, refreshing, reload } = useResource(
        key,
        signal => (map && line ? loadRunningTrips(map, line, signal) : Promise.resolve(undefined)),
        { keepPrevious: true },
    )
    const [opened] = useState(() => new Date())
    const now = useNow(TRIPS_REFRESH_MS)
    const trips = data ?? NO_TRIPS

    // One that is taking long is not cut to start again.
    useAutoRefresh(updatedAt ?? opened, reload, Boolean(map && line) && !loading && !refreshing, trips.length > 0 ? TRIPS_REFRESH_MS : REFRESH_MS)

    return updatedAt && now - updatedAt.getTime() < TRIPS_EXPIRY_MS ? trips : NO_TRIPS
}
