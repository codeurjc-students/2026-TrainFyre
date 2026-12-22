import { useCallback, useId, useRef, useState } from 'react'

import { fieldMessage } from '../model/fieldMessage'

import type { SyntheticEvent } from 'react'

import type { ControlState } from '../model/fieldMessage'

type Control = HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement

/** What a control says, be it a field, a list or a text area: not all of them have a length or a range. */
function stateOf(control: Control): ControlState {
    const field = control as Partial<HTMLInputElement>

    return {
        validity: control.validity,
        type: control.type,
        value: control.value,
        minLength: field.minLength ?? -1,
        maxLength: field.maxLength ?? -1,
        min: field.min ?? '',
        max: field.max ?? '',
        validationMessage: control.validationMessage,
    }
}

/**
 * The error message of a field, inline and in Spanish. It appears when a submission rejects it, or on leaving the
 * field if something had been typed in it (whoever only passed through is not scolded), and it is removed as soon as
 * the value is good. It picks it up from any control inside, and marks the control with `aria-invalid` and linked to
 * the message.
 */
export function useInlineValidation(hintId?: string) {
    const errorId = useId()
    const [message, setMessage] = useState('')
    const edited = useRef(false)

    /** What describes the field: its hint, if it has one, and the error when there is one. */
    const describedBy = (withError: boolean) => [hintId, withError ? errorId : undefined].filter(Boolean).join(' ')

    function show(control: Control) {
        setMessage(fieldMessage(stateOf(control)))
        control.setAttribute('aria-invalid', 'true')
        control.setAttribute('aria-describedby', describedBy(true))
    }

    function clear(control: Control) {
        setMessage('')
        control.removeAttribute('aria-invalid')
        if (hintId) control.setAttribute('aria-describedby', hintId)
        else control.removeAttribute('aria-describedby')
    }

    /** Links the hint to the control inside from the start; a field already marked as invalid keeps its link to the error. */
    const ref = useCallback((element: HTMLElement | null) => {
        const control = element?.querySelector('input, select, textarea')

        if (hintId && control && !control.hasAttribute('aria-invalid')) control.setAttribute('aria-describedby', hintId)
    }, [hintId])

    return {
        message,
        errorId,
        ref,
        handlers: {
            // Replaces the bubble of the browser, which does not appear on every phone and is not in our language.
            onInvalidCapture(event: SyntheticEvent) {
                event.preventDefault()
                show(event.target as Control)
            },
            onInputCapture(event: SyntheticEvent) {
                const control = event.target as Control

                edited.current = true
                if (message && control.validity.valid) clear(control)
            },
            onBlurCapture(event: SyntheticEvent) {
                const control = event.target as Control

                if (!edited.current) return

                if (control.validity.valid) clear(control)
                else show(control)
            },
        },
    }
}
