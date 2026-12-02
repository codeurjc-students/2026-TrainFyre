import type { TransportMapSummary } from './types'

const FUZZY_MIN_LENGTH = 4

/** Minúsculas, sin tildes ni signos: lo que el usuario teclea y lo que dice el catálogo se comparan igual. */
export function normalizeText(value: string): string {
    return value
        .normalize('NFD')
        .replaceAll(/\p{M}/gu, '')
        .toLowerCase()
        .replaceAll(/[^\p{L}\p{N}]+/gu, ' ')
        .trim()
}

function words(value: string): string[] {
    const normalized = normalizeText(value)

    return normalized ? normalized.split(' ') : []
}

/** ¿Se diferencian en una sola inserción, borrado o sustitución como máximo? */
function withinOneEdit(a: string, b: string): boolean {
    if (Math.abs(a.length - b.length) > 1) return false

    let i = 0
    let j = 0
    let edits = 0

    while (i < a.length && j < b.length) {
        if (a[i] === b[j]) {
            i++
            j++
            continue
        }

        edits++
        if (edits > 1) return false

        if (a.length > b.length) i++
        else if (a.length < b.length) j++
        else {
            i++
            j++
        }
    }

    return edits + (a.length - i) + (b.length - j) <= 1
}

/** Cuánto encaja una palabra tecleada con las palabras de un texto; menor es mejor, `undefined` es nada. */
function tokenScore(token: string, candidates: string[]): number | undefined {
    let best: number | undefined

    for (const word of candidates) {
        let score: number | undefined

        if (word === token) score = 0
        else if (word.startsWith(token)) score = 1
        else if (word.includes(token)) score = 2
        else if (
            token.length >= FUZZY_MIN_LENGTH &&
            (withinOneEdit(token, word) || withinOneEdit(token, word.slice(0, token.length)))
        ) score = 3

        if (score !== undefined && (best === undefined || score < best)) best = score
    }

    return best
}

/** Una palabra del nombre pesa más que una del país o del proveedor. */
const SECONDARY_PENALTY = 4

function mapScore(tokens: string[], map: TransportMapSummary): number | undefined {
    const primary = words(map.name)
    const secondary = [...words(map.country), ...words(map.provider), ...words(map.externalId)]
    let total = 0

    for (const token of tokens) {
        const inName = tokenScore(token, primary)
        const elsewhere = tokenScore(token, secondary)
        const score = inName ?? (elsewhere === undefined ? undefined : elsewhere + SECONDARY_PENALTY)

        if (score === undefined) return undefined
        total += score
    }

    return total
}

function byName(a: TransportMapSummary, b: TransportMapSummary): number {
    return a.name.localeCompare(b.name, 'es')
}

/**
 * Mapas que encajan con lo escrito, de más a menos relevantes. Cada palabra tecleada debe aparecer
 * (en cualquier orden, sin tildes ni mayúsculas, con una errata tolerada). Sin texto, devuelve todos:
 * primero los preferidos y luego el resto por nombre.
 */
export function searchMaps(
    maps: readonly TransportMapSummary[],
    query: string,
    preferredIds: readonly string[] = [],
): TransportMapSummary[] {
    const tokens = words(query)
    const preference = (map: TransportMapSummary) => {
        const index = preferredIds.indexOf(map.id)

        return index === -1 ? preferredIds.length : index
    }

    if (!tokens.length) {
        return [...maps].sort((a, b) => preference(a) - preference(b) || byName(a, b))
    }

    return maps
        .flatMap(map => {
            const score = mapScore(tokens, map)

            return score === undefined ? [] : [{ map, score }]
        })
        .sort((a, b) => a.score - b.score || preference(a.map) - preference(b.map) || byName(a.map, b.map))
        .map(item => item.map)
}
