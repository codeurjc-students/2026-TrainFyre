import { contrastRatio } from './color'
import { findCountry } from './countries'
import { lineTypeLabels } from './labels'

import type { CountryOption } from './countries'
import type { LineType, NetworkLine } from './types'

const NAME_MAX = 255
const IDENTIFIER_MAX = 255
const WEBSITE_MAX = 2048
const HEX = /^[0-9A-F]{6}$/
// Lo mismo que acepta el servidor: cualquier carácter menos barras y caracteres de control.
const IDENTIFIER = /^[^/\p{Cc}]+$/u

/** Lo que se envía para crear o actualizar los datos de un mapa. */
export interface MapInput {
    readonly provider: string
    readonly externalId: string
    readonly name: string
    readonly timezone: string
    readonly country: string | null
    readonly website: string | null
}

/** Los campos de un formulario de línea, tal como los escribe quien administra. */
export interface LineValues {
    readonly externalId: string
    readonly shortName: string
    readonly longName: string
    readonly type: string
    readonly color: string
    readonly textColor: string
}

/** Lo que se envía para crear una línea. */
export interface LineInput {
    readonly externalId: string
    readonly name: { readonly shortName: string | null, readonly longName: string | null }
    readonly type: LineType
    readonly colors: { readonly color: string, readonly textColor: string }
}

/** Solo lo que cambió de una línea: el servidor exige al menos un cambio. */
export interface LineChanges {
    readonly name?: { readonly shortName: string | null, readonly longName: string | null }
    readonly type?: LineType
    readonly colors?: { readonly color: string, readonly textColor: string }
}

export const EMPTY_LINE: LineValues = {
    externalId: '',
    shortName: '',
    longName: '',
    type: 'METRO',
    color: '004B8D',
    textColor: 'FFFFFF',
}

/** Un color escrito a mano ("#004b8d", "004B8D "): sin almohadilla, en mayúsculas y sin espacios. */
export function normalizeHex(value: string): string {
    return value.trim().replace(/^#/, '').toUpperCase()
}

export function isHexColor(value: string): boolean {
    return HEX.test(normalizeHex(value))
}

function required(value: string, label: string, max: number): string {
    const trimmed = value.trim()

    if (!trimmed) throw new Error(`${label} es obligatorio.`)
    if (trimmed.length > max) throw new Error(`${label} no puede superar los ${max} caracteres.`)

    return trimmed
}

function identifier(value: string, label: string): string {
    const trimmed = required(value, label, IDENTIFIER_MAX)

    if (!IDENTIFIER.test(trimmed)) throw new Error(`${label} no puede llevar barras ni caracteres de control.`)

    return trimmed
}

function website(value: string): string | null {
    const trimmed = value.trim()

    if (!trimmed) return null
    if (trimmed.length > WEBSITE_MAX) throw new Error(`La web no puede superar los ${WEBSITE_MAX} caracteres.`)

    try {
        const url = new URL(trimmed)

        if (url.protocol === 'http:' || url.protocol === 'https:') return trimmed
    } catch {
        // Cae al error de abajo.
    }

    throw new Error('La web debe ser una dirección que empiece por http:// o https://.')
}

function country(value: string, countries: readonly CountryOption[]): string | null {
    if (!value.trim()) return null

    const found = findCountry(value, countries)

    if (!found) throw new Error('No reconocemos ese país. Elige uno de la lista.')

    return found.code
}

/** Valida los datos de un mapa y los deja como los espera la API. */
export function readMap(
    values: Record<'provider' | 'externalId' | 'name' | 'timezone' | 'country' | 'website', string>,
    countries: readonly CountryOption[],
    timeZones: readonly string[],
): MapInput {
    const timezone = values.timezone.trim()

    if (!timezone) throw new Error('La zona horaria es obligatoria.')
    if (!timeZones.includes(timezone)) throw new Error('No reconocemos esa zona horaria. Elige una de la lista.')

    return {
        provider: identifier(values.provider, 'El proveedor'),
        externalId: identifier(values.externalId, 'El identificador del mapa'),
        name: required(values.name, 'El nombre', NAME_MAX),
        timezone,
        country: country(values.country, countries),
        website: website(values.website),
    }
}

function optional(value: string, label: string): string | null {
    const trimmed = value.trim()

    if (trimmed.length > NAME_MAX) throw new Error(`${label} no puede superar los ${NAME_MAX} caracteres.`)

    return trimmed || null
}

function lineType(value: string): LineType {
    if (!Object.hasOwn(lineTypeLabels, value)) throw new Error('Elige un tipo de línea.')

    return value as LineType
}

function colors(values: Pick<LineValues, 'color' | 'textColor'>) {
    if (!isHexColor(values.color)) throw new Error('El color de la placa debe tener seis dígitos hexadecimales, por ejemplo 004B8D.')
    if (!isHexColor(values.textColor)) throw new Error('El color del texto debe tener seis dígitos hexadecimales, por ejemplo FFFFFF.')

    return { color: normalizeHex(values.color), textColor: normalizeHex(values.textColor) }
}

function lineName(values: Pick<LineValues, 'shortName' | 'longName'>) {
    const shortName = optional(values.shortName, 'El nombre corto')

    if (!shortName) throw new Error('El nombre corto es obligatorio: es lo que se ve en la placa.')

    return { shortName, longName: optional(values.longName, 'El nombre largo') }
}

/** Valida una línea nueva y la deja como la espera la API. */
export function readLine(values: LineValues): LineInput {
    return {
        externalId: identifier(values.externalId, 'El identificador de la línea'),
        name: lineName(values),
        type: lineType(values.type),
        colors: colors(values),
    }
}

/** Los valores de un formulario de edición, a partir de la línea que se edita. */
export function valuesOf(line: NetworkLine): LineValues {
    return {
        externalId: line.externalId,
        shortName: line.shortName ?? '',
        longName: line.longName ?? '',
        type: line.type,
        color: line.color,
        textColor: line.textColor,
    }
}

/**
 * Lo que cambió respecto a la línea original, o `undefined` si no cambió nada. Si cambia un nombre se
 * envían los dos, y si cambia un color se envían los dos: así el servidor nunca recibe media pareja.
 */
export function lineChanges(original: NetworkLine, values: LineValues): LineChanges | undefined {
    const name = lineName(values)
    const next = { type: lineType(values.type), colors: colors(values) }
    const nameChanged = name.shortName !== (original.shortName || null) || name.longName !== (original.longName || null)
    const colorsChanged = next.colors.color !== original.color.toUpperCase() || next.colors.textColor !== original.textColor.toUpperCase()
    const typeChanged = next.type !== original.type

    if (!nameChanged && !colorsChanged && !typeChanged) return undefined

    return {
        ...(nameChanged && { name }),
        ...(typeChanged && { type: next.type }),
        ...(colorsChanged && { colors: next.colors }),
    }
}

const CONTRAST_MIN = 4.5

/** Frase sobre cómo se lee el texto de una placa con esos dos colores, o `undefined` si falta alguno. */
export function contrastNote(values: Pick<LineValues, 'color' | 'textColor'>): string | undefined {
    if (!isHexColor(values.color) || !isHexColor(values.textColor)) return undefined

    const ratio = contrastRatio(normalizeHex(values.color), normalizeHex(values.textColor))
    const text = `El texto se lee con ${ratio.toFixed(1)}:1`

    return ratio >= CONTRAST_MIN ? `El texto se lee bien (${ratio.toFixed(1)}:1).` : `${text}; se mostrará en tinta sobre blanco con borde.`
}
