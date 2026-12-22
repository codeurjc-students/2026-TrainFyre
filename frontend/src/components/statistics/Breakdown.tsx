import { useState } from 'react'

import { Button } from '../ui/Button'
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
    /** What is said when every row is zero. */
    readonly empty: string
    /** With a limit, the rows with the highest values are seen and the others on request: on a narrow screen thirteen rows in a row are tiring. */
    readonly limit?: number
}

/** Rows with their name, a flat proportional bar and the written number: never only the bar. */
export function Breakdown({ label, rows, empty, limit }: BreakdownProps) {
    const [expanded, setExpanded] = useState(false)
    const withValue = rows.filter(row => row.value > 0)
    const max = Math.max(1, ...withValue.map(row => row.value))
    const capped = limit !== undefined && !expanded && withValue.length > limit
    const shown = capped ? [...withValue].sort((a, b) => b.value - a.value).slice(0, limit) : withValue

    if (withValue.length === 0) return <p className={styles.empty}>{empty}</p>

    return (
        <>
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
        {limit !== undefined && withValue.length > limit && (
            <Button compact onClick={() => setExpanded(value => !value)}>
                {expanded ? 'Ver menos' : `Ver las ${withValue.length}`}
            </Button>
        )}
        </>
    )
}

