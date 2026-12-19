import { describe, expect, it } from 'vitest'

import { localInput } from '../../src/model'
import { buildIncidencePayload } from '../../src/pages/incidences/payload'

function form(values: Record<string, string>): FormData {
    const data = new FormData()

    for (const [key, value] of Object.entries(values)) data.set(key, value)

    return data
}

const valid = {
    name: 'Obras',
    summary: 'Trabajos en la vía',
    provider: 'renfe',
    mapExternalId: 'cercanias',
    lineExternalIds: 'C1, C2, C1',
    cause: 'MAINTENANCE',
    timestamp: '2030-11-03T10:00',
    durationHours: '0',
    durationMinutes: '15',
}

describe('buildIncidencePayload', () => {
    it('construye el cuerpo normal de una incidencia', () => {
        expect(buildIncidencePayload(form(valid), {
            severity: 'LOW',
            instant: false,
        })).toEqual({
            affectedNetwork: { provider: 'renfe', mapExternalId: 'cercanias', lineExternalIds: ['C1', 'C2'] },
            occurrence: {
                timestamp: new Date('2030-11-03T10:00:00').toISOString(),
                duration: 'PT15M',
            },
            description: { name: 'Obras', summary: 'Trabajos en la vía' },
            classification: { severity: 'LOW', cause: 'MAINTENANCE' },
        })
    })

    it('fuerza duración cero para incidencias instantáneas e informativas', () => {
        expect(buildIncidencePayload(form({ ...valid, durationHours: '1' }), {
            severity: 'INFORMATIONAL',
            instant: false,
        }).occurrence.duration).toBe('PT0S')

        expect(buildIncidencePayload(form(valid), {
            severity: 'LOW',
            instant: true,
        }).occurrence.duration).toBe('PT0S')
    })

    it('mantiene el timestamp original cuando no cambia el campo local', () => {
        const initial = {
            id: '00000000-0000-4000-8000-000000000001',
            affectedNetwork: { provider: 'renfe', mapExternalId: 'cercanias', lineExternalIds: ['C1'] },
            occurrence: {
                timestamp: '2030-11-03T10:00:00.000Z',
                duration: 'PT15M',
            },
            description: { name: 'Obras', summary: 'Trabajos' },
            classification: { severity: 'LOW' as const, cause: 'MAINTENANCE' as const },
        }

        expect(buildIncidencePayload(form({
            ...valid,
            timestamp: localInput(initial.occurrence.timestamp),
        }), {
            initial,
            severity: 'LOW',
            instant: false,
        }).occurrence.timestamp).toBe(initial.occurrence.timestamp)
    })

    it('rechaza datos incompletos, causas desconocidas y duraciones incompatibles', () => {
        expect(() => buildIncidencePayload(form({ ...valid, name: '' }), {
            severity: 'LOW',
            instant: false,
        })).toThrow(/obligatorios/)

        expect(() => buildIncidencePayload(form({ ...valid, provider: ' ' }), {
            severity: 'LOW',
            instant: false,
        })).toThrow(/proveedor y el mapa/)

        expect(() => buildIncidencePayload(form({ ...valid, mapExternalId: '' }), {
            severity: 'LOW',
            instant: false,
        })).toThrow(/proveedor y el mapa/)

        expect(() => buildIncidencePayload(form({ ...valid, lineExternalIds: ' , ' }), {
            severity: 'LOW',
            instant: false,
        })).toThrow(/al menos una línea/)

        expect(() => buildIncidencePayload(form({ ...valid, cause: 'UNKNOWN' }), {
            severity: 'LOW',
            instant: false,
        })).toThrow(/causa válida/)

        const initial = {
            id: '00000000-0000-4000-8000-000000000001',
            affectedNetwork: { provider: 'renfe', mapExternalId: 'cercanias', lineExternalIds: ['C1'] },
            occurrence: {
                timestamp: '2030-11-03T10:00:00.000Z',
                duration: 'PT0S',
            },
            description: { name: 'Aviso', summary: 'Información' },
            classification: { severity: 'INFORMATIONAL' as const, cause: 'OTHER' as const },
        }

        expect(() => buildIncidencePayload(form(valid), {
            initial,
            severity: 'LOW',
            instant: false,
        })).toThrow(/Primero guarda/)
    })

    it('convierte horas y minutos en la duración y conserva la original si no cambian', () => {
        const context = { severity: 'LOW' as const, instant: false }

        expect(buildIncidencePayload(form({ ...valid, durationHours: '1', durationMinutes: '30' }), context).occurrence.duration).toBe('PT1H30M')
        expect(buildIncidencePayload(form({ ...valid, durationHours: '2', durationMinutes: '0' }), context).occurrence.duration).toBe('PT2H')

        const initial = {
            id: '00000000-0000-4000-8000-000000000001',
            affectedNetwork: { provider: 'renfe', mapExternalId: 'cercanias', lineExternalIds: ['C1'] },
            occurrence: { timestamp: '2030-11-03T10:00:30.000Z', duration: 'P1DT0H15M' },
            description: { name: 'Obras', summary: 'Trabajos' },
            classification: { severity: 'LOW' as const, cause: 'MAINTENANCE' as const },
        }
        const kept = buildIncidencePayload(form({
            ...valid,
            timestamp: localInput(initial.occurrence.timestamp),
            durationHours: '24',
            durationMinutes: '15',
        }), { ...context, initial })

        expect(kept.occurrence.duration).toBe('P1DT0H15M')
        expect(kept.occurrence.timestamp).toBe(initial.occurrence.timestamp)
        expect(buildIncidencePayload(form({ ...valid, durationHours: '24', durationMinutes: '20' }), { ...context, initial }).occurrence.duration).toBe('PT24H20M')
    })

    it.each([
        ['0', '0', /al menos 1 minuto/],
        ['', '', /al menos 1 minuto/],
        ['1', '60', /de 0 a 59/],
        ['-1', '10', /de 0 a 59/],
        ['1.5', '0', /números enteros/],
    ])('rechaza una duración de %s h y %s min', (hours, minutes, message) => {
        expect(() => buildIncidencePayload(form({ ...valid, durationHours: hours, durationMinutes: minutes }), {
            severity: 'LOW',
            instant: false,
        })).toThrow(message)
    })
})

