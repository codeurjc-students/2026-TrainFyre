import { useId, useState } from 'react'

import { useInlineValidation } from '../hooks/useInlineValidation'
import styles from './Field.module.css'
import { Button } from './ui/Button'

interface PasswordFieldProps {
    readonly label: string
    readonly hint?: string
    readonly name: string
    readonly required?: boolean
    readonly minLength?: number
    readonly maxLength?: number
    readonly autoComplete: 'current-password' | 'new-password'
    readonly enterKeyHint?: 'next' | 'go'
    /** De qué es el botón de mostrar, si no basta la etiqueta: «Mostrar repetición de la contraseña». */
    readonly subject?: string
}

/**
 * Un campo de contraseña con «Mostrar»: en el móvil, teclear doce caracteres a ciegas es la causa más habitual de un
 * acceso fallido. Va como etiqueta y campo hermanos, porque un botón no puede ir dentro de una etiqueta.
 */
export function PasswordField({ label, hint, name, required, minLength, maxLength, autoComplete, enterKeyHint, subject }: PasswordFieldProps) {
    const [visible, setVisible] = useState(false)
    const id = useId()
    const hintId = useId()
    const { message, errorId, handlers } = useInlineValidation(hint ? hintId : undefined)

    return (
        <div className={styles.field} {...handlers}>
            <label className={styles.label} htmlFor={id}>{label}</label>
            <div className={styles.row}>
                <input
                    id={id}
                    name={name}
                    type={visible ? 'text' : 'password'}
                    required={required}
                    minLength={minLength}
                    maxLength={maxLength}
                    autoComplete={autoComplete}
                    autoCapitalize="none"
                    spellCheck={false}
                    enterKeyHint={enterKeyHint}
                    aria-describedby={hint ? hintId : undefined}
                />
                <Button onClick={() => setVisible(value => !value)} aria-label={`${visible ? 'Ocultar' : 'Mostrar'} ${subject ?? label.toLowerCase()}`}>
                    {visible ? 'Ocultar' : 'Mostrar'}
                </Button>
            </div>
            {hint && <small id={hintId} className={styles.hint}>{hint}</small>}
            {message && <small id={errorId} className={styles.error} role="alert">{message}</small>}
        </div>
    )
}
