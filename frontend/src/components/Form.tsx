import { useGuardedTask } from '../hooks/useGuardedTask'
import { Notice } from './Notice'
import { Button } from './ui/Button'

import type { FormEvent, ReactNode, SyntheticEvent } from 'react'
import { useRef } from 'react'

interface FormProps {
    readonly children: ReactNode
    readonly label?: string
    /** Desactiva el botón de enviar, por ejemplo mientras no haya cambios que guardar. */
    readonly disabled?: boolean
    readonly onSubmit: (data: FormData) => Promise<void>
    /** Un segundo botón de enviar, con otra acción (por ejemplo, guardar y seguir con otra). */
    readonly alternate?: { readonly label: string, readonly onSubmit: (data: FormData) => Promise<void> }
    /** Un botón más después de los de enviar, por ejemplo Cancelar. */
    readonly secondary?: ReactNode
    /** Clase para el contenedor de los botones. */
    readonly actionsClassName?: string
}

export function Form({ children, label = 'Guardar cambios', disabled = false, onSubmit, alternate, secondary, actionsClassName }: FormProps) {
    const { busy, error, run } = useGuardedTask()
    const reported = useRef(false)

    /** El navegador avisa de todos los campos inválidos seguidos; solo el primero recibe el foco. */
    function focusFirstInvalid(event: SyntheticEvent) {
        if (reported.current) return

        reported.current = true
        ;(event.target as HTMLElement).focus()
        // Una macrotarea y no una microtarea: el navegador deja pasar las microtareas entre un aviso y el siguiente.
        setTimeout(() => { reported.current = false }, 0)
    }

    function submit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()

        // Los datos se leen de forma síncrona: tras un `await` el formulario ya no es accesible.
        const data = new FormData(event.currentTarget)

        const again = alternate && (event.nativeEvent as SubmitEvent).submitter?.getAttribute('value') === 'again'

        run(() => (again ? alternate.onSubmit(data) : onSubmit(data)))
    }

    return (
        <form onSubmit={submit} onInvalidCapture={focusFirstInvalid}>
            <fieldset disabled={busy}>
                {children}
                <div className={actionsClassName}>
                    <Button variant="primary" type="submit" disabled={disabled} aria-busy={busy}>
                        {busy ? 'Procesando…' : label}
                    </Button>
                    {alternate && (
                        <Button type="submit" value="again" disabled={disabled}>{alternate.label}</Button>
                    )}
                    {secondary}
                </div>
            </fieldset>
            <Notice error>{error}</Notice>
        </form>
    )
}
