import { scoreText, serviceText, vehicleCount } from '../../model'
import styles from './Reliability.module.css'
import { Stamp } from './Stamp'

import type { LineType, Punctuality, ScoredFigures } from '../../model'

interface PartProps {
    readonly name: string
    readonly detail: string
    readonly value: number
}

function Part({ name, detail, value }: PartProps) {
    return (
        <li className={styles.part}>
            <span>
                <strong className={styles.name}>{name}</strong>
                <span className={styles.detail}>{detail}</span>
            </span>
            <b className={styles.value}>{value}</b>
            <span className={styles.track} aria-hidden="true"><span className={styles.bar} style={{ width: `${value}%` }} /></span>
        </li>
    )
}

interface ReliabilityProps {
    readonly figures: ScoredFigures
    readonly period: Pick<Punctuality, 'granularity' | 'periodStart'>
    /** What runs: it gives the word for it. */
    readonly type: LineType
    /** What the score is of, for its stamp. */
    readonly name: string
}

/** Where the score comes from: its two parts, with what each one is calculated with, and their mean. */
export function Reliability({ figures, period, type, name }: ReliabilityProps) {
    return (
        <div className={styles.reliability}>
            <Stamp score={figures.reliability} name={name} granularity={period.granularity} periodStart={period.periodStart} />
            <div>
                <ul className={styles.parts} aria-label="De qué sale la nota">
                    <Part name="Puntualidad" detail={`${figures.onTime} de ${vehicleCount(figures.known, type)} a tiempo`} value={figures.onTimePercentage} />
                    <Part name="Servicio" detail={serviceText(figures, type)} value={figures.servicePercentage} />
                </ul>
                <p className={styles.sum}>La nota es la media de las dos: {scoreText(figures)}.</p>
            </div>
        </div>
    )
}
