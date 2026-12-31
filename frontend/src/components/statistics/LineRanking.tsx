import { useState } from 'react'

import { useLinePunctuality } from '../../hooks/useStatistics'
import { commonType, formatSeconds, percentText, rankByPunctuality, rankLines, routeName, unknownLinesNote, vehicleCount, vehicleWord, WHOLE_PERCENT } from '../../model'
import { LinePlate } from '../LineChoice'
import { Retry } from '../Retry'
import { Button } from '../ui/Button'
import { Bar, Loading } from '../ui/Skeleton'
import { ChoiceSwitch } from './ChoiceSwitch'
import { Frame } from './Frame'
import styles from './LineRanking.module.css'

import type { ReactNode } from 'react'

import type { LineStatisticsQuery } from '../../api'
import type { NetworkLine, RankingOrder, Statistic } from '../../model'

/** How many lines are seen at first: more than this cannot be read at a glance. */
export const RANKING_LIMIT = 10

/** A line with incidences is never left without a bar, even if it is much smaller than the first one. */
const MIN_BAR_PERCENT = 2

type Order = RankingOrder | 'punctuality'

interface LineRankingProps {
    readonly statistics: readonly Statistic[]
    readonly lines: readonly NetworkLine[]
    readonly onOpen: (line: NetworkLine) => void
    /** What to ask for to sort them by punctuality too; nothing if it is not known how any of the map arrived. */
    readonly punctuality?: LineStatisticsQuery
    /** Without its own card or title: inside a folding section. */
    readonly bare?: boolean
}

const ORDERS: readonly { readonly value: Order, readonly label: string }[] = [
    { value: 'affected', label: 'Más tiempo afectado' },
    { value: 'incidences', label: 'Más incidencias' },
    { value: 'punctuality', label: 'Menos puntuales' },
]

/** What the list is announced as sorted by. */
const ORDER_NAMES: Readonly<Record<Order, string>> = { affected: 'tiempo afectado', incidences: 'incidencias', punctuality: 'puntualidad' }

interface RankedLine {
    readonly line: NetworkLine
    readonly figures: ReactNode
    /** How long its bar is. */
    readonly percent: number
}

interface RankedLinesProps {
    readonly order: Order
    readonly rows: readonly RankedLine[]
    readonly onOpen: (line: NetworkLine) => void
}

/** The lines in order, each one with its figures and its bar; at first only the ones that can be read at a glance. */
function RankedLines({ order, rows, onOpen }: RankedLinesProps) {
    const [expanded, setExpanded] = useState(false)

    return (
        <>
            <ol className={styles.rows} aria-label={`Líneas ordenadas por ${ORDER_NAMES[order]}`}>
                {(expanded ? rows : rows.slice(0, RANKING_LIMIT)).map(({ line, figures, percent }) => (
                    <li key={line.id} className={styles.row}>
                        <span className={styles.line}>
                            <LinePlate line={line} />
                            <span className={styles.name}>{routeName(line.longName)}</span>
                        </span>
                        <span className={styles.figures}>{figures}</span>
                        <Button compact onClick={() => onOpen(line)} aria-label={`Ver las estadísticas de la línea ${line.shortName}`}>
                            Ver
                        </Button>
                        <span className={styles.track} aria-hidden="true">
                            <span className={styles.bar} style={{ width: `${percent}%` }} />
                        </span>
                    </li>
                ))}
            </ol>

            {rows.length > RANKING_LIMIT && (
                <Button onClick={() => setExpanded(value => !value)}>
                    {expanded ? 'Ver solo las primeras' : `Ver las ${rows.length} líneas`}
                </Button>
            )}
        </>
    )
}

/** Each element with its line; the ones of a line that is not on the map are left out. */
function withLine<T extends { readonly lineId: number | null }>(elements: readonly T[], lines: readonly NetworkLine[]) {
    const byId = new Map(lines.map(line => [line.id, line]))

    return elements.flatMap(element => {
        const line = byId.get(element.lineId ?? -1)

        return line ? [{ element, line }] : []
    })
}

