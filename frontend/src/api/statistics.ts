import { periodStartOf, toStatistic } from '../model'
import { ApiError, request } from './http'

import type { Granularity, Statistic, StatisticQuery, StatisticRange, StatisticResponse } from '../model'

const STATISTICS_PATH = '/statistics'
const HTTP_NOT_FOUND = 404

/** Which statistics of the lines of a map are requested: a period that contains `date`. */
export interface LineStatisticsQuery {
    readonly mapId: string
    readonly granularity: Granularity
    readonly date: string
}

/**
 * A stored statistic does not change, so it is remembered while the page stays open. What does not exist is not
 * remembered: it will appear when the period ends and the system generates it.
 */
const statistics = new Map<string, Statistic>()
const lineStatistics = new Map<string, Statistic[]>()

function keyOf(query: StatisticQuery | LineStatisticsQuery): string {
    const line = 'lineId' in query && query.lineId !== undefined ? `/${query.lineId}` : ''

    return `${query.mapId}${line}/${query.granularity}/${periodStartOf(query.granularity, query.date)}`
}

function paramsOf(query: StatisticQuery | LineStatisticsQuery): string {
    const params = new URLSearchParams({ mapId: query.mapId })

    if ('lineId' in query && query.lineId !== undefined) params.set('lineId', String(query.lineId))
    params.set('granularity', query.granularity)
    params.set('date', query.date)

    return params.toString()
}

/** The statistic of a map or of one of its lines in a period, or `null` if the period does not have it yet. */
export async function getStatistic(query: StatisticQuery, signal?: AbortSignal): Promise<Statistic | null> {
    const key = keyOf(query)
    const known = statistics.get(key)

    if (known) return known

    try {
        const found = toStatistic(await request<StatisticResponse>(`${STATISTICS_PATH}?${paramsOf(query)}`, { signal, public: true }))

        statistics.set(key, found)

        return found
    } catch (error) {
        if (error instanceof ApiError && error.status === HTTP_NOT_FOUND) return null

        throw error
    }
}

/** The statistics of every line of a map in a period; empty if the period has none yet. */
export async function getLineStatistics(query: LineStatisticsQuery, signal?: AbortSignal): Promise<Statistic[]> {
    const key = keyOf(query)
    const known = lineStatistics.get(key)

    if (known) return known

    const found = (await request<StatisticResponse[]>(`${STATISTICS_PATH}/lines?${paramsOf(query)}`, { signal, public: true }))
        .map(response => toStatistic(response))

    if (found.length > 0) lineStatistics.set(key, found)

    return found
}

/** The first and the last day with statistics of a map; a 404 while it has none. It is not remembered: it grows each day. */
export function getStatisticRange(mapId: string, signal?: AbortSignal): Promise<StatisticRange> {
    return request<StatisticRange>(`${STATISTICS_PATH}/range?${new URLSearchParams({ mapId })}`, { signal, public: true })
}

/** Forgets what was remembered, to request it from the API again. */
export function clearStatisticsCache(): void {
    statistics.clear()
    lineStatistics.clear()
}
