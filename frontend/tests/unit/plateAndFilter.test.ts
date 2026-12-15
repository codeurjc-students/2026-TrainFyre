import { describe, expect, it } from 'vitest'

import { contrastRatio, describeFilter, emptyFilters, plateColors } from '../../src/model'

import type { TransportMap } from '../../src/model'

describe('contraste de colores', () => {
    it.each([
        ['negro sobre blanco', '000000', 'FFFFFF', 21],
        ['un color consigo mismo', '2DBEF0', '2DBEF0', 1],
    ])('mide %s', (_name, a, b, expected) => {
        expect(contrastRatio(a, b)).toBeCloseTo(expected, 1)
        expect(contrastRatio(b, a)).toBeCloseTo(expected, 1)
    })

    it('usa la fórmula de WCAG para los tramos bajos y altos de cada canal', () => {
        expect(contrastRatio('0A0A0A', 'FFFFFF')).toBeGreaterThan(18)
        expect(contrastRatio('777777', 'FFFFFF')).toBeCloseTo(4.48, 1)
    })
})

describe('colores de una placa de línea', () => {
    it('respeta el par de la API cuando el texto se lee con 4,5:1', () => {
        expect(plateColors('004B8D', 'FFFFFF')).toEqual({ background: '#004B8D', color: '#FFFFFF' })
    })

    it('con texto gris sobre gris pone tinta sobre blanco y pasa el color de la línea al borde', () => {
        expect(plateColors('9A9A9A', 'FFFFFF')).toEqual({ background: '#FFFFFF', color: '#12263A', border: '#9A9A9A' })
    })

    it.each([
        ['un rojo', 'C7102E', 'FFFFFF'],
        ['un amarillo', 'FFD400', '000000'],
        ['un rojo que da la vuelta del matiz', 'E6004D', 'FFFFFF'],
    ])('con %s se queda en tinta sobre blanco para que no parezca una alerta', (_name, color, textColor) => {
        expect(plateColors(color, textColor)).toEqual({ background: '#FFFFFF', color: '#12263A', border: '#12263A' })
    })

    it('deja pasar un azul y un gris de poca saturación', () => {
        expect(plateColors('0055A4', 'FFFFFF')).toEqual({ background: '#0055A4', color: '#FFFFFF' })
        expect(plateColors('8A7F7F', '000000').border).toBeUndefined()
    })
})

describe('descripción del filtro de red', () => {
    const map = {
        id: 'm1',
        externalId: '1',
        name: 'Metro de Madrid',
        lines: [
            { id: 1, externalId: '101', shortName: 'L1' },
            { id: 6, externalId: '106', shortName: 'L6' },
        ],
    } as unknown as TransportMap

    it.each([
        ['sin filtro de red', { ...emptyFilters }, undefined],
        ['solo el mapa', { ...emptyFilters, map: '1' }, 'Metro de Madrid'],
        ['una línea', { ...emptyFilters, map: '1', line: ['106'] }, 'Metro de Madrid, línea L6'],
        ['varias líneas', { ...emptyFilters, map: '1', line: ['101', '106'] }, 'Metro de Madrid, líneas L1, L6'],
        ['un mapa que el catálogo no conoce', { ...emptyFilters, map: '9', line: ['X'] }, 'Mapa 9, línea X'],
        ['líneas sin mapa', { ...emptyFilters, line: ['101', '106'] }, 'Líneas 101, 106'],
    ])('describe %s', (_name, filters, expected) => {
        expect(describeFilter(filters, [map])).toBe(expected)
    })
})
