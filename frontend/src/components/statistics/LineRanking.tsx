import { useState } from 'react'

import { formatSeconds, rankLines, routeName } from '../../model'
import { LinePlate } from '../LineChoice'
import { Button } from '../ui/Button'
import { ChoiceSwitch } from './ChoiceSwitch'
import { Frame } from './Frame'
import styles from './LineRanking.module.css'

import type { NetworkLine, RankingOrder, Statistic } from '../../model'

/** How many lines are seen at first: more than this cannot be read at a glance. */
export const RANKING_LIMIT = 10

/** A line with incidences is never left without a bar, even if it is much smaller than the first one. */
const MIN_BAR_PERCENT = 2

interface LineRankingProps {
    readonly statistics: readonly Statistic[]
    readonly lines: readonly NetworkLine[]
    readonly onOpen: (line: NetworkLine) => void
    /** Without its own card or title: inside a folding section. */
    readonly bare?: boolean
}

const ORDERS: readonly { readonly value: RankingOrder, readonly label: string }[] = [
    { value: 'affected', label: 'Más tiempo afectado' },
    { value: 'incidences', label: 'Más incidencias' },
]

/** The lines of the map with most problems in the period; the ones that had none are only counted. */
export function LineRanking({ statistics, lines, onOpen, bare }: LineRankingProps) {
    const [order, setOrder] = useState<RankingOrder>('affected')
    const [expanded, setExpanded] = useState(false)
    const byId = new Map(lines.map(line => [line.id, line]))
    const ranked = rankLines(statistics.filter(statistic => statistic.metrics.incidenceCount > 0), order)
        .flatMap(statistic => {
            const line = byId.get(statistic.lineId ?? -1)

            return line ? [{ statistic, line }] : []
        })
    const quiet = statistics.length - ranked.length
    const shown = expanded ? ranked : ranked.slice(0, RANKING_LIMIT)
    const measure = (statistic: Statistic) => (order === 'affected' ? statistic.metrics.affectedSeconds : statistic.metrics.incidenceCount)
    const largest = Math.max(1, ...ranked.map(({ statistic }) => measure(statistic)))

    return (
        <Frame title="Líneas con más problemas" bare={bare}>

            {ranked.length === 0 ? (
                <p className={styles.quiet}>Ninguna línea tuvo incidencias en este periodo.</p>
            ) : (
                <>
                    <ChoiceSwitch label="Ordenar por" name="ranking" options={ORDERS} value={order} onChange={setOrder} />

                    <ol className={styles.rows} aria-label={`Líneas ordenadas por ${order === 'affected' ? 'tiempo afectado' : 'incidencias'}`}>
                        {shown.map(({ statistic, line }) => (
                            <li key={line.id} className={styles.row}>
                                <span className={styles.line}>
                                    <LinePlate line={line} />
                                    <span className={styles.name}>{routeName(line.longName)}</span>
                                </span>
                                <span className={styles.figures}>
                                    <span><b>{statistic.metrics.incidenceCount}</b> {statistic.metrics.incidenceCount === 1 ? 'incidencia' : 'incidencias'}</span>
                                    <span><b>{formatSeconds(statistic.metrics.affectedSeconds)}</b> afectados</span>
                                </span>
                                <Button compact onClick={() => onOpen(line)} aria-label={`Ver las estadísticas de la línea ${line.shortName}`}>
                                    Ver
                                </Button>
                                <span className={styles.track} aria-hidden="true">
                                    <span className={styles.bar} style={{ width: `${Math.max(MIN_BAR_PERCENT, (measure(statistic) / largest) * 100)}%` }} />
                                </span>
                            </li>
                        ))}
                    </ol>

                    {ranked.length > RANKING_LIMIT && (
                        <Button onClick={() => setExpanded(value => !value)}>
                            {expanded ? 'Ver solo las primeras' : `Ver las ${ranked.length} líneas`}
                        </Button>
                    )}
                    {quiet > 0 && (
                        <p className={styles.note}>{quiet === 1 ? 'Otra línea no tuvo incidencias.' : `Otras ${quiet} líneas no tuvieron incidencias.`}</p>
                    )}
                </>
            )}
        </Frame>
    )
}
