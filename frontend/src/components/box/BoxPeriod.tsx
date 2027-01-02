import { useLatestPeriod } from '../../hooks/useStatistics'
import { Retry } from '../Retry'
import { BoxFrame, BoxLoading } from './BoxFrame'

import type { ReactNode } from 'react'
import type { BoxPeriod as Period, StatisticQuery } from '../../model'
import type { Subject } from './BoxSubject'

/** What a box of a period needs: what it is about and which period it is. */
export interface PeriodSubject extends Subject {
    readonly query: StatisticQuery
}

interface BoxPeriodProps {
    readonly subject: Subject
    readonly period: Period
    readonly children: (subject: PeriodSubject) => ReactNode
}

/** A box whose period has no data yet. */
export function WithoutData(subject: Subject) {
    return <BoxFrame {...subject}><p>Todavía no hay datos de este periodo.</p></BoxFrame>
}

/** A box whose data could not be loaded. */
export function Failed({ error, retry, ...subject }: Subject & { readonly error: string, readonly retry: () => void }) {
    return <BoxFrame {...subject}><Retry error={error} retry={retry} bare /></BoxFrame>
}

/** Finds the last week or month that is over, so that a box never stays in an old one. */
export function BoxPeriod({ subject, period, children }: BoxPeriodProps) {
    const { query, missing, error, reload } = useLatestPeriod(subject.map.id, subject.line?.id, period)

    if (missing) return <WithoutData {...subject} />
    if (error) return <Failed {...subject} error={error} retry={reload} />

    return query ? <>{children({ ...subject, query })}</> : <BoxLoading {...subject} />
}
