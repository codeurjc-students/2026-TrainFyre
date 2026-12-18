import { useDisclosure } from '../../hooks/useDisclosure'
import { compareMetrics, describeChange, formatSeconds, periodReference, shiftPeriod } from '../../model'
import { Chevron } from './Chevron'
import styles from './KeyFigures.module.css'

import type { ReactNode } from 'react'

import type { Change, Statistic } from '../../model'

interface KeyFiguresProps {
    readonly statistic: Statistic
    /** El periodo anterior: `undefined` mientras carga, `null` si no tiene estadística. */
    readonly previous: Statistic | null | undefined
    /** En el móvil solo van a la vista las dos cifras que cuentan; el resto, y las notas, tras «Más datos». */
    readonly compact?: boolean
    /** Las notas que acompañan a las cifras; en modo compacto se guardan tras «Más datos». */
    readonly children?: ReactNode
}

interface Figure {
    readonly label: string
    readonly value: string
    /** El cambio en palabras frente al periodo anterior, si hay con qué comparar. */
    readonly change?: string
    /** Si esta cifra lleva cambio cuando llega el periodo anterior: mientras tanto se le reserva el sitio. */
    readonly pending?: boolean
}

function figuresOf(statistic: Statistic, change: Change | undefined): Figure[] {
    const { metrics, granularity } = statistic

    return [
        {
            label: 'Incidencias',
            value: String(metrics.incidenceCount),
            pending: true,
            change: change && describeChange(change.incidences, amount => String(amount)),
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

/** «Más datos»: lo que no hace falta para saber cómo fue, con la explicación de cada cifra. */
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

/** Las cifras que más cuentan del periodo, una junto a otra, con lo que cambiaron frente al periodo anterior. */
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
