/** What has to be known of a form control to say in Spanish what is wrong with it. */
export interface ControlState {
    readonly validity: Partial<Record<keyof ValidityState, boolean>>
    readonly type: string
    readonly value: string
    readonly minLength: number
    readonly maxLength: number
    readonly min: string
    readonly max: string
    /** The message of the browser, only used when one was set on purpose or there is none of ours. */
    readonly validationMessage: string
}

function rangeText(min: string, max: string): string {
    if (min && max) return `Debe estar entre ${min} y ${max}.`

    return min ? `Debe ser como mínimo ${min}.` : `Debe ser como máximo ${max}.`
}

/**
 * The message of a field that does not meet what is asked, in our language and with the data that is needed (how many
 * characters, between which values). The one of the browser is in the language of the browser and, on some phones,
 * does not appear.
 */
export function fieldMessage(control: ControlState): string {
    const { validity } = control

    if (validity.customError) return control.validationMessage
    if (validity.valueMissing) return control.type === 'select-one' ? 'Elige una opción.' : 'Rellena este campo.'
    if (validity.typeMismatch) return control.type === 'email' ? 'Escribe un correo válido.' : 'El formato no es válido.'
    if (validity.tooShort) return `Escribe al menos ${control.minLength} caracteres (llevas ${control.value.length}).`
    if (validity.tooLong) return `Como máximo ${control.maxLength} caracteres.`
    if (validity.rangeUnderflow || validity.rangeOverflow) return rangeText(control.min, control.max)
    if (validity.patternMismatch) return 'El formato no es válido.'

    return control.validationMessage || 'Revisa este campo.'
}
