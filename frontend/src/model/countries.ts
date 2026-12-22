import { normalizeText } from './mapSearch'

/** The ISO 3166-1 alpha-2 codes that the server accepts. The names come from `Intl.DisplayNames`. */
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

/** Every country with its name in Spanish, sorted by name. */
export function countryOptions(): CountryOption[] {
    const names = new Intl.DisplayNames(['es'], { type: 'region' })

    return COUNTRY_CODES
        .map(code => ({ code, name: names.of(code) ?? code }))
        .sort((a, b) => a.name.localeCompare(b.name, 'es'))
}

/** The text seen in the country field: "España (ES)". */
export function countryLabel(option: CountryOption): string {
    return `${option.name} (${option.code})`
}

/**
 * The country that whoever typed meant: by code ("es"), by name ("España", ignoring accents and case) or with the
 * format of the list ("España (ES)"). `undefined` if it matches none.
 */
export function findCountry(text: string, options: readonly CountryOption[]): CountryOption | undefined {
    const typed = normalizeText(text)

    if (!typed) return undefined

    return options.find(option => normalizeText(option.code) === typed
        || normalizeText(option.name) === typed
        || normalizeText(countryLabel(option)) === typed)
}

export const FALLBACK_TIME_ZONES = ['Europe/Madrid', 'Europe/London', 'America/New_York', 'UTC'] as const

/** The time zones that the browser knows (the same ones with which the server understands `ZoneId`). */
export function timeZoneOptions(): string[] {
    const supported = (Intl as { supportedValuesOf?: (key: string) => string[] }).supportedValuesOf?.('timeZone')

    const zones = supported?.length ? supported : [...FALLBACK_TIME_ZONES]

    // Browsers do not list UTC, but it is the zone of many people and the server accepts it.
    return zones.includes('UTC') ? zones : [...zones, 'UTC']
}

/** The time zone of the browser, as a suggestion when creating a map. */
export function suggestedTimeZone(): string {
    return Intl.DateTimeFormat().resolvedOptions().timeZone
}

/** The time zones of a country according to the browser; empty if it does not know (not every browser offers it). */
export function zonesForCountry(code: string): string[] {
    try {
        const locale = new Intl.Locale('und', { region: code }) as Intl.Locale & { getTimeZones?: () => string[], timeZones?: string[] }

        return locale.getTimeZones?.() ?? locale.timeZones ?? []
    } catch {
        return []
    }
}

/** Every zone, with the ones of the chosen country first. */
export function orderZones(all: readonly string[], preferred: readonly string[]): string[] {
    const first = preferred.filter(zone => all.includes(zone))

    return [...first, ...all.filter(zone => !first.includes(zone))]
}
