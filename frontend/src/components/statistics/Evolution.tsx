import { useState } from 'react'

import { useMediaQuery } from '../../hooks/useMediaQuery'
import { averageOf, formatSeconds, formatSecondsShort, periodLabel, shortPeriodLabel } from '../../model'
import { ChoiceSwitch } from './ChoiceSwitch'
import { ColumnChart } from './ColumnChart'
import { Frame } from './Frame'
import styles from './Evolution.module.css'

import type { SeriesPoint } from '../../hooks/useStatistics'
import type { Granularity } from '../../model'

type Metric = 'incidences' | 'affected'

interface EvolutionProps {
    readonly series: readonly SeriesPoint[]
    readonly granularity: Granularity
    /** Whether it can also be seen by affected time: only a line, because a whole map is almost always affected. */
    readonly byTime: boolean
    /** First day of the period on screen. */
    readonly selected: string
    readonly onSelect: (start: string) => void
    /** Without its own card or title: inside a folding section. */
    readonly bare?: boolean
}

/** Below this width the columns are so narrow that only the short figures fit. */
const TIGHT = '(max-width: 26rem)'

const METRICS: readonly { readonly value: Metric, readonly label: string }[] = [
    { value: 'incidences', label: 'Incidencias' },
    { value: 'affected', label: 'Tiempo afectado' },
]

function valueOf(point: SeriesPoint, metric: Metric): number | null {
    if (!point.statistic) return null

    return metric === 'incidences' ? point.statistic.metrics.incidenceCount : point.statistic.metrics.affectedSeconds
}

/** The most recent periods of the same map or line, to see whether it gets better or worse; choosing one opens it. */
export function Evolution({ series, granularity, byTime, selected, onSelect, bare }: EvolutionProps) {
    const [chosen, setChosen] = useState<Metric>('incidences')
    const metric = byTime ? chosen : 'incidences'
    const tight = useMediaQuery(TIGHT)
    const columns = series.map(point => ({
        key: point.start,
        label: periodLabel(granularity, point.start),
        short: shortPeriodLabel(granularity, point.start),
        value: valueOf(point, metric),
        selected: point.start === selected,
    }))

    const format = metric === 'incidences' ? String : formatSeconds
    const average = averageOf(columns.map(column => column.value))
    const shownAverage = columns.filter(column => column.value !== null).length > 1 ? average : undefined
    // The explanation of the dashed column is only needed if there is one.
    const hasGaps = columns.some(column => column.value === null)

    return (
        <Frame title="Evolución" bare={bare}>
            {byTime && <ChoiceSwitch label="Qué se mide" name="evolucion" options={METRICS} value={metric} onChange={setChosen} />}
            <ColumnChart
                label={metric === 'incidences' ? 'Incidencias por periodo' : 'Tiempo afectado por periodo'}
                columns={columns}
                format={format}
                reference={shownAverage}
                formatShort={metric === 'incidences' ? String : formatSecondsShort}
                showValues={metric === 'incidences' || !tight}
                onSelect={onSelect}
            />
            <p className={styles.hint}>
                {shownAverage !== undefined && `La línea discontinua es la media de estos periodos: ${format(Math.round(shownAverage))}. `}
                Elige un periodo para verlo.
                {hasGaps && ' Una columna discontinua es un periodo sin estadísticas.'}
            </p>
        </Frame>
    )
}
