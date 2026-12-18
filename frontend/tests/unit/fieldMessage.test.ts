import { describe, expect, it } from 'vitest'

import { fieldMessage } from '../../src/model'

import type { ControlState } from '../../src/model'

function control(validity: ControlState['validity'], overrides: Partial<ControlState> = {}): ControlState {
    return { validity, type: 'text', value: '', minLength: -1, maxLength: -1, min: '', max: '', validationMessage: '', ...overrides }
}

describe('mensaje de un campo que no cumple lo que se le pide', () => {
    it.each([
        ['falta rellenarlo', control({ valueMissing: true }), 'Rellena este campo.'],
        ['falta elegir en una lista', control({ valueMissing: true }, { type: 'select-one' }), 'Elige una opción.'],
        ['no es un correo', control({ typeMismatch: true }, { type: 'email' }), 'Escribe un correo válido.'],
        ['tiene otro formato mal', control({ typeMismatch: true }, { type: 'url' }), 'El formato no es válido.'],
        ['no cumple el patrón', control({ patternMismatch: true }), 'El formato no es válido.'],
        ['es demasiado corto, y dice cuánto lleva', control({ tooShort: true }, { minLength: 12, value: 'abc' }), 'Escribe al menos 12 caracteres (llevas 3).'],
        ['es demasiado largo', control({ tooLong: true }, { maxLength: 32 }), 'Como máximo 32 caracteres.'],
        ['está por debajo del rango', control({ rangeUnderflow: true }, { min: '1', max: '5' }), 'Debe estar entre 1 y 5.'],
        ['pasa del rango', control({ rangeOverflow: true }, { min: '1', max: '5' }), 'Debe estar entre 1 y 5.'],
        ['solo tiene mínimo', control({ rangeUnderflow: true }, { min: '1' }), 'Debe ser como mínimo 1.'],
        ['solo tiene máximo', control({ rangeOverflow: true }, { max: '5' }), 'Debe ser como máximo 5.'],
        ['tiene un mensaje fijado a propósito', control({ customError: true }, { validationMessage: 'Las contraseñas no coinciden.' }), 'Las contraseñas no coinciden.'],
        ['falla por otro motivo y el navegador lo explica', control({ badInput: true }, { validationMessage: 'Valor no válido' }), 'Valor no válido'],
        ['falla por otro motivo sin explicación', control({ badInput: true }), 'Revisa este campo.'],
    ])('dice en español cuando %s', (_case, state, expected) => {
        expect(fieldMessage(state)).toBe(expected)
    })
})
