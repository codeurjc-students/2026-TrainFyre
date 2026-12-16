import { getLineStatistics, getStatistic } from '../api'
import { periodStartOf, periodsUntil } from '../model'
import { useResource } from './useResource'

import type { LineStatisticsQuery } from '../api'
import type { Statistic, StatisticQuery } from '../model'

/** Una estadística del periodo que contiene `query.date`; `null` si aún no existe y `undefined` mientras no hay qué pedir. */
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
    /** Primer día del periodo. */
    readonly start: string
    /** Su estadística, o `null` si ese periodo no la tiene. */
    readonly statistic: Statistic | null
}

/** Las estadísticas de los `count` periodos que terminan en el de `query`, del más antiguo al más reciente. */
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

/** Las estadísticas de todas las líneas de un mapa en un periodo; vacío si no hay ninguna. */
export function useLineStatistics(query: LineStatisticsQuery | undefined) {
    const key = query
        ? `line-statistics:${query.mapId}:${query.granularity}:${periodStartOf(query.granularity, query.date)}`
        : 'line-statistics:none'

    return useResource<Statistic[]>(key, signal => (query ? getLineStatistics(query, signal) : Promise.resolve([])))
}
