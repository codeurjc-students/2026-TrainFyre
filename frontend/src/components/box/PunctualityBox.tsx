import { usePunctuality } from '../../hooks/useStatistics'
import { arrivalRows, formatSeconds, percentText, statisticsAddress, vehicleTypeOf, vehicleWord, WHOLE_PERCENT } from '../../model'
import { Figure, Meter, PeriodLine } from './BoxData'
import { BoxFrame, BoxLoading } from './BoxFrame'
import { Failed } from './BoxPeriod'
import styles from './BoxData.module.css'

import type { ArrivalRow } from '../../model'
import type { PeriodSubject } from './BoxPeriod'

/** How they arrived, one row for each, with the bars against the longest one. */
function Arrivals({ rows, label }: { readonly rows: readonly ArrivalRow[], readonly label: string }) {
    const most = Math.max(1, ...rows.map(({ count }) => count))

    return (
        <ul className={styles.arrivals} aria-label={label}>
            {rows.map(({ key, label: name, count }) => (
                <li key={key} className={styles.arrival}>
                    <span>{name}</span>
                    <Meter percent={(count / most) * WHOLE_PERCENT} />
                    <strong>{count}</strong>
                </li>
            ))}
        </ul>
    )
}

/** How many arrived on time in a period and how late the others were. */
export function PunctualityBox({ query, ...subject }: PeriodSubject) {
    const { data, error, reload } = usePunctuality(query)

    if (error) return <Failed {...subject} error={error} retry={reload} />
    if (!data) return <BoxLoading {...subject} />

    const { whole } = data
    const vehicles = vehicleWord(0, vehicleTypeOf(subject.map, subject.line))

    if (whole.onTimePercentage === null) {
        return <BoxFrame {...subject}><p>No se sabe cómo llegaron los {vehicles} en este periodo.</p></BoxFrame>
    }

    return (
        <BoxFrame {...subject} note="Medido por TrainFyre" to={statisticsAddress(query, 'fiabilidad')}>
            <PeriodLine query={query} />
            <Figure value={percentText(whole.onTimePercentage)}>de los {vehicles} a tiempo</Figure>
            {whole.meanLatenessSeconds !== null && <p className={styles.note}>Los que llegan tarde, {formatSeconds(whole.meanLatenessSeconds)} de media</p>}
            <Arrivals label={`Cómo llegan los ${vehicles}`} rows={arrivalRows(whole)} />
        </BoxFrame>
    )
}
