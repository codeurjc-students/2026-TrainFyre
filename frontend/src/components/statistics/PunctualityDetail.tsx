import { arrivalRows, daypartFigures, isScored, percentText, vehicleCount, vehicleWord } from '../../model'
import { Breakdown } from './Breakdown'
import detail from './DetailSections.module.css'
import styles from './PunctualityDetail.module.css'
import { Reliability } from './Reliability'

import type { DaypartFigures, LineType, Punctuality, PunctualityFigures } from '../../model'

interface ArrivalsProps {
    readonly figures: PunctualityFigures
    /** What runs: it gives the word for it. */
    readonly type: LineType
}

/** The ones that do not count, because it is not known how they arrived. */
function UnknownNote({ figures: { trips, known }, type }: ArrivalsProps) {
    const unknown = trips - known

    if (unknown === 0) return null

    return unknown === 1
        ? <>De otro {vehicleWord(1, type)} no se sabe cómo llegó y no cuenta. </>
        : <>De otros {vehicleCount(unknown, type)} no se sabe cómo llegaron y no cuentan. </>
}

/** How they arrive: on time, how late or not at all. Without figures if too few are known. */
export function Arrivals({ figures, type }: ArrivalsProps) {
    const isKnown = figures.onTimePercentage !== null

    return (
        <>
            {isKnown ? (
                <Breakdown
                    label={`Cómo llegan los ${vehicleWord(figures.trips, type)}`}
                    empty=""
                    rows={arrivalRows(figures).map(row => ({
                        key: row.key,
                        label: <>{row.label}{row.detail && <span className={styles.detail}>{row.detail}</span>}</>,
                        value: row.count,
                    }))}
                />
            ) : (
                <p className={styles.unknown}>
                    Solo se sabe cómo llegaron {figures.known} de {vehicleCount(figures.trips, type)}: hace falta al menos la mitad para dar una nota.
                </p>
            )}
            <p className={detail.note}>
                {isKnown && <UnknownNote figures={figures} type={type} />}
                Medido por TrainFyre en la última parada: no es una cifra oficial.
            </p>
        </>
    )
}

function DaypartRow({ title, range, figures: { onTime, known, onTimePercentage } }: DaypartFigures) {
    return (
        <li className={styles.row}>
            <span className={styles.name}>{title}<span className={styles.detail}>{range}</span></span>
            <span className={styles.track} aria-hidden="true">
                <span className={styles.bar} style={{ width: `${onTimePercentage ?? 0}%` }} />
            </span>
            {onTimePercentage === null
                ? <span className={styles.missing}>No se sabe</span>
                : <span className={styles.figure}><b>{percentText(onTimePercentage)}</b><span className={styles.detail}>{onTime} de {known}</span></span>}
        </li>
    )
}

export interface PunctualityProps {
    readonly punctuality: Punctuality
    /** What runs: it gives the word for it. */
    readonly type: LineType
}

export interface PunctualitySectionProps extends PunctualityProps {
    /** What the score is of. */
    readonly name: string
}

/** At what times they arrive on time, by part of the day; by hour a line would have too few to say anything. */
export function ArrivalTimes({ punctuality, type }: PunctualityProps) {
    return (
        <>
            <ul className={styles.rows} aria-label="Los que llegan a tiempo por franja del día">
                {daypartFigures(punctuality).map(part => <DaypartRow key={part.title} {...part} />)}
            </ul>
            <p className={detail.note}>Por la hora de salida de cada {vehicleWord(1, type)}.</p>
        </>
    )
}

/** The score and where it comes from, in one column, inside a folding section. */
export function PunctualitySection({ punctuality, type, name }: PunctualitySectionProps) {
    const { whole } = punctuality

    return (
        <>
            {isScored(whole) && (
                <>
                    <h3 className={detail.chartTitle}>Por qué tiene un {whole.reliability}</h3>
                    <Reliability figures={whole} period={punctuality} type={type} name={name} />
                </>
            )}
            <h3 className={detail.chartTitle}>Cómo llegan</h3>
            <Arrivals figures={whole} type={type} />
            <h3 className={detail.chartTitle}>A qué horas</h3>
            <ArrivalTimes punctuality={punctuality} type={type} />
        </>
    )
}
