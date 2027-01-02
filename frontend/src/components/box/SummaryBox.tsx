import { useDailyStatistics, usePunctuality } from '../../hooks/useStatistics'
import { formatSeconds, isScored, percentText, periodDays, statisticsAddress, vehicleTypeOf, vehicleWord } from '../../model'
import { AffectedLines, Figure, Meter, MissingDays, PeriodLine, Row, Rows } from './BoxData'
import { BoxFrame, BoxLoading } from './BoxFrame'
import { Failed, WithoutData } from './BoxPeriod'

import type { LineType, PeriodDays, ScoredFigures } from '../../model'
import type { PeriodSubject } from './BoxPeriod'

/** The score of the period and the figures that it comes from. */
function Scored({ figures, days, type }: { readonly figures: ScoredFigures, readonly days: PeriodDays, readonly type: LineType }) {
    const vehicles = vehicleWord(figures.trips, type)

    return (
        <>
            <Row name={`${vehicles.charAt(0).toUpperCase()}${vehicles.slice(1)} a tiempo`} value={percentText(figures.onTimePercentage)} />
            <Row name="Cancelados" value={`${figures.cancelled} de ${figures.trips}`} />
            <Row name="Incidencias" value={String(days.incidences)} />
        </>
    )
}

/** How a period went: its score or, if it is not known how they arrived, its incidences. */
export function SummaryBox({ query, ...subject }: PeriodSubject) {
    const { map, line } = subject
    const daily = useDailyStatistics(query)
    const punctuality = usePunctuality(query)
    const failed = [daily, punctuality].find(({ error }) => error)

    if (failed) return <Failed {...subject} error={failed.error} retry={failed.reload} />
    if (!daily.data || !punctuality.data) return <BoxLoading {...subject} />
    if (daily.data.length === 0) return <WithoutData {...subject} />

    const days = periodDays(query.granularity, query.date, daily.data)
    const figures = punctuality.data.whole
    const scored = isScored(figures)

    return (
        <BoxFrame {...subject} note={scored ? 'Medido por TrainFyre' : 'Datos de TrainFyre'} to={statisticsAddress(query)}>
            <PeriodLine query={query} />
            {scored
                ? <><Figure value={String(figures.reliability)}>de 100 en fiabilidad</Figure><Meter percent={figures.reliability} /></>
                : <Figure value={String(days.incidences)}>{days.incidences === 1 ? 'incidencia' : 'incidencias'}</Figure>}
            <Rows>
                {scored
                    ? <Scored figures={figures} days={days} type={vehicleTypeOf(map, line)} />
                    : <Row name="Días con incidencias" value={`${days.affected} de ${days.known}`} />}
                {!scored && line && <Row name="Tiempo afectado" value={formatSeconds(days.affectedSeconds)} />}
                {!line && <AffectedLines query={query} />}
            </Rows>
            <MissingDays text={days.missing} />
        </BoxFrame>
    )
}
