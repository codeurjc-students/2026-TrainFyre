import { useDailyStatistics, useLineStatistics, useStatisticRange } from '../../hooks/useStatistics'
import { affectedLines, causeLabels, formatSeconds, incidencesText, isoToday, latestPeriod, periodDays, periodDaysLabel, periodRangeLabel, statisticsAddress } from '../../model'
import { Retry } from '../Retry'
import { BoxFrame, BoxLoading } from './BoxFrame'
import { DayStrip } from './DayStrip'
import styles from './IncidencesBox.module.css'

import type { ReactNode } from 'react'
import type { BoxPeriod, StatisticQuery } from '../../model'
import type { Subject } from './BoxSubject'

function Row({ name, value, children }: { readonly name: string, readonly value: string, readonly children?: ReactNode }) {
    return (
        <div className={styles.row}>
            <dt>{name}</dt>
            <dd><strong>{value}</strong>{children}</dd>
        </div>
    )
}

/** How many lines of a map had an incidence: the time would be almost always all of it, and would say nothing. */
function AffectedLines({ query }: { readonly query: StatisticQuery }) {
    const { data } = useLineStatistics(query)

    if (!data || data.length === 0) return null

    const { affected, total } = affectedLines(data)

    return <Row name="Líneas afectadas" value={`${affected} de ${total}`} />
}

/** What happened in the last week or month that is over: which days had incidences, why and how much they affected. */
export function IncidencesBox({ map, line, period }: Subject & { readonly period: BoxPeriod }) {
    const range = useStatisticRange(map.id)
    const start = range.data && latestPeriod(period, range.data, isoToday())
    const query = start ? { mapId: map.id, lineId: line?.id, granularity: period, date: start } : undefined
    const daily = useDailyStatistics(query)
    const failed = [range, daily].find(({ error, missing }) => error && !missing)

    if (failed) return <BoxFrame map={map} line={line}><Retry error={failed.error} retry={failed.reload} bare /></BoxFrame>

    if (range.missing || daily.data?.length === 0) {
        return <BoxFrame map={map} line={line}><p>Todavía no hay datos de este periodo.</p></BoxFrame>
    }

    if (!query || !daily.data) return <BoxLoading map={map} line={line} />

    const days = periodDays(period, query.date, daily.data)

    return (
        <BoxFrame map={map} line={line} note="Datos de TrainFyre" to={statisticsAddress(query)}>
            <p className={styles.period}>{periodRangeLabel(period, query.date)}</p>
            <h2 className={styles.verdict}>{periodDaysLabel(days)}</h2>
            <DayStrip days={days} />
            {days.missing && <p className={styles.missing}>{days.missing}</p>}
            <dl className={styles.rows}>
                {days.cause && (
                    <Row name="Causa más repetida" value={causeLabels[days.cause.cause]}>
                        <span>{days.cause.count} de {incidencesText(days.cause.total)}</span>
                    </Row>
                )}
                {line ? <Row name="Tiempo afectado" value={formatSeconds(days.affectedSeconds)} /> : <AffectedLines query={query} />}
            </dl>
        </BoxFrame>
    )
}
