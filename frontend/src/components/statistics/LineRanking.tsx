import { useState } from 'react'

import { formatSeconds, rankLines, routeName } from '../../model'
import { LinePlate } from '../LineChoice'
import { Button } from '../ui/Button'
import { Card } from '../ui/Card'
import styles from './LineRanking.module.css'

import type { NetworkLine, RankingOrder, Statistic } from '../../model'

/** Cuántas líneas se ven de entrada: más que esto no se lee de un vistazo. */
export const RANKING_LIMIT = 10

interface LineRankingProps {
    readonly statistics: readonly Statistic[]
    readonly lines: readonly NetworkLine[]
    readonly onOpen: (line: NetworkLine) => void
}

const ORDERS: readonly { readonly value: RankingOrder, readonly label: string }[] = [
    { value: 'affected', label: 'Más tiempo afectado' },
    { value: 'incidences', label: 'Más incidencias' },
]

/** Las líneas del mapa con más problemas en el periodo; las que no tuvieron ninguna solo se cuentan. */
export function LineRanking({ statistics, lines, onOpen }: LineRankingProps) {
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

    return (
        <Card as="section">
            <h2>Líneas con más problemas</h2>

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

                    <div className={styles.scroll}>
                        <table className={styles.table}>
                            <caption className="sr-only">Líneas ordenadas por {order === 'affected' ? 'tiempo afectado' : 'incidencias'}</caption>
                            <thead>
                                <tr>
                                    <th scope="col">Línea</th>
                                    <th scope="col" className={styles.number}>Incidencias</th>
                                    <th scope="col" className={styles.number}>Tiempo afectado</th>
                                    <th scope="col"><span className="sr-only">Acción</span></th>
                                </tr>
                            </thead>
                            <tbody>
                                {shown.map(({ statistic, line }) => (
                                    <tr key={line.id}>
                                        <th scope="row" className={styles.line}>
                                            <LinePlate line={line} />
                                            <span>{routeName(line.longName)}</span>
                                        </th>
                                        <td className={styles.number}>{statistic.metrics.incidenceCount}</td>
                                        <td className={styles.number}>{formatSeconds(statistic.metrics.affectedSeconds)}</td>
                                        <td className={styles.action}>
                                            <Button compact onClick={() => onOpen(line)} aria-label={`Ver las estadísticas de la línea ${line.shortName}`}>
                                                Ver
                                            </Button>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>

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
        </Card>
    )
}
