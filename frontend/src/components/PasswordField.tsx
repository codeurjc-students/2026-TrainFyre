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
}

/**
 * Un campo de contraseña con «Mostrar»: en el móvil, teclear doce caracteres a ciegas es la causa más habitual de un
 * acceso fallido. Va como etiqueta y campo hermanos, porque un botón no puede ir dentro de una etiqueta.
 */
export function PasswordField({ label, hint, name, required, minLength, maxLength, autoComplete, enterKeyHint }: PasswordFieldProps) {
    const [visible, setVisible] = useState(false)
    const { message, errorId, handlers } = useInlineValidation()
    const id = useId()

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
                />
                <Button onClick={() => setVisible(value => !value)} aria-label={`${visible ? 'Ocultar' : 'Mostrar'} ${label.toLowerCase()}`}>
                    {visible ? 'Ocultar' : 'Mostrar'}
                </Button>
            </div>
            {hint && <small className={styles.hint}>{hint}</small>}
            {message && <small id={errorId} className={styles.error} role="alert">{message}</small>}
        </div>
    )
}
