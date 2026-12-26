import { causeLabels, dayLabels, formatSeconds, hourLabel, peakDaypart, severityOrder, whenSummary } from '../../model'
import { SeverityBadge } from '../ui/Badge'
import { Breakdown } from './Breakdown'
import { ColumnChart } from './ColumnChart'
import { DaypartBands } from './DaypartBands'
import styles from './DetailSections.module.css'

import type { Cause, Statistic, StatisticMetrics } from '../../model'

const HOUR_AXIS_EVERY = 3
const WEEKDAY_AXIS = ['lun', 'mar', 'mié', 'jue', 'vie', 'sáb', 'dom'] as const

function DaypartNote({ metrics }: { readonly metrics: StatisticMetrics }) {
    const counts = metrics.countByStartHour
    const peak = peakDaypart(counts)

    if (!peak) return <p className={styles.daypart}>{whenSummary(metrics)}.</p>

    return (
        <p className={styles.daypart}>
            Empiezan sobre todo por <strong>{peak.name}</strong> ({peak.hours}): {peak.count} de {counts.reduce((sum, count) => sum + count, 0)}.
        </p>
    )
}

/** When incidences start: by hour, by part of the day and, if there is more than one day, by day of the week. */
export function When({ statistic }: { readonly statistic: Statistic }) {
    const { granularity, metrics } = statistic
    const someStarted = metrics.countByStartHour.some(count => count > 0)

    return (
        <>
            {someStarted && (
                <>
                    <h3 className={styles.chartTitle}>Por hora del día</h3>
                    <ColumnChart
                        label="Incidencias por hora de inicio"
                        columns={metrics.countByStartHour.map((value, hour) => ({
                            key: String(hour),
                            label: hourLabel(hour),
                            short: hour % HOUR_AXIS_EVERY === 0 ? String(hour) : '',
                            value,
                        }))}
                        format={String}
                    />
                    <DaypartBands counts={metrics.countByStartHour} />
                </>
            )}
            {someStarted && granularity !== 'DAY' && (
                <>
                    <h3 className={styles.chartTitle}>Por día de la semana</h3>
                    <ColumnChart
                        label="Incidencias por día de la semana de inicio"
                        columns={metrics.countByWeekday.map((value, day) => ({
                            key: String(day),
                            label: Object.values(dayLabels)[day],
                            short: WEEKDAY_AXIS[day],
                            value,
                        }))}
                        format={String}
                        showValues
                    />
                </>
            )}
            <DaypartNote metrics={metrics} />
            <p className={styles.note}>Solo cuentan las incidencias con duración, en el día en que empiezan.</p>
        </>
    )
}

interface WhyProps {
    readonly metrics: StatisticMetrics
    readonly hasLine: boolean
    /** With a limit, each breakdown shows the rows with the highest values and the rest on request. */
    readonly limit?: number
}

/** Why they happen: breakdown by severity and by cause. */
export function Why({ metrics, hasLine, limit }: WhyProps) {
    return (
        <>
            <h3 className={styles.chartTitle}>Por gravedad</h3>
            <Breakdown
                label="Incidencias por gravedad"
                empty="No hubo incidencias."
                limit={limit}
                rows={severityOrder.map(severity => ({
                    key: severity,
                    label: <SeverityBadge severity={severity} />,
                    value: metrics.countBySeverity[severity],
                }))}
            />
            <h3 className={styles.chartTitle}>Por causa</h3>
            <Breakdown
                label="Incidencias por causa"
                empty="No hubo incidencias."
                limit={limit}
                rows={Object.entries(causeLabels).map(([cause, label]) => ({
                    key: cause,
                    label,
                    value: metrics.countByCause[cause as Cause],
                }))}
            />
            <p className={styles.note}>
                {hasLine
                    ? `La más larga: ${formatSeconds(metrics.longestSeconds)}. Tiempo sumado de todas: ${formatSeconds(metrics.totalSeconds)}.`
                    : 'En un mapa, una incidencia que afecta a varias líneas cuenta una sola vez.'}
            </p>
        </>
    )
}
