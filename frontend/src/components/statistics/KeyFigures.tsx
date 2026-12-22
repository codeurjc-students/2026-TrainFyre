import { useDisclosure } from '../../hooks/useDisclosure'
import { compareMetrics, describeChange, formatSeconds, periodReference, shiftPeriod } from '../../model'
import { Chevron } from './Chevron'
import styles from './KeyFigures.module.css'

import type { ReactNode } from 'react'

import type { Change, Statistic } from '../../model'

interface KeyFiguresProps {
    readonly statistic: Statistic
    /** The previous period: `undefined` while it loads, `null` if it has no statistic. */
    readonly previous: Statistic | null | undefined
    /** On phones only the two figures that matter are in view; the rest, and the notes, are behind «Más datos». */
    readonly compact?: boolean
    /** The notes that go with the figures; in compact mode they are kept behind «Más datos». */
    readonly children?: ReactNode
}

interface Figure {
    readonly label: string
    readonly value: string
    /** The change in words against the previous period, if there is something to compare with. */
    readonly change?: string
    /** Whether this figure has a change when the previous period arrives: until then its place is reserved. */
    readonly pending?: boolean
}

function figuresOf(statistic: Statistic, change: Change | undefined): Figure[] {
    const { metrics, granularity } = statistic

    return [
        {
            label: 'Incidencias',
            value: String(metrics.incidenceCount),
            pending: true,
            change: change && describeChange(change.incidences, String),
        },
        {
            label: 'Tiempo afectado',
            value: formatSeconds(metrics.affectedSeconds),
            pending: true,
            change: change && describeChange(change.affectedSeconds, formatSeconds),
        },
        {
            label: granularity === 'DAY' ? 'La más larga' : 'Máximo en un día',
            value: formatSeconds(metrics.longestSeconds),
        },
        {
            label: 'Con duración conocida',
            value: `${metrics.lastingIncidenceCount} de ${metrics.incidenceCount}`,
        },
    ]
}

interface FigureListProps {
    readonly figures: readonly Figure[]
    readonly previous: Statistic | null | undefined
    readonly reference: string
}

function FigureList({ figures, previous, reference }: FigureListProps) {
    return (
        <dl className={styles.figures}>
            {figures.map(figure => (
                <div key={figure.label} className={styles.figure}>
                    <dt className={styles.label}>{figure.label}</dt>
                    <dd className={styles.value}>{figure.value}</dd>
                    {previous === undefined && figure.pending && <dd className={styles.change} aria-hidden="true">&nbsp;</dd>}
                    {figure.change && (
                        <dd className={styles.change}>
                            {figure.change === 'igual' ? 'Igual' : figure.change} que {reference}
                        </dd>
                    )}
                </div>
            ))}
        </dl>
    )
}

/** «Más datos»: what is not needed to know how it went, with the explanation of each figure. */
function MoreData({ figures, previous, reference, children }: FigureListProps & { readonly children?: ReactNode }) {
    const { open, panelId, toggle } = useDisclosure()

    return (
        <div className={styles.more}>
            <button type="button" className={styles.toggle} aria-expanded={open} aria-controls={panelId} onClick={toggle}>
                Más datos
                <Chevron direction="down" turned={open} />
            </button>
            <div id={panelId} className={styles.moreBody} hidden={!open}>
                {open && (
                    <div className={`${styles.moreBody} reveal`}>
                        <FigureList figures={figures} previous={previous} reference={reference} />
                        <p className={styles.gloss}>Las incidencias informativas no tienen duración, así que no suman tiempo afectado.</p>
                        {children}
                    </div>
                )}
            </div>
        </div>
    )
}

/** The figures that matter most in the period, side by side, with what changed against the previous period. */
export function KeyFigures({ statistic, previous, compact = false, children }: KeyFiguresProps) {
    const change = previous ? compareMetrics(statistic.metrics, previous.metrics) : undefined
    const reference = periodReference(statistic.granularity, shiftPeriod(statistic.granularity, statistic.periodStart, -1))
    const figures = figuresOf(statistic, change)

    if (!compact) return <FigureList figures={figures} previous={previous} reference={reference} />

    return (
        <>
            <FigureList figures={figures.slice(0, 2)} previous={previous} reference={reference} />
            <MoreData figures={figures.slice(2)} previous={previous} reference={reference}>{children}</MoreData>
        </>
    )
}
