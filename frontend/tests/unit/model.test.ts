import { describe, expect, it } from 'vitest'

import {
    defaultExpiration,
    durationSeconds,
    filterIncidences,
    emptyFilters,
    isUuid,
    parseId,
    parseExternalIds,
    parseIds,
    sameSubscription,
    subscriptionPatch,
    validatePassword,
    validateEmail,
} from '../../src/model'

import type {
    Incidence,
    Subscription,
} from '../../src/model'

const subscription: Subscription = {
    lines: [1, 2],
    startTime: '07:00',
    endTime: '09:00',
    zone: 'Europe/Madrid',
    daysOfTheWeek: ['MONDAY', 'TUESDAY'],
    expiration: '2030-12-03T10:00:00Z',
}

describe('Identifiers and credentials', () => {
    it('validates UUIDs', () => {
        expect(
            isUuid('00000000-0000-4000-8000-000000000001'),
        ).toBe(true)

        expect(isUuid('incorrecto')).toBe(false)
    })

    it('removes duplicate lines and rejects imprecise IDs', () => {
        expect(parseIds('1, 2, 1')).toEqual([1, 2])

        expect(() => parseIds('')).toThrow()
        expect(() => parseId('1.5')).toThrow()
        expect(() => parseId('9007199254740992')).toThrow()
    })

    it('splits, trims and removes duplicates of the external IDs of lines', () => {
        expect(parseExternalIds('C1, C2 ,,C1')).toEqual(['C1', 'C2'])

        expect(() => parseExternalIds('')).toThrow(/al menos una línea/)
        expect(() => parseExternalIds(' , ')).toThrow(/al menos una línea/)
    })

    it('accepts an email as the backend stores it and rejects the ones that are not', () => {
        expect(validateEmail('  Pablo.Sainz@TrainFyre.test ')).toBe('pablo.sainz@trainfyre.test')

        expect(() => validateEmail('pablo')).toThrow(/correo electrónico válido/)
        expect(() => validateEmail('pablo@trainfyre')).toThrow()
        expect(() => validateEmail('con espacios@trainfyre.test')).toThrow()
        expect(() => validateEmail(`${'x'.repeat(250)}@a.es`)).toThrow()
    })

    it('applies the password restrictions', () => {
        expect(
            validatePassword('contraseña-larga'),
        ).toBe('contraseña-larga')

        expect(() => validatePassword('corta')).toThrow()
        expect(() => validatePassword(' '.repeat(12))).toThrow()
        expect(() => validatePassword('x'.repeat(129))).toThrow()
    })
})

describe('Durations', () => {
    it('reads the format of java.time.Duration', () => {
        expect(durationSeconds('PT0S')).toBe(0)
        expect(durationSeconds('PT1H30M')).toBe(5400)
        expect(durationSeconds('P1D')).toBe(86_400)
        expect(durationSeconds('PT0.5S')).toBe(0.5)
    })

    it('rejects incomplete formats and negative durations', () => {
        const invalid = [
            'P',
            'PT',
            'P1DT',
            'P1M',
            '-PT1M',
            'texto',
        ]

        for (const value of invalid) {
            expect(() => durationSeconds(value)).toThrow()
        }
    })
})

describe('Subscriptions', () => {
    it('sets exactly 30 days of expiration by default', () => {
        const now = new Date('2026-11-03T10:00:00Z')

        expect(defaultExpiration(now)).toBe(
            '2026-12-03T10:00:00.000Z',
        )
    })

    it('compares the sets without depending on the order', () => {
        const reordered: Subscription = {
            ...subscription,
            lines: [2, 1],
            daysOfTheWeek: ['TUESDAY', 'MONDAY'],
        }

        expect(
            sameSubscription(subscription, reordered),
        ).toBe(true)
    })

    it('does not send an update without changes', () => {
        expect(
            subscriptionPatch(subscription, { ...subscription }),
        ).toBeNull()
    })

    it('edits by adding the new object and deleting the original', () => {
        const next: Subscription = {
            ...subscription,
            lines: [3],
    }

        const patch = subscriptionPatch(subscription, next)

        expect(patch?.alertSubscriptionListToAdd).toEqual([next])

        expect(
            patch?.alertSubscriptionListToDelete?.[0],
    ).toBe(subscription)
    })
})

describe('Filters', () => {
    const item: Incidence = {
        id: '00000000-0000-4000-8000-000000000001',
        affectedNetwork: {
            provider: 'renfe',
            mapExternalId: 'map-1',
            lineExternalIds: ['C4'],
},
    occurrence: {
        timestamp: '2026-11-03T12:00:00Z',
            duration: 'PT15M',
    },
    description: {
        name: 'Mantenimiento',
            summary: 'Trabajos en la vía',
    },
    classification: {
        severity: 'LOW',
            cause: 'MAINTENANCE',
    },
}

    it('combines map and line without confusing different maps', () => {
        const other: Incidence = {
            ...item,
            id: '00000000-0000-4000-8000-000000000002',
            affectedNetwork: {
                provider: 'renfe',
                mapExternalId: 'map-2',
                lineExternalIds: ['C4'],
    },
    }

        expect(
            filterIncidences([item, other], {
                ...emptyFilters,
                map: 'map-1',
                line: ['C4'],
            }),
        ).toEqual([item])
    })

    it('filters by any of the chosen lines and does not filter without lines', () => {
        const other = { ...item, id: '00000000-0000-4000-8000-000000000003', affectedNetwork: { ...item.affectedNetwork, lineExternalIds: ['C7'] } }
        const third = { ...item, id: '00000000-0000-4000-8000-000000000004', affectedNetwork: { ...item.affectedNetwork, lineExternalIds: ['C9'] } }

        expect(filterIncidences([item, other, third], { ...emptyFilters, line: ['C4', 'C7'] })).toEqual([item, other])
        expect(filterIncidences([item, other, third], { ...emptyFilters, line: [] })).toEqual([item, other, third])
    })

    it('searches by description and severity', () => {
        expect(
            filterIncidences([item], {
                ...emptyFilters,
                text: 'TRABAJOS',
                severity: 'LOW',
            }),
        ).toEqual([item])
    })
})
