import { useId, useState } from 'react'

import { useInlineValidation } from '../hooks/useInlineValidation'
import styles from './Field.module.css'
import { ProgressBar } from './ProgressBar'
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
    /** What the show button is about, if the label is not enough: «Mostrar repetición de la contraseña». */
    readonly subject?: string
    /** Bar that fills up to the minimum of characters: always visible, or only once typing has started. */
    readonly progress?: 'always' | 'typing'
}

/**
 * A password field with «Mostrar»: on phones, typing twelve characters blindly is the most common cause of a failed
 * sign-in. Label and field are siblings, because a button cannot be inside a label.
 */
export function PasswordField({ label, hint, name, required, minLength, maxLength, autoComplete, enterKeyHint, subject, progress }: PasswordFieldProps) {
    const [visible, setVisible] = useState(false)
    const [length, setLength] = useState(0)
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
                    onInput={event => setLength(event.currentTarget.value.length)}
                />
                <Button onClick={() => setVisible(value => !value)} aria-label={`${visible ? 'Ocultar' : 'Mostrar'} ${subject ?? label.toLowerCase()}`}>
                    {visible ? 'Ocultar' : 'Mostrar'}
                </Button>
            </div>
            {progress && minLength && (progress === 'always' || length > 0) && (
                <div className={styles.progress}>
                    <ProgressBar value={length} max={minLength} label={`Longitud de ${subject ?? label.toLowerCase()}`} done={length >= minLength} />
                    <small className={styles.progressText}>
                        {length >= minLength ? `Ya cumple el mínimo de ${minLength} caracteres.` : `${length} de ${minLength} caracteres como mínimo.`}
                    </small>
                </div>
            )}
            {hint && <small id={hintId} className={styles.hint}>{hint}</small>}
            {message && <small id={errorId} className={styles.error} role="alert">{message}</small>}
        </div>
    )
}
