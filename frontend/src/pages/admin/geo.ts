import { useMemo } from 'react'

import { ApiError } from '../../api'
import { countryLabel, countryOptions, suggestedTimeZone, timeZoneOptions } from '../../model'

import type { CountryOption } from '../../model'

export interface MapDefaults {
    readonly provider: string
    readonly externalId: string
    readonly name: string
    readonly timezone: string
    readonly country: string
    readonly website: string
}

/** Valores iniciales de un mapa nuevo: la zona horaria del navegador y nada más. */
export function emptyMapDefaults(): MapDefaults {
    return { provider: '', externalId: '', name: '', timezone: suggestedTimeZone(), country: '', website: '' }
}

/** Los países y las zonas horarias se calculan una vez: son listas fijas. */
export function useGeoOptions() {
    return useMemo(() => ({ countries: countryOptions(), zones: timeZoneOptions() }), [])
}

/** Texto de un país tal como se ve en el campo ("España (ES)"), a partir del código que guarda el mapa. */
export function countryText(code: string | null | undefined, countries: readonly CountryOption[]): string {
    const found = countries.find(option => option.code.toLowerCase() === code?.toLowerCase())

    return found ? countryLabel(found) : (code ?? '')
}

/** Los valores de los campos de un mapa en un formulario, como texto. */
export function mapValues(data: FormData): Record<'provider' | 'externalId' | 'name' | 'timezone' | 'country' | 'website', string> {
    const get = (name: string) => {
        const value = data.get(name)

        return typeof value === 'string' ? value : ''
    }

    return {
        provider: get('provider'),
        externalId: get('externalId'),
        name: get('name'),
        timezone: get('timezone'),
        country: get('country'),
        website: get('website'),
    }
}

/** Si el servidor rechazó el origen del mapa porque ya hay otro igual. */
export function isOriginConflict(error: unknown): boolean {
    return error instanceof ApiError && error.status === 409
}
