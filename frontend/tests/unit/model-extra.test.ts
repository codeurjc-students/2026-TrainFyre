import { describe, expect, it } from 'vitest'

import {
    clock,
    durationLabel,
    localInput,
    localToIso,
    makeSubscription,
    sameSubscription,
    stripZone,
    subscriptionKey,
    validateNewCredentials,
} from '../../src/model'
import { clockLabel, localZone, normalizeClock } from '../../src/model/datetime'

import type { Subscription } from '../../src/model'

function form(values: Record<string, string>): FormData {
    const data = new FormData()

    for (const [key, value] of Object.entries(values)) data.set(key, value)

    return data
}

describe('stripZone', () => {
    it('removes the region only when it is at the end', () => {
        expect(stripZone('2026-11-03T10:00:00+01:00[Europe/Madrid]')).toBe('2026-11-03T10:00:00+01:00')
        expect(stripZone('2026-11-03T10:00:00Z')).toBe('2026-11-03T10:00:00Z')
        expect(stripZone('[]')).toBe('[]')
        expect(stripZone('')).toBe('')
    })

    it('keeps a linear cost with hostile inputs', () => {
        const started = performance.now()

        stripZone('['.repeat(200_000))

        expect(performance.now() - started).toBeLessThan(500)
    })
})

describe('durationLabel', () => {
    it('describes durations and returns the original text if it is not valid', () => {
        expect(durationLabel('PT0S')).toBe('Sin retraso')
        expect(durationLabel('PT1H30M')).toBe('1 h 30 min')
        expect(durationLabel('basura')).toBe('basura')
    })

    it.each([
        ['PT47H59M', '47 h 59 min'],
        ['PT48H', '2 d'],
        ['PT50H', '2 d 2 h'],
        ['PT168H', '7 d'],
        ['PT171H', '7 d 3 h'],
        ['PT245H', '10 d'],
        ['PT794H16M', '33 d'],
        ['PT13375H9M', '557 d'],
        ['P3D', '3 d'],
    ])('says in days what goes past 48 h: %s is «%s»', (duration, expected) => {
        expect(durationLabel(duration)).toBe(expected)
    })
})

describe('subscriptionKey', () => {
    it('does not depend on the order of lines or days', () => {
        const base: Subscription = {
            lines: [2, 1],
            startTime: '07:00',
            endTime: '09:00',
            zone: 'Europe/Madrid',
            daysOfTheWeek: ['TUESDAY', 'MONDAY'],
            expiration: '2030-12-03T10:00:00Z',
        }

        expect(subscriptionKey(base)).toBe(
            subscriptionKey({ ...base, lines: [1, 2], daysOfTheWeek: ['MONDAY', 'TUESDAY'] }),
        )
    })
})

describe('validateNewCredentials', () => {
    const secret = 'x'.repeat(16)
    const valid = { email: 'Usuario.1@TrainFyre.test', password: secret, confirmation: secret }

    it('returns the valid credentials', () => {
        expect(validateNewCredentials(form(valid))).toEqual({
            email: 'usuario.1@trainfyre.test',
            password: secret,
        })
    })

    describe('dates and subscriptions', () => {
        function subscriptionForm(values: Record<string, string>): FormData {
            const data = new FormData()

            for (const [key, value] of Object.entries(values)) data.set(key, value)
            data.set('days', 'MONDAY')
            data.append('days', 'MONDAY')

            return data
        }

        it('converts local dates and times and rejects invalid values', () => {
            const iso = localToIso('2099-11-03T10:20:30')

            expect(localInput(iso)).toBe('2099-11-03T10:20:30')
            expect(clock('07:05')).toBe('07:05:00')
            expect(clock('07:05:30')).toBe('07:05:30')
            expect(clock('sin hora')).toBe('00:00:00')
            expect(clockLabel('07:05:00')).toBe('07:05')
            expect(clockLabel('07:05:30')).toBe('07:05:30')
            expect(normalizeClock('10:20')).toBe('10:20:00')
            expect(() => localToIso('')).toThrow()
            expect(() => normalizeClock('25:00')).toThrow()
            expect(localInput('no es una fecha')).toBe('')
        })

        it('creates and edits subscriptions, removing duplicate days', () => {
            const expiration = localToIso('2099-11-03T10:20:30')
            const data = subscriptionForm({
                lines: '1, 2, 1',
                startTime: '07:00',
                endTime: '09:00:00',
                expiration: '2099-11-03T10:20:30',
            })

            const created = makeSubscription(data)

            expect(created.lines).toEqual([1, 2])
            expect(created.daysOfTheWeek).toEqual(['MONDAY'])
            expect(created.startTime).toBe('07:00:00')
            expect(created.endTime).toBe('09:00:00')
            // A new alert uses the time zone of whoever creates it.
            expect(created.zone).toBe(localZone())

            const original = { ...created, startTime: '07:00', endTime: '09:00', zone: 'Pacific/Auckland', expiration }
            const edited = makeSubscription(data, original)

            // When editing, the zone and the times are kept as they arrived if they do not change.
            expect(edited).toEqual(original)
            expect(sameSubscription(edited, { ...original, startTime: '07:00:00' })).toBe(true)
            expect(makeSubscription(subscriptionForm({ lines: '1', startTime: '07:30', endTime: '09:00', expiration: '2099-11-03T10:20:30' }), original)
                .startTime).toBe('07:30:00')
        })

        it('rejects windows, days and expirations that are not valid', () => {
            const base = {
                lines: '1',
                startTime: '10:00',
                endTime: '09:00',
                expiration: '2099-11-03T10:20:30',
            }

            expect(() => makeSubscription(subscriptionForm(base))).toThrow(/posterior a la de inicio/)
            expect(() => makeSubscription(subscriptionForm({
                ...base,
                startTime: '07:00',
                endTime: '09:00',
                expiration: '2020-01-01T10:20:30',
            }))).toThrow(/futuro/)

            const noDays = new FormData()
            noDays.set('lines', '1')
            noDays.set('startTime', '07:00')
            noDays.set('endTime', '09:00')
            noDays.set('expiration', '2099-11-03T10:20:30')
            expect(() => makeSubscription(noDays)).toThrow(/día/)
        })
    })

    it('rejects passwords that do not match', () => {
        expect(() => validateNewCredentials(form({ ...valid, confirmation: 'otra' }))).toThrow(/no coinciden/)
    })

    it('rejects invalid users and passwords', () => {
        expect(() => validateNewCredentials(form({ ...valid, email: 'a b@trainfyre.test' }))).toThrow()
        expect(() => validateNewCredentials(form({ ...valid, password: 'corta', confirmation: 'corta' }))).toThrow()
    })
})

describe('lines of a subscription from the picker', () => {
    function form(lines: string[]): FormData {
        const data = new FormData()

        for (const line of lines) data.append('lines', line)

        data.set('startTime', '07:00')
        data.set('endTime', '09:00')
        data.set('days', 'MONDAY')
        data.set('expiration', '2099-11-03T10:20:30')

        return data
    }

    it('reads several checked lines of the form', () => {
        expect(makeSubscription(form(['3', '9'])).lines).toEqual([3, 9])
    })

    it('requires at least one checked line', () => {
        expect(() => makeSubscription(form([]))).toThrow(/al menos una línea/)
    })
})
