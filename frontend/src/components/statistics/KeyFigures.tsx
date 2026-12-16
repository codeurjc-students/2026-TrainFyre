import { compareMetrics, describeChange, formatSeconds, periodReference, shiftPeriod } from '../../model'
import styles from './KeyFigures.module.css'

import type { Change, Statistic } from '../../model'

interface KeyFiguresProps {
    readonly statistic: Statistic
    /** El periodo anterior: `undefined` mientras carga, `null` si no tiene estadística. */
    readonly previous: Statistic | null | undefined
}

interface Figure {
    readonly label: string
    readonly value: string
    /** El cambio en palabras frente al periodo anterior, si hay con qué comparar. */
    readonly change?: string
    /** Si esta cifra lleva cambio cuando llega el periodo anterior: mientras tanto se le reserva el sitio. */
    readonly pending?: boolean
}

function figuresOf(statistic: Statistic, change: Change | undefined): Figure[] {
    const { metrics, granularity } = statistic

    return [
        {
            label: 'Incidencias',
            value: String(metrics.incidenceCount),
            pending: true,
            change: change && describeChange(change.incidences, amount => String(amount)),
        },
        {
            label: 'Tiempo afectado',
            value: formatSeconds(metrics.affectedSeconds),
            pending: true,
            change: change && describeChange(change.affectedSeconds, formatSeconds),
        },
        {
            label: granularity === 'DAY' ? 'La más larga' : 'Máximo en un día',
            value: formatSeconds(metrics.longestSeconds),
        },
        {
            label: 'Con duración conocida',
            value: `${metrics.lastingIncidenceCount} de ${metrics.incidenceCount}`,
        },
    ]
}

/** Las cifras que más cuentan del periodo, una junto a otra, con lo que cambiaron frente al periodo anterior. */
export function KeyFigures({ statistic, previous }: KeyFiguresProps) {
    const change = previous ? compareMetrics(statistic.metrics, previous.metrics) : undefined
    const reference = periodReference(statistic.granularity, shiftPeriod(statistic.granularity, statistic.periodStart, -1))

    return (
        <dl className={styles.figures}>
            {figuresOf(statistic, change).map(figure => (
                <div key={figure.label} className={styles.figure}>
                    <dt className={styles.label}>{figure.label}</dt>
                    <dd className={styles.value}>{figure.value}</dd>
                    {previous === undefined && figure.pending && <dd className={styles.change} aria-hidden="true">&nbsp;</dd>}
                    {figure.change && (
                        <dd className={styles.change}>
                            {figure.change === 'igual' ? 'Igual' : figure.change} que {reference}
                        </dd>
                    )}
                </div>
            ))}
        </dl>
    )
}
