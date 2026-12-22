import { useGuardedTask } from '../hooks/useGuardedTask'
import { Notice } from './Notice'
import { Button } from './ui/Button'

import type { FormEvent, ReactNode, SyntheticEvent } from 'react'
import { useRef } from 'react'

interface FormProps {
    readonly children: ReactNode
    readonly label?: string
    /** Disables the submit button, for example while there are no changes to save. */
    readonly disabled?: boolean
    readonly onSubmit: (data: FormData) => Promise<void>
    /** A second submit button, with another action (for example, save and go on with another one). */
    readonly alternate?: { readonly label: string, readonly onSubmit: (data: FormData) => Promise<void> }
    /** One more button after the submit ones, for example Cancel. */
    readonly secondary?: ReactNode
    /** Class for the container of the buttons. */
    readonly actionsClassName?: string
}

export function Form({ children, label = 'Guardar cambios', disabled = false, onSubmit, alternate, secondary, actionsClassName }: FormProps) {
    const { busy, error, run } = useGuardedTask()
    const reported = useRef(false)

    /** The browser reports every invalid field in a row; only the first one receives the focus. */
    function focusFirstInvalid(event: SyntheticEvent) {
        if (reported.current) return

        reported.current = true
        ;(event.target as HTMLElement).focus()
        // A macrotask and not a microtask: the browser lets microtasks run between one report and the next.
        setTimeout(() => { reported.current = false }, 0)
    }

    function submit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()

        // The data is read synchronously: after an `await` the form is no longer accessible.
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
