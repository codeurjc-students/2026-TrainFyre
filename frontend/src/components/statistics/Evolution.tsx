import { useMediaQuery } from '../../hooks/useMediaQuery'
import { averageOf, formatSeconds, formatSecondsShort, percentText, periodLabel, shortPeriodLabel, WHOLE_PERCENT } from '../../model'
import { ChoiceSwitch } from './ChoiceSwitch'
import { ColumnChart } from './ColumnChart'
import { Frame } from './Frame'
import styles from './Evolution.module.css'

import type { ReactNode } from 'react'

import type { Granularity } from '../../model'

/** What is measured of each period. */
export type EvolutionMetric = 'incidences' | 'affected' | 'reliability' | 'punctuality' | 'lateness'

/** A period with what is measured of it, or `null` if it is not known. */
export interface EvolutionPoint {
    readonly start: string
    readonly value: number | null
}

interface EvolutionProps {
    /** The periods, from the oldest to the most recent; nothing while there is only something to say instead of the chart. */
    readonly points: readonly EvolutionPoint[] | undefined
    /** What is seen in the place of the chart without points. */
    readonly instead: ReactNode
    readonly granularity: Granularity
    /** What can be measured; with only one there is nothing to choose. */
    readonly metrics: readonly EvolutionMetric[]
    readonly metric: EvolutionMetric
    readonly onMetric: (metric: EvolutionMetric) => void
    /** First day of the period on screen. */
    readonly selected: string
    readonly onSelect: (start: string) => void
    /** Without its own card or title: inside a folding section. */
    readonly bare?: boolean
}

interface Measure {
    readonly label: string
    /** The name of the chart. */
    readonly chart: string
    readonly format: (value: number) => string
    /** The same in a few letters, if it does not fit over a narrow column. */
    readonly formatShort?: (value: number) => string
    /** The value of a full column; if it is not given, the highest one. */
    readonly max?: number
    /** What a period without a value is. */
    readonly gap: string
}

const WITHOUT_STATISTICS = 'sin estadísticas'
const UNKNOWN = 'del que se conocen muy pocas llegadas'

const MEASURES: Readonly<Record<EvolutionMetric, Measure>> = {
    incidences: { label: 'Incidencias', chart: 'Incidencias por periodo', format: String, gap: WITHOUT_STATISTICS },
    affected: { label: 'Tiempo afectado', chart: 'Tiempo afectado por periodo', format: formatSeconds, formatShort: formatSecondsShort, gap: WITHOUT_STATISTICS },
    reliability: { label: 'Fiabilidad', chart: 'Fiabilidad por periodo', format: String, max: WHOLE_PERCENT, gap: UNKNOWN },
    punctuality: { label: 'Puntualidad', chart: 'Puntualidad por periodo', format: percentText, formatShort: percentText, max: WHOLE_PERCENT, gap: UNKNOWN },
    lateness: { label: 'Retraso medio', chart: 'Retraso medio de los que llegan tarde por periodo', format: formatSeconds, formatShort: formatSecondsShort, gap: UNKNOWN },
}

/** Below this width the columns are so narrow that only the short figures fit. */
const TIGHT = '(max-width: 26rem)'

function Chart({ points, metric, granularity, selected, onSelect }: Pick<EvolutionProps, 'metric' | 'granularity' | 'selected' | 'onSelect'> & { readonly points: readonly EvolutionPoint[] }) {
    const { chart, format, formatShort, max, gap } = MEASURES[metric]
    const tight = useMediaQuery(TIGHT)
    const average = points.filter(point => point.value !== null).length > 1 ? averageOf(points.map(point => point.value)) : undefined

    return (
        <>
            <ColumnChart
                label={chart}
                columns={points.map(({ start, value }) => ({
                    key: start,
                    label: periodLabel(granularity, start),
                    short: shortPeriodLabel(granularity, start),
                    value,
                    selected: start === selected,
                }))}
                format={format}
                formatShort={formatShort}
                max={max}
                reference={average}
                showValues={!formatShort || !tight}
                onSelect={onSelect}
            />
            <p className={styles.hint}>
                {average !== undefined && `La línea discontinua es la media de estos periodos: ${format(Math.round(average))}. `}
                Elige un periodo para verlo.
                {/* The explanation of the dashed column is only needed if there is one. */}
                {points.some(point => point.value === null) && ` Una columna discontinua es un periodo ${gap}.`}
            </p>
        </>
    )
}

/** The most recent periods of the same map or line, to see whether it gets better or worse; choosing one opens it. */
export function Evolution({ points, instead, metrics, metric, onMetric, bare, ...chart }: EvolutionProps) {
    return (
        <Frame title="Evolución" bare={bare}>
            {metrics.length > 1 && (
                <ChoiceSwitch
                    label="Qué se mide"
                    name="evolucion"
                    options={metrics.map(value => ({ value, label: MEASURES[value].label }))}
                    value={metric}
                    onChange={onMetric}
                />
            )}
            {points ? <Chart points={points} metric={metric} {...chart} /> : instead}
        </Frame>
    )
}
