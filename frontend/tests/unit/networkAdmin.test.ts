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

describe('errores de las escrituras de mapas y líneas', () => {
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
    ] as const)('%s con %i y "%s"', (operation, status, detail, expected) => {
        expect(networkErrorMessage(operation, status, detail, 'genérico')).toBe(expected)
    })

    it('deja el mensaje genérico para el resto de códigos', () => {
        expect(networkErrorMessage('create-map', 500, 'boom', 'El backend no pudo completar la operación.')).toBe('El backend no pudo completar la operación.')
    })
})

describe('países y zonas horarias', () => {
    it('ofrece todos los países con su nombre en español, ordenados', () => {
        expect(countries.length).toBeGreaterThan(240)
        expect(countries.find(option => option.code === 'ES')?.name).toBe('España')
        expect([...countries].map(option => option.name)).toEqual([...countries].map(option => option.name).sort((a, b) => a.localeCompare(b, 'es')))
    })

    it('escribe el país como "España (ES)"', () => {
        expect(countryLabel({ code: 'ES', name: 'España' })).toBe('España (ES)')
    })

    it.each(['es', 'ES', 'España', 'espana', 'ESPAÑA (es)', '  España  '])('reconoce "%s" como España', text => {
        expect(findCountry(text, countries)?.code).toBe('ES')
    })

    it.each(['', '   ', 'Atlantis', 'XX'])('no reconoce "%s"', text => {
        expect(findCountry(text, countries)).toBeUndefined()
    })

    it('si el navegador no conoce el nombre de un país, usa su código', () => {
        const original = Intl.DisplayNames

        Object.defineProperty(Intl, 'DisplayNames', { value: class { of() { return undefined } }, configurable: true })

        try {
            expect(countryOptions().find(option => option.code === 'ES')?.name).toBe('ES')
        } finally {
            Object.defineProperty(Intl, 'DisplayNames', { value: original, configurable: true })
        }
    })

    it('siempre ofrece UTC, aunque el navegador no la liste', () => {
        const original = Object.getOwnPropertyDescriptor(Intl, 'supportedValuesOf')

        Object.defineProperty(Intl, 'supportedValuesOf', { value: () => ['Europe/Madrid'], configurable: true })

        try {
            expect(timeZoneOptions()).toEqual(['Europe/Madrid', 'UTC'])
        } finally {
            Object.defineProperty(Intl, 'supportedValuesOf', original!)
        }
    })

    it('ofrece las zonas horarias del navegador y una sugerencia', () => {
        expect(timeZoneOptions()).toContain('Europe/Madrid')
        expect(suggestedTimeZone()).toBe(Intl.DateTimeFormat().resolvedOptions().timeZone)
    })

    it('si el navegador no sabe listar zonas, ofrece unas pocas conocidas', () => {
        const original = Object.getOwnPropertyDescriptor(Intl, 'supportedValuesOf')

        Object.defineProperty(Intl, 'supportedValuesOf', { value: undefined, configurable: true })

        try {
            expect(timeZoneOptions()).toEqual(['Europe/Madrid', 'Europe/London', 'America/New_York', 'UTC'])
        } finally {
            if (original) Object.defineProperty(Intl, 'supportedValuesOf', original)
        }
    })

    it('si la lista llega vacía, también usa las conocidas', () => {
        const original = Object.getOwnPropertyDescriptor(Intl, 'supportedValuesOf')

        Object.defineProperty(Intl, 'supportedValuesOf', { value: vi.fn(() => []), configurable: true })

        try {
            expect(timeZoneOptions()).toContain('UTC')
        } finally {
            if (original) Object.defineProperty(Intl, 'supportedValuesOf', original)
        }
    })
})

