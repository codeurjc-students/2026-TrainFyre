import { useId, useRef, useState } from 'react'

import { fieldMessage } from '../model/fieldMessage'

import type { SyntheticEvent } from 'react'

import type { ControlState } from '../model/fieldMessage'

type Control = HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement

/** Lo que dice un control, sea campo, lista o área de texto: no todos tienen largo ni rango. */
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
 * El mensaje de error de un campo, en línea y en español. Sale cuando un envío lo rechaza, o al salir del campo si
 * ya se había tecleado en él (no se riñe a quien solo pasó por encima), y se quita en cuanto el valor es bueno. Lo
 * recoge desde cualquier control que haya dentro, y marca el control con `aria-invalid` y enlazado al mensaje.
 */
export function useInlineValidation() {
    const errorId = useId()
    const [message, setMessage] = useState('')
    const edited = useRef(false)

    function show(control: Control) {
        setMessage(fieldMessage(stateOf(control)))
        control.setAttribute('aria-invalid', 'true')
        control.setAttribute('aria-describedby', errorId)
    }

    function clear(control: Control) {
        setMessage('')
        control.removeAttribute('aria-invalid')
        control.removeAttribute('aria-describedby')
    }

    return {
        message,
        errorId,
        handlers: {
            // Sustituye a la burbuja del navegador, que no sale en todos los móviles ni va en nuestro idioma.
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
