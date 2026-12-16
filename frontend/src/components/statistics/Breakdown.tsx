import styles from './Breakdown.module.css'

import type { ReactNode } from 'react'

export interface BreakdownRow {
    readonly key: string
    readonly label: ReactNode
    readonly value: number
}

interface BreakdownProps {
    readonly label: string
    readonly rows: readonly BreakdownRow[]
    /** Qué se dice cuando todas las filas valen cero. */
    readonly empty: string
}

/** Filas con su nombre, una barra plana proporcional y el número escrito: nunca solo la barra. */
export function Breakdown({ label, rows, empty }: BreakdownProps) {
    const shown = rows.filter(row => row.value > 0)
    const max = Math.max(1, ...shown.map(row => row.value))

    if (shown.length === 0) return <p className={styles.empty}>{empty}</p>

    return (
        <ul className={styles.rows} aria-label={label}>
            {shown.map(row => (
                <li key={row.key} className={styles.row}>
                    <span className={styles.name}>{row.label}</span>
                    <span className={styles.track} aria-hidden="true">
                        <span className={styles.bar} style={{ width: `${(row.value / max) * 100}%` }} />
                    </span>
                    <span className={styles.count}>{row.value}</span>
                </li>
            ))}
        </ul>
    )
}

