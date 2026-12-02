import { normalizeText } from './mapSearch'

/** Los códigos ISO 3166-1 alfa-2 que acepta el servidor. Los nombres salen de `Intl.DisplayNames`. */
const COUNTRY_CODES = [
    'AD', 'AE', 'AF', 'AG', 'AI', 'AL', 'AM', 'AO', 'AQ', 'AR', 'AS', 'AT', 'AU', 'AW', 'AX', 'AZ',
    'BA', 'BB', 'BD', 'BE', 'BF', 'BG', 'BH', 'BI', 'BJ', 'BL', 'BM', 'BN', 'BO', 'BQ', 'BR', 'BS',
    'BT', 'BV', 'BW', 'BY', 'BZ', 'CA', 'CC', 'CD', 'CF', 'CG', 'CH', 'CI', 'CK', 'CL', 'CM', 'CN',
    'CO', 'CR', 'CU', 'CV', 'CW', 'CX', 'CY', 'CZ', 'DE', 'DJ', 'DK', 'DM', 'DO', 'DZ', 'EC', 'EE',
    'EG', 'EH', 'ER', 'ES', 'ET', 'FI', 'FJ', 'FK', 'FM', 'FO', 'FR', 'GA', 'GB', 'GD', 'GE', 'GF',
    'GG', 'GH', 'GI', 'GL', 'GM', 'GN', 'GP', 'GQ', 'GR', 'GS', 'GT', 'GU', 'GW', 'GY', 'HK', 'HM',
    'HN', 'HR', 'HT', 'HU', 'ID', 'IE', 'IL', 'IM', 'IN', 'IO', 'IQ', 'IR', 'IS', 'IT', 'JE', 'JM',
    'JO', 'JP', 'KE', 'KG', 'KH', 'KI', 'KM', 'KN', 'KP', 'KR', 'KW', 'KY', 'KZ', 'LA', 'LB', 'LC',
    'LI', 'LK', 'LR', 'LS', 'LT', 'LU', 'LV', 'LY', 'MA', 'MC', 'MD', 'ME', 'MF', 'MG', 'MH', 'MK',
    'ML', 'MM', 'MN', 'MO', 'MP', 'MQ', 'MR', 'MS', 'MT', 'MU', 'MV', 'MW', 'MX', 'MY', 'MZ', 'NA',
    'NC', 'NE', 'NF', 'NG', 'NI', 'NL', 'NO', 'NP', 'NR', 'NU', 'NZ', 'OM', 'PA', 'PE', 'PF', 'PG',
    'PH', 'PK', 'PL', 'PM', 'PN', 'PR', 'PS', 'PT', 'PW', 'PY', 'QA', 'RE', 'RO', 'RS', 'RU', 'RW',
    'SA', 'SB', 'SC', 'SD', 'SE', 'SG', 'SH', 'SI', 'SJ', 'SK', 'SL', 'SM', 'SN', 'SO', 'SR', 'SS',
    'ST', 'SV', 'SX', 'SY', 'SZ', 'TC', 'TD', 'TF', 'TG', 'TH', 'TJ', 'TK', 'TL', 'TM', 'TN', 'TO',
    'TR', 'TT', 'TV', 'TW', 'TZ', 'UA', 'UG', 'UM', 'US', 'UY', 'UZ', 'VA', 'VC', 'VE', 'VG', 'VI',
    'VN', 'VU', 'WF', 'WS', 'YE', 'YT', 'ZA', 'ZM', 'ZW',
] as const

export interface CountryOption {
    readonly code: string
    readonly name: string
}

/** Todos los países con su nombre en español, ordenados por nombre. */
export function countryOptions(): CountryOption[] {
    const names = new Intl.DisplayNames(['es'], { type: 'region' })

    return COUNTRY_CODES
        .map(code => ({ code, name: names.of(code) ?? code }))
        .sort((a, b) => a.name.localeCompare(b.name, 'es'))
}

/** El texto que se ve en el campo de país: "España (ES)". */
export function countryLabel(option: CountryOption): string {
    return `${option.name} (${option.code})`
}

/**
 * El país que quiso decir quien escribió: por código ("es"), por nombre ("España", sin tildes ni mayúsculas)
 * o con el formato de la lista ("España (ES)"). `undefined` si no coincide con ninguno.
 */
export function findCountry(text: string, options: readonly CountryOption[]): CountryOption | undefined {
    const typed = normalizeText(text)

    if (!typed) return undefined

    return options.find(option => normalizeText(option.code) === typed
        || normalizeText(option.name) === typed
        || normalizeText(countryLabel(option)) === typed)
}

export const FALLBACK_TIME_ZONES = ['Europe/Madrid', 'Europe/London', 'America/New_York', 'UTC'] as const

/** Las zonas horarias que conoce el navegador (las mismas con las que el servidor entiende `ZoneId`). */
export function timeZoneOptions(): string[] {
    const supported = (Intl as { supportedValuesOf?: (key: string) => string[] }).supportedValuesOf?.('timeZone')

    const zones = supported?.length ? supported : [...FALLBACK_TIME_ZONES]

    // Los navegadores no listan UTC, pero es la zona de mucha gente y el servidor la acepta.
    return zones.includes('UTC') ? zones : [...zones, 'UTC']
}

/** La zona horaria del navegador, como sugerencia al crear un mapa. */
export function suggestedTimeZone(): string {
    return Intl.DateTimeFormat().resolvedOptions().timeZone
}

/** Las zonas horarias de un país según el navegador; vacío si no lo sabe (no todos los navegadores lo ofrecen). */
export function zonesForCountry(code: string): string[] {
    try {
        const locale = new Intl.Locale('und', { region: code }) as Intl.Locale & { getTimeZones?: () => string[], timeZones?: string[] }

        return locale.getTimeZones?.() ?? locale.timeZones ?? []
    } catch {
        return []
    }
}

/** Todas las zonas, con las del país elegido primero. */
export function orderZones(all: readonly string[], preferred: readonly string[]): string[] {
    const first = preferred.filter(zone => all.includes(zone))

    return [...first, ...all.filter(zone => !first.includes(zone))]
}
