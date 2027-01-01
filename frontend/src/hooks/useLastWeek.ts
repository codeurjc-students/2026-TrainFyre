import { useState } from 'react'

import { getLinePunctuality, getLineStatistics, getMapsOfLines } from '../api'
import { followedLines, isoToday, leastReliableFirst, periodStartOf, shiftPeriod } from '../model'
import { useResource } from './useResource'

import type { FollowedLine, TransportMap } from '../model'

/** How those lines were in the last whole week, the least reliable first. It asks twice per map, not per line. */
export function useLastWeek(ids: readonly number[]) {
    const [week] = useState(() => shiftPeriod('WEEK', periodStartOf('WEEK', isoToday()), -1))
    const key = [...new Set(ids)].sort((a, b) => a - b).join(',')

    const resource = useResource<FollowedLine[]>(`last-week:${week}:${key}`, async signal => {
        async function ofMap(map: TransportMap) {
            const query = { mapId: map.id, granularity: 'WEEK', date: week } as const
            const [punctuality, statistics] = await Promise.all([getLinePunctuality(query, signal), getLineStatistics(query, signal)])

            return followedLines(map, ids, punctuality, statistics)
        }

        const maps = await getMapsOfLines(ids)

        return leastReliableFirst((await Promise.all(maps.map(map => ofMap(map)))).flat())
    })

    return { ...resource, week }
}
