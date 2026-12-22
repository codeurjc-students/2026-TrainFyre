import { afterEach, describe, expect, it, vi } from 'vitest'

import {
    EMPTY_LINE,
    contrastNote,
    countryLabel,
    countryOptions,
    findCountry,
    isHexColor,
    lineChanges,
    networkErrorMessage,
    normalizeHex,
    orderZones,
    readLine,
    readMap,
    suggestedTimeZone,
    timeZoneOptions,
    valuesOf,
    zonesForCountry,
} from '../../src/model'

import type { NetworkLine } from '../../src/model'

const countries = countryOptions()
const zones = ['Europe/Madrid', 'UTC']
const validMap = { provider: 'seed', externalId: '1', name: 'Metro', timezone: 'Europe/Madrid', country: 'España (ES)', website: 'https://metro.example' }

function line(overrides: Partial<NetworkLine> = {}): NetworkLine {
    return { id: 7, externalId: '107', shortName: 'L7', longName: 'Línea 7: A - B', type: 'METRO', color: '004B8D', textColor: 'FFFFFF', ...overrides }
}

describe('errors of the map and line writes', () => {
    it.each([
        ['create-map', 409, 'a map with source x already exists', 'Ya hay un mapa con ese proveedor y ese identificador.'],
        ['update-map', 409, 'a map with source x already exists', 'Ya hay un mapa con ese proveedor y ese identificador.'],
        ['create-line', 409, 'a line with external id L1 already exists', 'Ya existe una línea con ese identificador en este mapa.'],
        ['update-map', 409, 'now cannot be before the last update', 'Alguien ha modificado esto mientras lo editabas. Recarga y vuelve a intentarlo.'],
        ['update-line', 409, 'The resource was modified by another request, retry', 'Alguien ha modificado esto mientras lo editabas. Recarga y vuelve a intentarlo.'],
        ['update-line', 409, undefined, 'Alguien ha modificado esto mientras lo editabas. Recarga y vuelve a intentarlo.'],
        ['delete-line', 404, 'no line with id 3 exists', 'Ese mapa o esa línea ya no existe.'],
        ['delete-map', 404, undefined, 'Ese mapa o esa línea ya no existe.'],
        ['create-map', 400, 'Unknown time-zone ID: Foo/Bar', 'La zona horaria no es válida. Elige una de la lista.'],
        ['update-map', 400, 'Invalid website URI scheme', 'La web debe ser una dirección que empiece por http:// o https://.'],
        ['create-map', 400, 'country must be ISO 3166-1', 'El país debe ser un código de dos letras. Elige uno de la lista.'],
        ['create-line', 400, 'invalid hex color', 'Los colores deben tener seis dígitos hexadecimales, por ejemplo 004B8D.'],
        ['create-map', 400, 'provider must not be blank', 'El proveedor y el identificador no pueden estar vacíos ni llevar barras.'],
        ['update-line', 400, 'at least one name is required', 'Indica al menos el nombre corto o el nombre largo.'],
        ['create-map', 400, 'Invalid request content.', 'Revisa los datos: el servidor ha rechazado alguno de los valores.'],
        ['create-map', 400, undefined, 'Revisa los datos: el servidor ha rechazado alguno de los valores.'],
    ] as const)('%s with %i and "%s"', (operation, status, detail, expected) => {
        expect(networkErrorMessage(operation, status, detail, 'genérico')).toBe(expected)
    })

    it('leaves the generic message for the other codes', () => {
        expect(networkErrorMessage('create-map', 500, 'boom', 'El backend no pudo completar la operación.')).toBe('El backend no pudo completar la operación.')
    })
})

