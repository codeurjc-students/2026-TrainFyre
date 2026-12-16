import { useState } from 'react'

import { formatSeconds, rankLines, routeName } from '../../model'
import { LinePlate } from '../LineChoice'
import { Button } from '../ui/Button'
import { Frame } from './Frame'
import styles from './LineRanking.module.css'

import type { NetworkLine, RankingOrder, Statistic } from '../../model'

/** Cuántas líneas se ven de entrada: más que esto no se lee de un vistazo. */
export const RANKING_LIMIT = 10

/** Una línea con incidencias nunca se queda sin barra, aunque sea mucho menor que la primera. */
const MIN_BAR_PERCENT = 2

interface LineRankingProps {
    readonly statistics: readonly Statistic[]
    readonly lines: readonly NetworkLine[]
    readonly onOpen: (line: NetworkLine) => void
    /** Sin tarjeta ni título propios: dentro de una sección plegable. */
    readonly bare?: boolean
}

const ORDERS: readonly { readonly value: RankingOrder, readonly label: string }[] = [
    { value: 'affected', label: 'Más tiempo afectado' },
    { value: 'incidences', label: 'Más incidencias' },
]

/** Las líneas del mapa con más problemas en el periodo; las que no tuvieron ninguna solo se cuentan. */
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
                    <fieldset className={styles.choice}>
                        <legend className="sr-only">Ordenar por</legend>
                        {ORDERS.map(option => (
                            <label key={option.value} className={styles.option}>
                                <input type="radio" name="ranking" checked={order === option.value} onChange={() => setOrder(option.value)} />
                                {option.label}
                            </label>
                        ))}
                    </fieldset>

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
