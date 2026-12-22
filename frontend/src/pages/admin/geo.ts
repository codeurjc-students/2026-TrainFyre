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

/** Initial values of a new map: the time zone of the browser and nothing else. */
export function emptyMapDefaults(): MapDefaults {
    return { provider: '', externalId: '', name: '', timezone: suggestedTimeZone(), country: '', website: '' }
}

/** The countries and the time zones are calculated once: they are fixed lists. */
export function useGeoOptions() {
    return useMemo(() => ({ countries: countryOptions(), zones: timeZoneOptions() }), [])
}

/** Text of a country as seen in the field ("España (ES)"), from the code that the map stores. */
export function countryText(code: string | null | undefined, countries: readonly CountryOption[]): string {
    const found = countries.find(option => option.code.toLowerCase() === code?.toLowerCase())

    return found ? countryLabel(found) : (code ?? '')
}

/** The values of the fields of a map in a form, as text. */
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

/** Whether the server rejected the source of the map because there is already an equal one. */
export function isOriginConflict(error: unknown): boolean {
    return error instanceof ApiError && error.status === 409
}
