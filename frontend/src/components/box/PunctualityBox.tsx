import { usePunctuality } from '../../hooks/useStatistics'
import { arrivalRows, formatSeconds, percentText, statisticsAddress, vehicleTypeOf, vehicleWord } from '../../model'
import { Breakdown } from '../statistics/Breakdown'
import { Figure, PeriodLine } from './BoxData'
import { BoxFrame, BoxLoading } from './BoxFrame'
import { Failed } from './BoxPeriod'
import styles from './BoxData.module.css'

import type { PeriodSubject } from './BoxPeriod'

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
            <Breakdown label={`Cómo llegan los ${vehicles}`} empty="" rows={arrivalRows(whole).map(({ key, label, count }) => ({ key, label, value: count }))} />
        </BoxFrame>
    )
}
