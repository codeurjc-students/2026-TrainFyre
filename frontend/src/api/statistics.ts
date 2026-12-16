import { periodStartOf, toStatistic } from '../model'
import { ApiError, request } from './http'

import type { Granularity, Statistic, StatisticQuery, StatisticResponse } from '../model'

const STATISTICS_PATH = '/statistics'
const HTTP_NOT_FOUND = 404

/** Qué estadísticas de las líneas de un mapa se piden: un periodo que contiene `date`. */
export interface LineStatisticsQuery {
    readonly mapId: string
    readonly granularity: Granularity
    readonly date: string
}

/**
 * Una estadística guardada no cambia, así que se recuerda mientras la página siga abierta. Lo que no existe
 * no se recuerda: aparecerá cuando el periodo termine y el sistema lo genere.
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

/** La estadística de un mapa o de una de sus líneas en un periodo, o `null` si el periodo aún no la tiene. */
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

/** Las estadísticas de todas las líneas de un mapa en un periodo; vacío si el periodo aún no tiene ninguna. */
export async function getLineStatistics(query: LineStatisticsQuery, signal?: AbortSignal): Promise<Statistic[]> {
    const key = keyOf(query)
    const known = lineStatistics.get(key)

    if (known) return known

    const found = (await request<StatisticResponse[]>(`${STATISTICS_PATH}/lines?${paramsOf(query)}`, { signal, public: true }))
        .map(response => toStatistic(response))

    if (found.length > 0) lineStatistics.set(key, found)

    return found
}

/** Olvida lo recordado, para volver a pedirlo a la API. */
export function clearStatisticsCache(): void {
    statistics.clear()
    lineStatistics.clear()
}
