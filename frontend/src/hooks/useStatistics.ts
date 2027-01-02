import { useMemo } from 'react'

import { getDailyStatistics, getLinePunctuality, getLineStatistics, getPunctuality, getStatistic, getStatisticRange } from '../api'
import { isoToday, latestPeriod, periodStartOf, periodsUntil } from '../model'
import { useResource } from './useResource'

import type { LineStatisticsQuery } from '../api'
import type { Granularity, PeriodResult, Punctuality, Statistic, StatisticQuery, StatisticRange } from '../model'

/** What tells a request from the others: what it is about and its period. */
function keyOf({ mapId, lineId, granularity, date }: StatisticQuery): string {
    return `${mapId}:${lineId ?? 'map'}:${granularity}:${periodStartOf(granularity, date)}`
}

/** The first and the last day with statistics of a map; `missing` while it has none. */
export function useStatisticRange(mapId: string | undefined) {
    return useResource<StatisticRange | undefined>(
        `statistic-range:${mapId ?? 'none'}`,
        signal => (mapId ? getStatisticRange(mapId, signal) : Promise.resolve(undefined)),
    )
}

/** A statistic of the period that contains `query.date`; `null` if it does not exist yet and `undefined` while there is nothing to request. */
export function useStatistic(query: StatisticQuery | undefined) {
    return useResource<Statistic | null | undefined>(
        `statistic:${query ? keyOf(query) : 'none'}`,
        signal => (query ? getStatistic(query, signal) : Promise.resolve(undefined)),
    )
}

export interface SeriesPoint {
    /** First day of the period. */
    readonly start: string
    /** Its statistic, or `null` if that period does not have it. */
    readonly statistic: Statistic | null
}

/** What `load` gives of the `count` periods that end in the one of `query`, from the oldest to the most recent. */
function useSeries<T>(name: string, query: StatisticQuery | undefined, count: number, load: (query: StatisticQuery, signal: AbortSignal) => Promise<T>) {
    return useResource<T[]>(`${name}:${query ? keyOf(query) : 'none'}:${count}`, async signal => {
        if (!query) return []

        const starts = periodsUntil(query.granularity, periodStartOf(query.granularity, query.date), count)

        return Promise.all(starts.map(start => load({ ...query, date: start }, signal)))
    })
}

/** The statistics of the last periods. */
export function useStatisticSeries(query: StatisticQuery | undefined, count: number) {
    return useSeries<SeriesPoint>('statistic-series', query, count, async (period, signal) => ({
        start: period.date,
        statistic: await getStatistic(period, signal),
    }))
}

/** The punctuality of the last periods. */
export function usePunctualitySeries(query: StatisticQuery | undefined, count: number) {
    return useSeries('punctuality-series', query, count, getPunctuality)
}

/** How the trips of the period that contains `query.date` arrived; `undefined` while there is nothing to request. */
export function usePunctuality(query: StatisticQuery | undefined) {
    return useResource<Punctuality | undefined>(
        query ? `punctuality:${keyOf(query)}` : 'punctuality:none',
        signal => (query ? getPunctuality(query, signal) : Promise.resolve(undefined)),
    )
}

/** How the trips of every line of a map arrived in a period. */
export function useLinePunctuality(query: LineStatisticsQuery) {
    return useResource<Punctuality[]>(`line-punctuality:${keyOf(query)}`, signal => getLinePunctuality(query, signal))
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

/** The statistic of each day of a period, requested all together; empty if no day has one. */
export function useDailyStatistics(query: StatisticQuery | undefined) {
    return useResource<Statistic[] | undefined>(
        query ? `daily-statistics:${keyOf(query)}` : 'daily-statistics:none',
        signal => (query ? getDailyStatistics(query, signal) : Promise.resolve(undefined)),
    )
}

/** What is asked of the last week or month of a map or a line that is over; `missing` if the map has no statistics yet. */
export function useLatestPeriod(mapId: string | undefined, lineId: number | undefined, granularity: Granularity) {
    const { data, missing, error, reload } = useStatisticRange(mapId)
    const date = data && latestPeriod(granularity, data, isoToday())
    const query: StatisticQuery | undefined = mapId && date ? { mapId, lineId, granularity, date } : undefined

    return { query, missing, error, reload }
}
