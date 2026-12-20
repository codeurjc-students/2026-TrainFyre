/** Lo que se necesita saber de un control de formulario para decir en español qué le pasa. */
export interface ControlState {
    readonly validity: Partial<Record<keyof ValidityState, boolean>>
    readonly type: string
    readonly value: string
    readonly minLength: number
    readonly maxLength: number
    readonly min: string
    readonly max: string
    /** El mensaje del navegador, que solo se usa cuando se fijó uno a propósito o no hay uno nuestro. */
    readonly validationMessage: string
}

function rangeText(min: string, max: string): string {
    if (min && max) return `Debe estar entre ${min} y ${max}.`

    return min ? `Debe ser como mínimo ${min}.` : `Debe ser como máximo ${max}.`
}

/**
 * El mensaje de un campo que no cumple lo que se le pide, en nuestro idioma y con el dato que hace falta (cuántos
 * caracteres, entre qué valores). El del navegador sale en el idioma del navegador y, en algunos móviles, no sale.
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
