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
    /** Qué se dice cuando todas las filas valen cero. */
    readonly empty: string
    /** Con tope, se ven las que más valen y las demás a petición: en una pantalla estrecha trece filas seguidas cansan. */
    readonly limit?: number
}

/** Filas con su nombre, una barra plana proporcional y el número escrito: nunca solo la barra. */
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

