import { useId } from 'react'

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
    const hintId = useId()
    const { message, errorId, ref, handlers } = useInlineValidation(hint ? hintId : undefined)

    return (
        <div className={styles.field} ref={ref} {...handlers}>
            {/* La etiqueta solo envuelve su texto y el control: así el nombre del campo es su etiqueta y nada más. */}
            <label className={styles.control}>
                <span className={styles.label}>{label}</span>
                {children}
            </label>
            {hint && <small id={hintId} className={styles.hint}>{hint}</small>}
            {message && <small id={errorId} className={styles.error} role="alert">{message}</small>}
        </div>
    )
}