describe('countries and time zones', () => {
    it('offers every country with its name in Spanish, sorted', () => {
        expect(countries.length).toBeGreaterThan(240)
        expect(countries.find(option => option.code === 'ES')?.name).toBe('España')
        expect([...countries].map(option => option.name)).toEqual([...countries].map(option => option.name).sort((a, b) => a.localeCompare(b, 'es')))
    })

    it('writes the country as "España (ES)"', () => {
        expect(countryLabel({ code: 'ES', name: 'España' })).toBe('España (ES)')
    })

    it.each(['es', 'ES', 'España', 'espana', 'ESPAÑA (es)', '  España  '])('recognizes "%s" as Spain', text => {
        expect(findCountry(text, countries)?.code).toBe('ES')
    })

    it.each(['', '   ', 'Atlantis', 'XX'])('does not recognize "%s"', text => {
        expect(findCountry(text, countries)).toBeUndefined()
    })

    it('if the browser does not know the name of a country, uses its code', () => {
        const original = Intl.DisplayNames

        Object.defineProperty(Intl, 'DisplayNames', { value: class { of() { return undefined } }, configurable: true })

        try {
            expect(countryOptions().find(option => option.code === 'ES')?.name).toBe('ES')
        } finally {
            Object.defineProperty(Intl, 'DisplayNames', { value: original, configurable: true })
        }
    })

    it('always offers UTC, even if the browser does not list it', () => {
        const original = Object.getOwnPropertyDescriptor(Intl, 'supportedValuesOf')

        Object.defineProperty(Intl, 'supportedValuesOf', { value: () => ['Europe/Madrid'], configurable: true })

        try {
            expect(timeZoneOptions()).toEqual(['Europe/Madrid', 'UTC'])
        } finally {
            Object.defineProperty(Intl, 'supportedValuesOf', original!)
        }
    })

    it('offers the time zones of the browser and a suggestion', () => {
        expect(timeZoneOptions()).toContain('Europe/Madrid')
        expect(suggestedTimeZone()).toBe(Intl.DateTimeFormat().resolvedOptions().timeZone)
    })

    it('if the browser cannot list zones, offers a few known ones', () => {
        const original = Object.getOwnPropertyDescriptor(Intl, 'supportedValuesOf')

        Object.defineProperty(Intl, 'supportedValuesOf', { value: undefined, configurable: true })

        try {
            expect(timeZoneOptions()).toEqual(['Europe/Madrid', 'Europe/London', 'America/New_York', 'UTC'])
        } finally {
            if (original) Object.defineProperty(Intl, 'supportedValuesOf', original)
        }
    })

    it('if the list arrives empty, also uses the known ones', () => {
        const original = Object.getOwnPropertyDescriptor(Intl, 'supportedValuesOf')

        Object.defineProperty(Intl, 'supportedValuesOf', { value: vi.fn(() => []), configurable: true })

        try {
            expect(timeZoneOptions()).toContain('UTC')
        } finally {
            if (original) Object.defineProperty(Intl, 'supportedValuesOf', original)
        }
    })
})

