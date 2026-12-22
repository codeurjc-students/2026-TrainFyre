import { getLineStatistics, getStatistic } from '../api'
import { periodStartOf, periodsUntil } from '../model'
import { useResource } from './useResource'

import type { LineStatisticsQuery } from '../api'
import type { Statistic, StatisticQuery } from '../model'

/** A statistic of the period that contains `query.date`; `null` if it does not exist yet and `undefined` while there is nothing to request. */
export function useStatistic(query: StatisticQuery | undefined) {
    const key = query
        ? `statistic:${query.mapId}:${query.lineId ?? 'map'}:${query.granularity}:${periodStartOf(query.granularity, query.date)}`
        : 'statistic:none'

    return useResource<Statistic | null | undefined>(
        key,
        signal => (query ? getStatistic(query, signal) : Promise.resolve(undefined)),
    )
}

export interface SeriesPoint {
    /** First day of the period. */
    readonly start: string
    /** Its statistic, or `null` if that period does not have it. */
    readonly statistic: Statistic | null
}

/** The statistics of the `count` periods that end in the one of `query`, from the oldest to the most recent. */
export function useStatisticSeries(query: StatisticQuery | undefined, count: number) {
    const key = query
        ? `statistic-series:${query.mapId}:${query.lineId ?? 'map'}:${query.granularity}:${periodStartOf(query.granularity, query.date)}:${count}`
        : 'statistic-series:none'

    return useResource<SeriesPoint[]>(key, async signal => {
        if (!query) return []

        const starts = periodsUntil(query.granularity, periodStartOf(query.granularity, query.date), count)
        const found = await Promise.all(starts.map(start => getStatistic({ ...query, date: start }, signal)))

        return starts.map((start, index) => ({ start, statistic: found[index] }))
    })
}

/** The statistics of every line of a map in a period; empty if there are none. */
export function useLineStatistics(query: LineStatisticsQuery | undefined) {
    const key = query
        ? `line-statistics:${query.mapId}:${query.granularity}:${periodStartOf(query.granularity, query.date)}`
        : 'line-statistics:none'

    return useResource<Statistic[]>(key, signal => (query ? getLineStatistics(query, signal) : Promise.resolve([])))
}
