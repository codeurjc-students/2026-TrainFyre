import { affectedLines, periodRangeLabel } from '../../model'
import { useLineStatistics } from '../../hooks/useStatistics'
import styles from './BoxData.module.css'

import type { ReactNode } from 'react'
import type { StatisticQuery } from '../../model'

/** The pieces that the boxes of a period are made of. */

/** Which days the box is about, always with its dates: the box changes by itself when another period is over. */
export function PeriodLine({ query: { granularity, date } }: { readonly query: StatisticQuery }) {
    return <p className={styles.period}>{periodRangeLabel(granularity, date)}</p>
}

/** The figure that the box is about, large, with what it is beside it. */
export function Figure({ value, children }: { readonly value: string, readonly children: ReactNode }) {
    return <h2 className={styles.figure}><strong>{value}</strong>{' '}{children}</h2>
}

/** A flat bar that repeats a figure that is written beside it. */
export function Meter({ percent }: { readonly percent: number }) {
    return <span className={styles.track} aria-hidden="true"><span className={styles.bar} style={{ width: `${percent}%` }} /></span>
}

export function Rows({ children }: { readonly children: ReactNode }) {
    return <dl className={styles.rows}>{children}</dl>
}

export function Row({ name, value, children }: { readonly name: string, readonly value: string, readonly children?: ReactNode }) {
    return (
        <div className={styles.row}>
            <dt>{name}</dt>
            <dd><strong>{value}</strong>{children}</dd>
        </div>
    )
}

/** Which days there is data of, if some are missing. */
export function MissingDays({ text }: { readonly text?: string }) {
    return text ? <p className={styles.missing}>{text}</p> : null
}

/** How many lines of a map had an incidence: the time would be almost always all of it, and would say nothing. */
export function AffectedLines({ query }: { readonly query: StatisticQuery }) {
    const { data } = useLineStatistics(query)

    if (!data || data.length === 0) return null

    const { affected, total } = affectedLines(data)

    return <Row name="Líneas afectadas" value={`${affected} de ${total}`} />
}
