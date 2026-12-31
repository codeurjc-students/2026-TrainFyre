import { useMemo } from 'react'

import { getLineStatistics, getStatistic, getStatisticRange } from '../api'
import { periodStartOf, periodsUntil } from '../model'
import { useResource } from './useResource'

import type { LineStatisticsQuery } from '../api'
import type { PeriodResult, Statistic, StatisticQuery, StatisticRange } from '../model'

/** The first and the last day with statistics of a map; `missing` while it has none. */
export function useStatisticRange(mapId: string | undefined) {
    return useResource<StatisticRange | undefined>(
        `statistic-range:${mapId ?? 'none'}`,
        signal => (mapId ? getStatisticRange(mapId, signal) : Promise.resolve(undefined)),
    )
}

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

/**
 * What happened in a period: the statistic and, if it is of a whole map, the ones of its lines. The data is `null` if the
 * period has no statistic and `undefined` while there is nothing to request or something is missing: a map without its
 * lines would be compared as if it were a line.
 */
export function usePeriodResult(query: StatisticQuery | undefined) {
    const ofMap = query && query.lineId === undefined ? query : undefined
    const statistic = useStatistic(query)
    const lines = useLineStatistics(ofMap)
    const whole = ofMap !== undefined
    const data = useMemo<PeriodResult | null | undefined>(() => {
        if (!statistic.data) return statistic.data
        if (!whole) return { statistic: statistic.data }

        return lines.data && { statistic: statistic.data, lines: lines.data }
    }, [statistic.data, lines.data, whole])

    return {
        data,
        error: statistic.error || lines.error,
        loading: statistic.loading || lines.loading,
        reload: () => {
            statistic.reload()
            lines.reload()
        },
    }
}

/** The statistics of every line of a map in a period; empty if there are none. */
export function useLineStatistics(query: LineStatisticsQuery | undefined) {
    const key = query
        ? `line-statistics:${query.mapId}:${query.granularity}:${periodStartOf(query.granularity, query.date)}`
        : 'line-statistics:none'

    return useResource<Statistic[]>(key, signal => (query ? getLineStatistics(query, signal) : Promise.resolve([])))
}
