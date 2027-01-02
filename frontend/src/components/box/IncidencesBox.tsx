import { useDailyStatistics } from '../../hooks/useStatistics'
import { causeLabels, formatSeconds, incidencesText, periodDays, periodDaysLabel, statisticsAddress } from '../../model'
import { AffectedLines, MissingDays, PeriodLine, Row, Rows } from './BoxData'
import { BoxFrame, BoxLoading } from './BoxFrame'
import { Failed, WithoutData } from './BoxPeriod'
import { DayStrip } from './DayStrip'
import styles from './BoxData.module.css'

import type { PeriodSubject } from './BoxPeriod'

/** What happened in a period: which days had incidences, why and how much they affected. */
export function IncidencesBox({ query, ...subject }: PeriodSubject) {
    const { data, error, reload } = useDailyStatistics(query)

    if (error) return <Failed {...subject} error={error} retry={reload} />
    if (!data) return <BoxLoading {...subject} />
    if (data.length === 0) return <WithoutData {...subject} />

    const days = periodDays(query.granularity, query.date, data)

    return (
        <BoxFrame {...subject} note="Datos de TrainFyre" to={statisticsAddress(query)}>
            <PeriodLine query={query} />
            <h2 className={styles.verdict}>{periodDaysLabel(days)}</h2>
            <DayStrip days={days} />
            <MissingDays text={days.missing} />
            <Rows>
                {days.cause && (
                    <Row name="Causa más repetida" value={causeLabels[days.cause.cause]}>
                        <span>{days.cause.count} de {incidencesText(days.cause.total)}</span>
                    </Row>
                )}
                {subject.line ? <Row name="Tiempo afectado" value={formatSeconds(days.affectedSeconds)} /> : <AffectedLines query={query} />}
            </Rows>
        </BoxFrame>
    )
}