/** By their incidences; the ones that had none are only counted. */
function ByIncidences({ statistics, lines, order, onOpen }: Omit<LineRankingProps, 'punctuality' | 'bare'> & { readonly order: RankingOrder }) {
    const ranked = withLine(rankLines(statistics.filter(statistic => statistic.metrics.incidenceCount > 0), order), lines)
    const quiet = statistics.length - ranked.length
    const measure = ({ metrics }: Statistic) => (order === 'affected' ? metrics.affectedSeconds : metrics.incidenceCount)
    const largest = Math.max(1, ...ranked.map(({ element }) => measure(element)))

    if (ranked.length === 0) return <p className={styles.quiet}>Ninguna línea tuvo incidencias en este periodo.</p>

    return (
        <>
            <RankedLines
                order={order}
                onOpen={onOpen}
                rows={ranked.map(({ element, line }) => ({
                    line,
                    percent: Math.max(MIN_BAR_PERCENT, (measure(element) / largest) * WHOLE_PERCENT),
                    figures: (
                        <>
                            <span><b>{element.metrics.incidenceCount}</b> {element.metrics.incidenceCount === 1 ? 'incidencia' : 'incidencias'}</span>
                            <span><b>{formatSeconds(element.metrics.affectedSeconds)}</b> afectados</span>
                        </>
                    ),
                }))}
            />
            {quiet > 0 && (
                <p className={styles.note}>{quiet === 1 ? 'Otra línea no tuvo incidencias.' : `Otras ${quiet} líneas no tuvieron incidencias.`}</p>
            )}
        </>
    )
}

/** By how many arrive on time; the ones that it is not known of are named, because they could be the worst. */
function ByPunctuality({ query, lines, onOpen }: Pick<LineRankingProps, 'lines' | 'onOpen'> & { readonly query: LineStatisticsQuery }) {
    const { data, error, reload } = useLinePunctuality(query)

    if (error) return <Retry error={error} retry={reload} bare />
    if (!data) return <Loading label="Cargando la puntualidad…"><Bar height="14rem" /></Loading>

    const type = commonType(lines)
    const ranked = withLine(rankByPunctuality(data), lines)
    const unknown = withLine(data.filter(({ whole }) => whole.trips > 0 && whole.onTimePercentage === null), lines)

    return (
        <>
            {ranked.length > 0 && (
                <RankedLines
                    order="punctuality"
                    onOpen={onOpen}
                    rows={ranked.map(({ element: { percentage, figures }, line }) => ({
                        line,
                        percent: percentage,
                        figures: (
                            <>
                                <span><b>{percentText(percentage)}</b> a tiempo</span>
                                <span><b>{figures.onTime}</b> de {vehicleCount(figures.known, line.type)}</span>
                                {figures.meanLatenessSeconds !== null && <span><b>{formatSeconds(figures.meanLatenessSeconds)}</b> de retraso medio</span>}
                            </>
                        ),
                    }))}
                />
            )}
            {unknown.length > 0 && <p className={styles.note}>{unknownLinesNote(unknown.map(({ line }) => line.shortName), vehicleWord(2, type))}</p>}
        </>
    )
}

/** The lines of the map with most problems in the period. */
export function LineRanking({ statistics, lines, onOpen, punctuality, bare }: LineRankingProps) {
    const [chosen, setChosen] = useState<Order>('affected')
    const byPunctuality = chosen === 'punctuality' ? punctuality : undefined
    const order = chosen === 'punctuality' ? 'affected' : chosen
    const orders = ORDERS.filter(({ value }) => punctuality || value !== 'punctuality')
    const hasChoice = Boolean(punctuality) || statistics.some(statistic => statistic.metrics.incidenceCount > 0)

    return (
        <Frame title="Líneas con más problemas" bare={bare}>
            {hasChoice && <ChoiceSwitch label="Ordenar por" name="ranking" options={orders} value={byPunctuality ? 'punctuality' : order} onChange={setChosen} />}
            {byPunctuality
                ? <ByPunctuality query={byPunctuality} lines={lines} onOpen={onOpen} />
                : <ByIncidences statistics={statistics} lines={lines} order={order} onOpen={onOpen} />}
        </Frame>
    )
}
