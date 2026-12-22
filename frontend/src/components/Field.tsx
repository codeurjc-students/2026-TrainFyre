import { useId } from 'react'

import { useInlineValidation } from '../hooks/useInlineValidation'
import styles from './Field.module.css'

import type { ReactNode } from 'react'

interface FieldProps {
    readonly label: string
    readonly hint?: string
    readonly children: ReactNode
}

/** A field with its label, its hint and, if it does not meet what is asked, the reason inline. */
export function Field({ label, hint, children }: FieldProps) {
    const hintId = useId()
    const { message, errorId, ref, handlers } = useInlineValidation(hint ? hintId : undefined)

    return (
        <div className={styles.field} ref={ref} {...handlers}>
            {/* The label only wraps its text and the control: this way the name of the field is its label and nothing else. */}
            <label className={styles.control}>
                <span className={styles.label}>{label}</span>
                {children}
            </label>
            {hint && <small id={hintId} className={styles.hint}>{hint}</small>}
            {message && <small id={errorId} className={styles.error} role="alert">{message}</small>}
        </div>
    )
}
