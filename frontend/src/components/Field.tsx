import { useInlineValidation } from '../hooks/useInlineValidation'
import styles from './Field.module.css'

import type { ReactNode } from 'react'

interface FieldProps {
    readonly label: string
    readonly hint?: string
    readonly children: ReactNode
}

/** Un campo con su etiqueta, su pista y, si no cumple lo que se pide, el motivo en línea. */
export function Field({ label, hint, children }: FieldProps) {
    const { message, errorId, handlers } = useInlineValidation()

    return (
        <label className={styles.field} {...handlers}>
            <span className={styles.label}>{label}</span>
            {children}
            {hint && <small className={styles.hint}>{hint}</small>}
            {message && <small id={errorId} className={styles.error} role="alert">{message}</small>}
        </label>
    )
}
