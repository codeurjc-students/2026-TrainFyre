import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { dayPhrase, displayDate, elapsedLabel, endLabel, incidenceZone, localInput, localToIso, startLabel, timeLabel, timingLabel, untilLabel, zoneNote } from '../../src/model'

import type { Incidence, TransportMap } from '../../src/model'

const MADRID = 'Europe/Madrid'
const NEW_YORK = 'America/New_York'

const map: TransportMap = {
    id: '22222222-2222-4222-8222-222222222201',
    provider: 'renfe',
    externalId: '10',
    name: 'Cercanías Madrid',
    timezone: MADRID,
    country: 'ES',
    website: null,
    lastUpdatedAt: '2026-10-02T00:00:00Z',
    lines: [],
}

function incidence(timestamp: string, duration = 'PT2H'): Incidence {
    return {
        id: '00000000-0000-4000-8000-000000000001',
        affectedNetwork: { provider: 'renfe', mapExternalId: '10', lineExternalIds: ['C5'] },
        occurrence: { timestamp, duration },
        description: { name: 'Avería', summary: 'Resumen' },
        classification: { severity: 'MODERATE', cause: 'OTHER' },
    }
}

// Whoever looks at Madrid from the Canary Islands has the clock one hour behind.
beforeEach(() => vi.stubEnv('TZ', 'Atlantic/Canary'))
afterEach(() => vi.unstubAllEnvs())

describe('dates in a time zone', () => {
    const instant = new Date('2026-12-25T23:30:00Z')

    it('are the ones of the device if no zone is given', () => {
        expect(timeLabel(instant)).toBe('23:30')
        expect(displayDate(instant.toISOString())).toBe('25 dic 2026, 23:30')
        expect(localInput(instant.toISOString())).toBe('2026-12-25T23:30:00')
    })

    it('are the ones of the clocks of the place, whose day may be another one', () => {
        expect(timeLabel(instant, MADRID)).toBe('00:30')
        expect(displayDate(instant.toISOString(), MADRID)).toBe('26 dic 2026, 00:30')
        expect(localInput(instant.toISOString(), MADRID)).toBe('2026-12-26T00:30:00')
    })

    it.each([
        ['2026-12-25T23:30:00Z', 'mañana'],
        ['2026-12-25T22:30:00Z', 'hoy'],
        ['2026-12-24T23:30:00Z', 'hoy'],
        ['2026-12-24T22:30:00Z', 'ayer'],
        ['2026-12-31T22:30:00Z', 'el 31 dic'],
    ])('name the day of %s in the place as «%s»', (date, phrase) => {
        expect(dayPhrase(new Date(date), new Date('2026-12-25T12:00:00Z'), MADRID)).toBe(phrase)
    })

    it('say the year only when it is not the current one', () => {
        const now = new Date('2026-12-25T12:00:00Z')

        expect(dayPhrase(new Date('2027-12-21T18:00:00Z'), now, MADRID)).toBe('el 21 dic 2027')
        expect(dayPhrase(new Date('2026-12-31T23:30:00Z'), now, MADRID)).toBe('el 1 ene 2027')
        expect(endLabel(new Date('2027-12-21T18:00:00Z'), now, MADRID)).toBe('Hasta el 21 dic 2027 a las 19:00')
    })
})

describe('a date and time typed in a form', () => {
    it.each([
        ['in winter', '2026-12-25T10:00', MADRID, '2026-12-25T09:00:00.000Z'],
        ['in summer', '2026-07-25T10:00', MADRID, '2026-07-25T08:00:00.000Z'],
        ['on the other side of the ocean', '2026-12-25T22:00', NEW_YORK, '2026-12-26T03:00:00.000Z'],
        ['on the device', '2026-12-25T10:00', undefined, '2026-12-25T10:00:00.000Z'],
        ['in the hour that happens twice, the first one', '2026-10-25T02:30', MADRID, '2026-10-25T00:30:00.000Z'],
    ])('is the one of the place: %s', (_case, input, zone, iso) => {
        expect(localToIso(input, zone)).toBe(iso)
    })

    it('is rejected if the clocks of the place skip it, even if the ones of the device do not', () => {
        expect(() => localToIso('2026-03-29T02:30', MADRID)).toThrow(/cambio horario/)
        expect(localToIso('2026-03-29T02:30')).toBe('2026-03-29T01:30:00.000Z')
    })
})

describe('the zone of an incidence', () => {
    it.each([
        ['the one of its map', '2026-12-24T09:00:00Z', map, MADRID],
        ['the offset it was stored with, if there is no map', '2026-12-24T10:00:00+01:00', undefined, '+01:00'],
        ['the offset too, if the browser does not know the one of the map', '2026-12-24T10:00:00+01:00', { ...map, timezone: 'Marte/Olympus' }, '+01:00'],
        ['unknown, if the time does not say where it is', '2026-12-24T09:00:00Z', undefined, undefined],
    ])('is %s', (_case, timestamp, ofMap, zone) => {
        expect(incidenceZone(incidence(timestamp), ofMap)).toBe(zone)
    })
})

