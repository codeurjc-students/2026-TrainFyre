import { useDisclosure } from '../../hooks/useDisclosure'
import { affectedLines, compareResults, describeChange, formatSeconds, isScored, percentText, periodReference, shiftPeriod, vehicleCount } from '../../model'
import { Chevron } from './Chevron'
import styles from './KeyFigures.module.css'

import type { ReactNode } from 'react'

import type { Change, LineType, PeriodResult, PunctualityFigures } from '../../model'

/** How the ones of the period arrived and what they are, to call them by their name. */
export interface Arrived {
    readonly figures: PunctualityFigures
    readonly type: LineType
}

interface KeyFiguresProps {
    readonly result: PeriodResult
    /** Nothing if it could not be loaded; there are no figures either if too few arrivals are known. */
    readonly arrived?: Arrived
    /** The previous period: `undefined` while it loads, `null` if it has no statistic. */
    readonly previous: PeriodResult | null | undefined
    /** On phones only the two figures that matter are in view; the rest, and the notes, are behind «Más datos». */
    readonly compact?: boolean
    /** The notes that go with the figures; in compact mode they are kept behind «Más datos». */
    readonly children?: ReactNode
}

interface Figure {
    readonly label: string
    readonly value: string
    /** What the value is of, if the label does not say it. */
    readonly detail?: string
    /** The change in words against the previous period, if there is something to compare with. */
    readonly change?: string
    /** Whether this figure has a change when the previous period arrives: until then its place is reserved. */
    readonly pending?: boolean
}

/** How much the incidences affected: a map by its lines, a line by its time. */
function affectedFigure({ statistic, lines }: PeriodResult, change: Change | undefined): Figure {
    if (lines) {
        const { affected, total } = affectedLines(lines)

        return {
            label: 'Líneas afectadas',
            value: `${affected} de ${total}`,
            pending: true,
            change: change && describeChange(change.affected, String),
        }
    }

    return {
        label: 'Tiempo afectado',
        value: formatSeconds(statistic.metrics.affectedSeconds),
        pending: true,
        change: change && describeChange(change.affected, formatSeconds),
    }
}

/** The score, how many arrive on time and how late the others are. */
function arrivalFigures({ figures, type }: Arrived): Figure[] {
    if (!isScored(figures)) return []

    return [
        { label: 'Fiabilidad', value: String(figures.reliability), detail: 'de 100' },
        { label: 'Llegan a tiempo', value: percentText(figures.onTimePercentage), detail: `${figures.onTime} de ${vehicleCount(figures.known, type)}` },
        ...(figures.meanLatenessSeconds === null ? [] : [{ label: 'Los que llegan tarde', value: formatSeconds(figures.meanLatenessSeconds), detail: 'de media' }]),
    ]
}

function figuresOf(result: PeriodResult, change: Change | undefined, arrived: Arrived | undefined): Figure[] {
    const { metrics, granularity } = result.statistic

    return [
        {
            label: 'Incidencias',
            value: String(metrics.incidenceCount),
            pending: true,
            change: change && describeChange(change.incidences, String),
        },
        ...(arrived ? arrivalFigures(arrived) : []),
        affectedFigure(result, change),
        ...(result.lines ? [] : [{
            label: granularity === 'DAY' ? 'La más larga' : 'Máximo en un día',
            value: formatSeconds(metrics.longestSeconds),
        }]),
        {
            label: 'Afectaron al servicio',
            value: `${metrics.lastingIncidenceCount} de ${metrics.incidenceCount}`,
        },
    ]
}

interface FigureListProps {
    readonly figures: readonly Figure[]
    readonly previous: PeriodResult | null | undefined
    readonly reference: string
}

function FigureList({ figures, previous, reference }: FigureListProps) {
    return (
        <dl className={styles.figures}>
            {figures.map(figure => (
                <div key={figure.label} className={styles.figure}>
                    <dt className={styles.label}>{figure.label}</dt>
                    <dd className={styles.value}>{figure.value}</dd>
                    {figure.detail && <dd className={styles.change}>{figure.detail}</dd>}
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
                        <p className={styles.gloss}>Las incidencias informativas se cuentan, pero no afectan al servicio.</p>
                        {children}
                    </div>
                )}
            </div>
        </div>
    )
}

/** The figures that matter most in the period, side by side, with what changed against the previous period. */
export function KeyFigures({ result, arrived, previous, compact = false, children }: KeyFiguresProps) {
    const { granularity, periodStart } = result.statistic
    const change = previous ? compareResults(result, previous) : undefined
    const reference = periodReference(granularity, shiftPeriod(granularity, periodStart, -1))
    const figures = figuresOf(result, change, arrived)

    if (!compact) return <FigureList figures={figures} previous={previous} reference={reference} />

    return (
        <>
            <FigureList figures={figures.slice(0, 2)} previous={previous} reference={reference} />
            <MoreData figures={figures.slice(2)} previous={previous} reference={reference}>{children}</MoreData>
        </>
    )
}
