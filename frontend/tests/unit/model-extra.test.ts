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
    it('elimina la región solo cuando está al final', () => {
        expect(stripZone('2026-11-03T10:00:00+01:00[Europe/Madrid]')).toBe('2026-11-03T10:00:00+01:00')
        expect(stripZone('2026-11-03T10:00:00Z')).toBe('2026-11-03T10:00:00Z')
        expect(stripZone('[]')).toBe('[]')
        expect(stripZone('')).toBe('')
    })

    it('mantiene un coste lineal con entradas hostiles', () => {
        const started = performance.now()

        stripZone('['.repeat(200_000))

        expect(performance.now() - started).toBeLessThan(500)
    })
})

describe('durationLabel', () => {
    it('describe duraciones y devuelve el texto original si no es válido', () => {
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
    ])('dice en días lo que pasa de 48 h: %s es «%s»', (duration, expected) => {
        expect(durationLabel(duration)).toBe(expected)
    })
})

describe('subscriptionKey', () => {
    it('no depende del orden de líneas ni de días', () => {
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

    it('devuelve las credenciales válidas', () => {
        expect(validateNewCredentials(form(valid))).toEqual({
            email: 'usuario.1@trainfyre.test',
            password: secret,
        })
    })

    describe('fechas y suscripciones', () => {
        function subscriptionForm(values: Record<string, string>): FormData {
            const data = new FormData()

            for (const [key, value] of Object.entries(values)) data.set(key, value)
            data.set('days', 'MONDAY')
            data.append('days', 'MONDAY')

            return data
        }

        it('convierte fechas y horas locales y rechaza valores inválidos', () => {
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

        it('crea y edita suscripciones, deduplicando días', () => {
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

        it('rechaza franjas, días y expiraciones no válidas', () => {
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

    it('rechaza contraseñas que no coinciden', () => {
        expect(() => validateNewCredentials(form({ ...valid, confirmation: 'otra' }))).toThrow(/no coinciden/)
    })

    it('rechaza usuarios y contraseñas inválidos', () => {
        expect(() => validateNewCredentials(form({ ...valid, email: 'a b@trainfyre.test' }))).toThrow()
        expect(() => validateNewCredentials(form({ ...valid, password: 'corta', confirmation: 'corta' }))).toThrow()
    })
})

describe('líneas de una suscripción desde el selector', () => {
    function form(lines: string[]): FormData {
        const data = new FormData()

        for (const line of lines) data.append('lines', line)

        data.set('startTime', '07:00')
        data.set('endTime', '09:00')
        data.set('days', 'MONDAY')
        data.set('expiration', '2099-11-03T10:20:30')

        return data
    }

    it('lee varias líneas marcadas del formulario', () => {
        expect(makeSubscription(form(['3', '9'])).lines).toEqual([3, 9])
    })

    it('exige al menos una línea marcada', () => {
        expect(() => makeSubscription(form([]))).toThrow(/al menos una línea/)
    })
})
