import { daypartCounts } from '../../model'
import styles from './DaypartBands.module.css'

interface DaypartBandsProps {
    readonly counts: readonly number[]
}

/** Las cuatro franjas del día bajo la gráfica por horas, cada una con lo que suman sus seis horas. */
export function DaypartBands({ counts }: DaypartBandsProps) {
    const parts = daypartCounts(counts)
    const peak = Math.max(...parts.map(part => part.count))

    return (
        <ul className={styles.bands} aria-label="Incidencias por franja del día">
            {parts.map(part => (
                <li key={part.title} className={part.count > 0 && part.count === peak ? styles.peak : styles.band}>
                    <span className={styles.title}>{part.title} <span className={styles.range}>{part.range}</span></span>
                    <span className={styles.count}>{part.count}</span>
                </li>
            ))}
        </ul>
    )
}
