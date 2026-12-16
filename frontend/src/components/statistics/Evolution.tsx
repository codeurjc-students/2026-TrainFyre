import { useState } from 'react'

import { formatSeconds, periodLabel, shortPeriodLabel } from '../../model'
import { Card } from '../ui/Card'
import { ColumnChart } from './ColumnChart'
import styles from './Evolution.module.css'

import type { SeriesPoint } from '../../hooks/useStatistics'
import type { Granularity } from '../../model'

type Metric = 'incidences' | 'affected'

interface EvolutionProps {
    readonly series: readonly SeriesPoint[]
    readonly granularity: Granularity
    /** Primer día del periodo que se está viendo. */
    readonly selected: string
    readonly onSelect: (start: string) => void
}

const METRICS: readonly { readonly value: Metric, readonly label: string }[] = [
    { value: 'incidences', label: 'Incidencias' },
    { value: 'affected', label: 'Tiempo afectado' },
]

function valueOf(point: SeriesPoint, metric: Metric): number | null {
    if (!point.statistic) return null

    return metric === 'incidences' ? point.statistic.metrics.incidenceCount : point.statistic.metrics.affectedSeconds
}

/** Los periodos más recientes del mismo mapa o línea, para ver si mejora o empeora; elegir uno lo abre. */
export function Evolution({ series, granularity, selected, onSelect }: EvolutionProps) {
    const [metric, setMetric] = useState<Metric>('incidences')
    const columns = series.map(point => ({
        key: point.start,
        label: periodLabel(granularity, point.start),
        short: shortPeriodLabel(granularity, point.start),
        value: valueOf(point, metric),
        selected: point.start === selected,
    }))

    return (
        <Card as="section">
            <h2>Evolución</h2>
            <fieldset className={styles.choice}>
                <legend className="sr-only">Qué se mide</legend>
                {METRICS.map(option => (
                    <label key={option.value} className={styles.option}>
                        <input type="radio" name="evolucion" checked={metric === option.value} onChange={() => setMetric(option.value)} />
                        {option.label}
                    </label>
                ))}
            </fieldset>
            <ColumnChart
                label={metric === 'incidences' ? 'Incidencias por periodo' : 'Tiempo afectado por periodo'}
                columns={columns}
                format={metric === 'incidences' ? String : formatSeconds}
                showValues
                onSelect={onSelect}
            />
            <p className={styles.hint}>Elige un periodo para verlo. Una columna discontinua es un periodo sin estadísticas.</p>
        </Card>
    )
}
