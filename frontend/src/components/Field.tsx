import styles from './Field.module.css'

import type { ReactNode } from 'react'

interface FieldProps {
    readonly label: string
    readonly hint?: string
    readonly children: ReactNode
}

export function Field({ label, hint, children }: FieldProps) {
    return (
        <label className={styles.field}>
            <span className={styles.label}>{label}</span>
            {children}
            {hint && <small className={styles.hint}>{hint}</small>}
        </label>
    )
}