describe('data of a map', () => {
    it('validates and leaves the data as the API expects it', () => {
        expect(readMap(validMap, countries, zones)).toEqual({
            provider: 'seed',
            externalId: '1',
            name: 'Metro',
            timezone: 'Europe/Madrid',
            country: 'ES',
            website: 'https://metro.example',
        })
    })

    it('the country and the website are optional', () => {
        expect(readMap({ ...validMap, country: '  ', website: '' }, countries, zones)).toMatchObject({ country: null, website: null })
    })

    it.each([
        ['without a name', { name: '  ' }, /nombre es obligatorio/],
        ['with a name that is too long', { name: 'x'.repeat(256) }, /no puede superar/],
        ['without a provider', { provider: '' }, /proveedor es obligatorio/],
        ['with a slash in the identifier', { externalId: 'a/b' }, /no puede llevar barras/],
        ['with a control character in the provider', { provider: 'a\u0007b' }, /no puede llevar barras/],
        ['without a time zone', { timezone: '' }, /zona horaria es obligatoria/],
        ['with an unknown time zone', { timezone: 'Marte/Olympus' }, /No reconocemos esa zona horaria/],
        ['with an unknown country', { country: 'Atlantis' }, /No reconocemos ese país/],
        ['with a website without http', { website: 'ftp://x.example' }, /http:\/\/ o https:\/\//],
        ['with a website that is not an address', { website: 'metro' }, /http:\/\/ o https:\/\//],
        ['with a website that is too long', { website: `https://x.example/${'a'.repeat(2050)}` }, /no puede superar/],
    ])('rejects a map %s', (_name, overrides, message) => {
        expect(() => readMap({ ...validMap, ...overrides }, countries, zones)).toThrow(message)
    })
})

describe('colors', () => {
    it.each([
        ['#004b8d', '004B8D'],
        ['  ffd400 ', 'FFD400'],
        ['004B8D', '004B8D'],
    ])('normalizes "%s" to "%s"', (input, expected) => {
        expect(normalizeHex(input)).toBe(expected)
    })

    it.each([['#004B8D', true], ['004b8d', true], ['12345', false], ['GGGGGG', false], ['', false]])('"%s" is valid: %s', (value, valid) => {
        expect(isHexColor(value)).toBe(valid)
    })

    it('says with what contrast the text is read and what will happen if it does not reach 4.5:1', () => {
        expect(contrastNote({ color: '004B8D', textColor: 'FFFFFF' })).toMatch(/^El texto se lee bien \(\d+\.\d:1\)\.$/)
        expect(contrastNote({ color: 'FFD400', textColor: 'FFFFFF' })).toBe('El texto se lee con 1.4:1; se mostrará en tinta sobre blanco con borde.')
    })

    it('says nothing if a valid color is missing', () => {
        expect(contrastNote({ color: '12', textColor: 'FFFFFF' })).toBeUndefined()
        expect(contrastNote({ color: 'FFFFFF', textColor: 'zz' })).toBeUndefined()
    })
})

describe('data of a line', () => {
    const values = { ...EMPTY_LINE, externalId: ' L1 ', shortName: ' L1 ', longName: ' Línea 1 ', type: 'BUS', color: '#ffd400', textColor: '12263a' }

    it('validates a new line and leaves the colors without a hash and in uppercase', () => {
        expect(readLine(values)).toEqual({
            externalId: 'L1',
            name: { shortName: 'L1', longName: 'Línea 1' },
            type: 'BUS',
            colors: { color: 'FFD400', textColor: '12263A' },
        })
    })

    it('the long name is optional', () => {
        expect(readLine({ ...values, longName: ' ' }).name).toEqual({ shortName: 'L1', longName: null })
    })

    it.each([
        ['without an identifier', { externalId: '' }, /identificador de la línea es obligatorio/],
        ['with slashes in the identifier', { externalId: 'a/b' }, /no puede llevar barras/],
        ['without a short name', { shortName: ' ' }, /nombre corto es obligatorio/],
        ['with a short name that is too long', { shortName: 'x'.repeat(256) }, /nombre corto no puede superar/],
        ['with a long name that is too long', { longName: 'x'.repeat(256) }, /nombre largo no puede superar/],
        ['with a type that does not exist', { type: 'TELEFERICO' }, /Elige un tipo de línea/],
        ['with a plate color that is not valid', { color: '12' }, /color de la placa/],
        ['with a text color that is not valid', { textColor: 'zz' }, /color del texto/],
    ])('rejects a line %s', (_name, overrides, message) => {
        expect(() => readLine({ ...values, ...overrides })).toThrow(message)
    })

    it('the values of a line being edited come from the line itself', () => {
        expect(valuesOf(line({ longName: undefined as unknown as string }))).toEqual({
            externalId: '107',
            shortName: 'L7',
            longName: '',
            type: 'METRO',
            color: '004B8D',
            textColor: 'FFFFFF',
        })
        expect(valuesOf(line({ shortName: undefined as unknown as string })).shortName).toBe('')
    })
})

describe('changes of a line', () => {
    const original = line()

    it('without changes there is nothing to send', () => {
        expect(lineChanges(original, valuesOf(original))).toBeUndefined()
        expect(lineChanges(original, { ...valuesOf(original), color: '#004b8d' })).toBeUndefined()
    })

    it('sends only what changed', () => {
        expect(lineChanges(original, { ...valuesOf(original), type: 'RAIL' })).toEqual({ type: 'RAIL' })
    })

    it('if a name changes, sends both', () => {
        expect(lineChanges(original, { ...valuesOf(original), shortName: 'L77' })).toEqual({ name: { shortName: 'L77', longName: 'Línea 7: A - B' } })
        expect(lineChanges(original, { ...valuesOf(original), longName: '' })).toEqual({ name: { shortName: 'L7', longName: null } })
    })

    it('if a color changes, sends both', () => {
        expect(lineChanges(original, { ...valuesOf(original), color: 'FFD400' })).toEqual({ colors: { color: 'FFD400', textColor: 'FFFFFF' } })
        expect(lineChanges(original, { ...valuesOf(original), textColor: '000000' })).toEqual({ colors: { color: '004B8D', textColor: '000000' } })
    })

    it('can change several things at once', () => {
        expect(lineChanges(original, { ...valuesOf(original), shortName: 'X', type: 'TRAM', color: 'FFD400' })).toEqual({
            name: { shortName: 'X', longName: 'Línea 7: A - B' },
            type: 'TRAM',
            colors: { color: 'FFD400', textColor: 'FFFFFF' },
        })
    })

    it('a line without a stored short name counts as a change on giving it one', () => {
        const unnamed = line({ shortName: '' })

        expect(lineChanges(unnamed, { ...valuesOf(unnamed), shortName: 'L7' })).toEqual({ name: { shortName: 'L7', longName: 'Línea 7: A - B' } })
    })

    it('a line without a long name does not count as a change if it still has none', () => {
        const plain = line({ longName: '' })

        expect(lineChanges(plain, valuesOf(plain))).toBeUndefined()
    })

    it('with values that are not valid it explains what is wrong instead of sending anything', () => {
        expect(() => lineChanges(original, { ...valuesOf(original), color: 'x' })).toThrow(/color de la placa/)
    })
})

describe('time zones of a country', () => {
    const original = Intl.Locale

    afterEach(() => {
        Object.defineProperty(Intl, 'Locale', { value: original, configurable: true })
    })

    function stubLocale(factory: () => unknown) {
        Object.defineProperty(Intl, 'Locale', { value: function Locale() { return factory() }, configurable: true })
    }

    it('uses the ones that the browser gives with getTimeZones', () => {
        stubLocale(() => ({ getTimeZones: () => ['Europe/Madrid', 'Atlantic/Canary'] }))

        expect(zonesForCountry('ES')).toEqual(['Europe/Madrid', 'Atlantic/Canary'])
    })

    it('or with the timeZones property in newer browsers', () => {
        stubLocale(() => ({ timeZones: ['Europe/Paris'] }))

        expect(zonesForCountry('FR')).toEqual(['Europe/Paris'])
    })

    it('if the browser does not know or fails, returns none', () => {
        stubLocale(() => ({}))
        expect(zonesForCountry('ES')).toEqual([])

        stubLocale(() => { throw new RangeError('región no válida') })
        expect(zonesForCountry('??')).toEqual([])
    })

    it('puts first the ones of the country, only if they exist, and repeats none', () => {
        const all = ['Africa/Cairo', 'Atlantic/Canary', 'Europe/Madrid']

        expect(orderZones(all, ['Europe/Madrid', 'Atlantic/Canary', 'Nowhere/Land'])).toEqual(['Europe/Madrid', 'Atlantic/Canary', 'Africa/Cairo'])
        expect(orderZones(all, [])).toEqual(all)
    })
})
