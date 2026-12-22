import { describe, expect, it } from 'vitest'

import { fieldMessage } from '../../src/model'

import type { ControlState } from '../../src/model'

function control(validity: ControlState['validity'], overrides: Partial<ControlState> = {}): ControlState {
    return { validity, type: 'text', value: '', minLength: -1, maxLength: -1, min: '', max: '', validationMessage: '', ...overrides }
}

describe('message of a field that does not meet what is asked', () => {
    it.each([
        ['it has to be filled', control({ valueMissing: true }), 'Rellena este campo.'],
        ['an option of a list has to be chosen', control({ valueMissing: true }, { type: 'select-one' }), 'Elige una opción.'],
        ['it is not an email', control({ typeMismatch: true }, { type: 'email' }), 'Escribe un correo válido.'],
        ['it has another wrong format', control({ typeMismatch: true }, { type: 'url' }), 'El formato no es válido.'],
        ['it does not match the pattern', control({ patternMismatch: true }), 'El formato no es válido.'],
        ['it is too short, and tells how long it is', control({ tooShort: true }, { minLength: 12, value: 'abc' }), 'Escribe al menos 12 caracteres (llevas 3).'],
        ['it is too long', control({ tooLong: true }, { maxLength: 32 }), 'Como máximo 32 caracteres.'],
        ['it is below the range', control({ rangeUnderflow: true }, { min: '1', max: '5' }), 'Debe estar entre 1 y 5.'],
        ['it is above the range', control({ rangeOverflow: true }, { min: '1', max: '5' }), 'Debe estar entre 1 y 5.'],
        ['it only has a minimum', control({ rangeUnderflow: true }, { min: '1' }), 'Debe ser como mínimo 1.'],
        ['it only has a maximum', control({ rangeOverflow: true }, { max: '5' }), 'Debe ser como máximo 5.'],
        ['it has a message set on purpose', control({ customError: true }, { validationMessage: 'Las contraseñas no coinciden.' }), 'Las contraseñas no coinciden.'],
        ['it fails for another reason and the browser explains it', control({ badInput: true }, { validationMessage: 'Valor no válido' }), 'Valor no válido'],
        ['it fails for another reason without an explanation', control({ badInput: true }), 'Revisa este campo.'],
    ])('says in Spanish when %s', (_case, state, expected) => {
        expect(fieldMessage(state)).toBe(expected)
    })
})
