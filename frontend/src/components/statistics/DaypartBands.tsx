import { daypartCounts, peakDaypart } from '../../model'
import styles from './DaypartBands.module.css'

interface DaypartBandsProps {
    readonly counts: readonly number[]
}

/** The four parts of the day under the chart by hours, each one with the sum of its six hours; it marks the one that stands out. */
export function DaypartBands({ counts }: DaypartBandsProps) {
    const parts = daypartCounts(counts)
    const peak = peakDaypart(counts)

    return (
        <ul className={styles.bands} aria-label="Incidencias por franja del día">
            {parts.map(part => (
                <li key={part.title} className={part.title === peak?.title ? styles.peak : styles.band}>
                    <span className={styles.title}>{part.title} <span className={styles.range}>{part.range}</span></span>
                    <span className={styles.count}>{part.count}</span>
                </li>
            ))}
        </ul>
    )
}