describe('the note with the zone', () => {
    const instant = new Date('2026-12-25T09:00:00Z')

    it.each([
        ['another hour than the device', MADRID, ' (hora de Madrid)'],
        ['a name of two words', NEW_YORK, ' (hora de New York)'],
        ['only an offset', '+01:00', ' (hora del lugar)'],
        ['the same hour as the device, even in another zone', 'Europe/Lisbon', ''],
        ['an unknown zone', undefined, ' (hora de tu dispositivo)'],
    ])('for %s', (_case, zone, note) => {
        expect(zoneNote(instant, zone)).toBe(note)
    })
})

describe('when an incidence happens, seen from another zone', () => {
    const now = new Date('2026-12-25T12:00:00Z')

    it.each([
        ['it has not started', '2026-12-25T23:30:00Z', 'Empieza mañana a las 00:30 (hora de Madrid)'],
        ['it is in progress', '2026-12-25T11:00:00Z', 'Hasta las 14:00 (hora de Madrid)'],
        ['it already ended', '2026-12-24T21:00:00Z', 'Terminó hoy a las 00:00 (hora de Madrid)'],
    ])('if %s it says it with the hour of the place', (_case, start, label) => {
        expect(timingLabel(incidence(start), map, now)).toBe(label)
    })

    it('starts at the hour of the place, and says so', () => {
        expect(startLabel(incidence('2026-12-25T09:00:00Z'), map)).toBe('25 dic 2026, 10:00 (hora de Madrid)')
        expect(startLabel(incidence('2026-12-25T09:00:00Z'), undefined)).toBe('25 dic 2026, 09:00 (hora de tu dispositivo)')
    })

    it('ends at the hour of the place, and says so', () => {
        expect(untilLabel(incidence('2026-12-25T09:00:00Z', 'PT2H'), map, now)).toBe('25 dic 2026, 12:00 (hora de Madrid)')
        expect(untilLabel(incidence('2026-12-25T23:00:00Z', 'PT2H'), map, now)).toBe('26 dic 2026, 02:00 (hora de Madrid)')
    })

    it('has no known end if it is only an instant', () => {
        expect(untilLabel(incidence('2026-12-25T09:00:00Z', 'PT0S'), map, now)).toBe('Sin fecha de fin prevista')
    })

    it('says nothing about the zone to whoever is there', () => {
        vi.stubEnv('TZ', MADRID)

        expect(startLabel(incidence('2026-12-25T09:00:00Z'), map)).toBe('25 dic 2026, 10:00')
        expect(timingLabel(incidence('2026-12-25T11:00:00Z'), map, now)).toBe('Hasta las 14:00')
    })
})

describe('an incidence whose end nobody has announced', () => {
    const now = new Date('2026-12-25T12:00:00Z')

    function openEnded(timestamp: string, duration: string): Incidence {
        const known = incidence(timestamp, duration)

        return { ...known, occurrence: { ...known.occurrence, openEnded: true } }
    }

    it.each([
        ['in progress', '2026-12-24T09:00:00Z', 'PT28H', 'Sin fecha de fin prevista'],
        ['not started yet', '2026-12-28T05:00:00Z', 'PT2H', 'Empieza el 28 dic a las 06:00 (hora de Madrid)'],
        ['already over', '2026-12-24T14:54:00Z', 'PT2H6M', 'Terminó ayer a las 18:00 (hora de Madrid)'],
    ])('does not show the calculated one if it is %s', (_case, start, duration, label) => {
        expect(timingLabel(openEnded(start, duration), map, now)).toBe(label)
    })

    it.each([
        ['for a year and a half', '2025-07-01T09:34:00Z', 'PT13019H26M', 'En curso desde hace 542 días'],
        ['since the day before', '2026-12-24T14:54:00Z', 'PT24H', 'En curso desde ayer'],
        ['since today', '2026-12-25T08:14:00Z', 'PT4H46M', 'En curso desde hoy'],
        ['since today in the place, yesterday on the device', '2026-12-24T23:30:00Z', 'PT14H', 'En curso desde hoy'],
        ['without having started', '2026-12-28T05:00:00Z', 'PT2H', 'Sin fecha de fin prevista'],
        ['but already over', '2026-12-24T14:54:00Z', 'PT2H6M', '2 h 6 min'],
    ])('says how long it has been going on: %s', (_case, start, duration, label) => {
        expect(elapsedLabel(openEnded(start, duration), map, now)).toBe(label)
    })

    it.each([
        ['in progress', '2026-12-24T09:00:00Z', 'PT28H', 'Sin fecha de fin prevista'],
        ['not started yet', '2026-12-28T05:00:00Z', 'PT2H', 'Sin fecha de fin prevista'],
        ['already over', '2026-12-24T14:54:00Z', 'PT2H6M', '24 dic 2026, 18:00 (hora de Madrid)'],
    ])('has a date of end only once it is over: %s', (_case, start, duration, label) => {
        expect(untilLabel(openEnded(start, duration), map, now)).toBe(label)
    })

    it('does not change the duration of the ones with a known end', () => {
        expect(elapsedLabel(incidence('2026-12-25T11:00:00Z', 'PT2H'), map, now)).toBe('2 h')
        expect(elapsedLabel(incidence('2026-12-25T11:00:00Z', 'PT0S'), map, now)).toBe('Sin retraso')
    })
})