describe('datos de un mapa', () => {
    it('valida y deja los datos como los espera la API', () => {
        expect(readMap(validMap, countries, zones)).toEqual({
            provider: 'seed',
            externalId: '1',
            name: 'Metro',
            timezone: 'Europe/Madrid',
            country: 'ES',
            website: 'https://metro.example',
        })
    })

    it('el país y la web son opcionales', () => {
        expect(readMap({ ...validMap, country: '  ', website: '' }, countries, zones)).toMatchObject({ country: null, website: null })
    })

    it.each([
        ['sin nombre', { name: '  ' }, /nombre es obligatorio/],
        ['con un nombre demasiado largo', { name: 'x'.repeat(256) }, /no puede superar/],
        ['sin proveedor', { provider: '' }, /proveedor es obligatorio/],
        ['con una barra en el identificador', { externalId: 'a/b' }, /no puede llevar barras/],
        ['con un carácter de control en el proveedor', { provider: 'a\u0007b' }, /no puede llevar barras/],
        ['sin zona horaria', { timezone: '' }, /zona horaria es obligatoria/],
        ['con una zona horaria desconocida', { timezone: 'Marte/Olympus' }, /No reconocemos esa zona horaria/],
        ['con un país desconocido', { country: 'Atlantis' }, /No reconocemos ese país/],
        ['con una web sin http', { website: 'ftp://x.example' }, /http:\/\/ o https:\/\//],
        ['con una web que no es una dirección', { website: 'metro' }, /http:\/\/ o https:\/\//],
        ['con una web demasiado larga', { website: `https://x.example/${'a'.repeat(2050)}` }, /no puede superar/],
    ])('rechaza un mapa %s', (_name, overrides, message) => {
        expect(() => readMap({ ...validMap, ...overrides }, countries, zones)).toThrow(message)
    })
})

describe('colores', () => {
    it.each([
        ['#004b8d', '004B8D'],
        ['  ffd400 ', 'FFD400'],
        ['004B8D', '004B8D'],
    ])('normaliza "%s" a "%s"', (input, expected) => {
        expect(normalizeHex(input)).toBe(expected)
    })

    it.each([['#004B8D', true], ['004b8d', true], ['12345', false], ['GGGGGG', false], ['', false]])('"%s" es válido: %s', (value, valid) => {
        expect(isHexColor(value)).toBe(valid)
    })

    it('dice con qué contraste se lee el texto y qué pasará si no llega a 4,5:1', () => {
        expect(contrastNote({ color: '004B8D', textColor: 'FFFFFF' })).toMatch(/^El texto se lee bien \(\d+\.\d:1\)\.$/)
        expect(contrastNote({ color: 'FFD400', textColor: 'FFFFFF' })).toBe('El texto se lee con 1.4:1; se mostrará en tinta sobre blanco con borde.')
    })

    it('no dice nada si falta un color válido', () => {
        expect(contrastNote({ color: '12', textColor: 'FFFFFF' })).toBeUndefined()
        expect(contrastNote({ color: 'FFFFFF', textColor: 'zz' })).toBeUndefined()
    })
})

describe('datos de una línea', () => {
    const values = { ...EMPTY_LINE, externalId: ' L1 ', shortName: ' L1 ', longName: ' Línea 1 ', type: 'BUS', color: '#ffd400', textColor: '12263a' }

    it('valida una línea nueva y deja los colores sin almohadilla y en mayúsculas', () => {
        expect(readLine(values)).toEqual({
            externalId: 'L1',
            name: { shortName: 'L1', longName: 'Línea 1' },
            type: 'BUS',
            colors: { color: 'FFD400', textColor: '12263A' },
        })
    })

    it('el nombre largo es opcional', () => {
        expect(readLine({ ...values, longName: ' ' }).name).toEqual({ shortName: 'L1', longName: null })
    })

    it.each([
        ['sin identificador', { externalId: '' }, /identificador de la línea es obligatorio/],
        ['con barras en el identificador', { externalId: 'a/b' }, /no puede llevar barras/],
        ['sin nombre corto', { shortName: ' ' }, /nombre corto es obligatorio/],
        ['con un nombre corto demasiado largo', { shortName: 'x'.repeat(256) }, /nombre corto no puede superar/],
        ['con un nombre largo demasiado largo', { longName: 'x'.repeat(256) }, /nombre largo no puede superar/],
        ['con un tipo que no existe', { type: 'TELEFERICO' }, /Elige un tipo de línea/],
        ['con un color de placa no válido', { color: '12' }, /color de la placa/],
        ['con un color de texto no válido', { textColor: 'zz' }, /color del texto/],
    ])('rechaza una línea %s', (_name, overrides, message) => {
        expect(() => readLine({ ...values, ...overrides })).toThrow(message)
    })

    it('los valores de una línea que se edita salen de la propia línea', () => {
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

describe('cambios de una línea', () => {
    const original = line()

    it('sin cambios no hay nada que enviar', () => {
        expect(lineChanges(original, valuesOf(original))).toBeUndefined()
        expect(lineChanges(original, { ...valuesOf(original), color: '#004b8d' })).toBeUndefined()
    })

    it('envía solo lo que cambió', () => {
        expect(lineChanges(original, { ...valuesOf(original), type: 'RAIL' })).toEqual({ type: 'RAIL' })
    })

    it('si cambia un nombre, envía los dos', () => {
        expect(lineChanges(original, { ...valuesOf(original), shortName: 'L77' })).toEqual({ name: { shortName: 'L77', longName: 'Línea 7: A - B' } })
        expect(lineChanges(original, { ...valuesOf(original), longName: '' })).toEqual({ name: { shortName: 'L7', longName: null } })
    })

    it('si cambia un color, envía los dos', () => {
        expect(lineChanges(original, { ...valuesOf(original), color: 'FFD400' })).toEqual({ colors: { color: 'FFD400', textColor: 'FFFFFF' } })
        expect(lineChanges(original, { ...valuesOf(original), textColor: '000000' })).toEqual({ colors: { color: '004B8D', textColor: '000000' } })
    })

    it('puede cambiar varias cosas a la vez', () => {
        expect(lineChanges(original, { ...valuesOf(original), shortName: 'X', type: 'TRAM', color: 'FFD400' })).toEqual({
            name: { shortName: 'X', longName: 'Línea 7: A - B' },
            type: 'TRAM',
            colors: { color: 'FFD400', textColor: 'FFFFFF' },
        })
    })

    it('una línea sin nombre corto guardado cuenta como cambio al ponérselo', () => {
        const unnamed = line({ shortName: '' })

        expect(lineChanges(unnamed, { ...valuesOf(unnamed), shortName: 'L7' })).toEqual({ name: { shortName: 'L7', longName: 'Línea 7: A - B' } })
    })

    it('una línea sin nombre largo no cuenta como cambio si sigue sin tenerlo', () => {
        const plain = line({ longName: '' })

        expect(lineChanges(plain, valuesOf(plain))).toBeUndefined()
    })

    it('con valores no válidos explica qué falla en lugar de enviar nada', () => {
        expect(() => lineChanges(original, { ...valuesOf(original), color: 'x' })).toThrow(/color de la placa/)
    })
})

describe('zonas horarias de un país', () => {
    const original = Intl.Locale

    afterEach(() => {
        Object.defineProperty(Intl, 'Locale', { value: original, configurable: true })
    })

    function stubLocale(factory: () => unknown) {
        Object.defineProperty(Intl, 'Locale', { value: function Locale() { return factory() }, configurable: true })
    }

    it('usa las que da el navegador con getTimeZones', () => {
        stubLocale(() => ({ getTimeZones: () => ['Europe/Madrid', 'Atlantic/Canary'] }))

        expect(zonesForCountry('ES')).toEqual(['Europe/Madrid', 'Atlantic/Canary'])
    })

    it('o con la propiedad timeZones en navegadores más nuevos', () => {
        stubLocale(() => ({ timeZones: ['Europe/Paris'] }))

        expect(zonesForCountry('FR')).toEqual(['Europe/Paris'])
    })

    it('si el navegador no lo sabe o falla, no devuelve ninguna', () => {
        stubLocale(() => ({}))
        expect(zonesForCountry('ES')).toEqual([])

        stubLocale(() => { throw new RangeError('región no válida') })
        expect(zonesForCountry('??')).toEqual([])
    })

    it('pone primero las del país, solo si existen, y no repite ninguna', () => {
        const all = ['Africa/Cairo', 'Atlantic/Canary', 'Europe/Madrid']

        expect(orderZones(all, ['Europe/Madrid', 'Atlantic/Canary', 'Nowhere/Land'])).toEqual(['Europe/Madrid', 'Atlantic/Canary', 'Africa/Cairo'])
        expect(orderZones(all, [])).toEqual(all)
    })
})
