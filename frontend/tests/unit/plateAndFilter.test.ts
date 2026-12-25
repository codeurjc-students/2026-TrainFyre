import { describe, expect, it } from 'vitest'

import { contrastRatio, describeFilter, emptyFilters, plateColors } from '../../src/model'

import type { TransportMap } from '../../src/model'

describe('contrast of colors', () => {
    it.each([
        ['black on white', '000000', 'FFFFFF', 21],
        ['a color with itself', '2DBEF0', '2DBEF0', 1],
    ])('measures %s', (_name, a, b, expected) => {
        expect(contrastRatio(a, b)).toBeCloseTo(expected, 1)
        expect(contrastRatio(b, a)).toBeCloseTo(expected, 1)
    })

    it('uses the WCAG formula for the low and high ranges of each channel', () => {
        expect(contrastRatio('0A0A0A', 'FFFFFF')).toBeGreaterThan(18)
        expect(contrastRatio('777777', 'FFFFFF')).toBeCloseTo(4.48, 1)
    })
})

describe('colors of a line plate', () => {
    it('respects the pair of the API when the text can be read with 4.5:1', () => {
        expect(plateColors('004B8D', 'FFFFFF')).toEqual({ background: '#004B8D', color: '#FFFFFF' })
    })

    it('with low contrast it puts ink on white and moves the color of the line to the border', () => {
        expect(plateColors('2DBEF0', 'FFFFFF')).toEqual({ background: '#FFFFFF', color: '#12263A', border: '#2DBEF0' })
    })

    it.each([
        ['a red', 'C7102E', 'FFFFFF'],
        ['a yellow', 'FFD400', '000000'],
        ['a red that wraps around the hue', 'E6004D', 'FFFFFF'],
        ['a lime, close to yellow', 'A4C400', '000000'],
        ['a plain gray, which looks dimmed', '9A9A9A', 'FFFFFF'],
    ])('with %s it stays in ink on white so that it does not look like an alert', (_name, color, textColor) => {
        expect(plateColors(color, textColor)).toEqual({ background: '#FFFFFF', color: '#12263A', border: '#12263A' })
    })

    it('lets through a blue, a green and an almost black gray', () => {
        expect(plateColors('0055A4', 'FFFFFF')).toEqual({ background: '#0055A4', color: '#FFFFFF' })
        expect(plateColors('007A33', 'FFFFFF').border).toBeUndefined()
        expect(plateColors('1A1A1A', 'FFFFFF').border).toBeUndefined()
    })
})

describe('description of the network filter', () => {
    const map = {
        id: 'm1',
        provider: 'metro',
        externalId: '1',
        name: 'Metro de Madrid',
        lines: [
            { id: 1, externalId: '101', shortName: 'L1' },
            { id: 6, externalId: '106', shortName: 'L6' },
        ],
    } as unknown as TransportMap

    it.each([
        ['without a network filter', { ...emptyFilters }, undefined],
        ['only the map', { ...emptyFilters, provider: 'metro', map: '1' }, 'Metro de Madrid'],
        ['one line', { ...emptyFilters, provider: 'metro', map: '1', line: ['106'] }, 'Metro de Madrid, línea L6'],
        ['several lines', { ...emptyFilters, provider: 'metro', map: '1', line: ['101', '106'] }, 'Metro de Madrid, líneas L1, L6'],
        ['the map of another provider with the same identifier', { ...emptyFilters, provider: 'emt', map: '1' }, 'Mapa 1'],
        ['a map that the catalogue does not know', { ...emptyFilters, provider: 'metro', map: '9', line: ['X'] }, 'Mapa 9, línea X'],
        ['lines without a map', { ...emptyFilters, line: ['101', '106'] }, 'Líneas 101, 106'],
    ])('describes %s', (_name, filters, expected) => {
        expect(describeFilter(filters, [map])).toBe(expected)
    })
})
