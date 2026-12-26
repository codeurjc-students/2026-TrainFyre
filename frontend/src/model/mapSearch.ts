import { routeName } from './network'

import type { NetworkLine, TransportMapSummary } from './types'

const FUZZY_MIN_LENGTH = 4

/** Lowercase, without accents or punctuation: what the user types and what the catalogue says are compared the same way. */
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

/** Do they differ in a single insertion, deletion or substitution at most? */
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

/** How well a typed word fits the words of a text; lower is better, `undefined` is nothing. */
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

/** A word of the main text (the name of a map, the code of a line) weighs more than one of the rest. */
const SECONDARY_PENALTY = 4

/** How well the typed words fit a main text and a secondary one, or `undefined` if any of them is in neither. */
function totalScore(tokens: string[], primary: string[], secondary: string[]): number | undefined {
    let total = 0

    for (const token of tokens) {
        const inPrimary = tokenScore(token, primary)
        const elsewhere = tokenScore(token, secondary)
        const score = inPrimary ?? (elsewhere === undefined ? undefined : elsewhere + SECONDARY_PENALTY)

        if (score === undefined) return undefined
        total += score
    }

    return total
}

function mapScore(tokens: string[], map: TransportMapSummary): number | undefined {
    return totalScore(tokens, words(map.name), [...words(map.country), ...words(map.provider), ...words(map.externalId)])
}

function byName(a: TransportMapSummary, b: TransportMapSummary): number {
    return a.name.localeCompare(b.name, 'es')
}

/**
 * Maps that fit what was typed, from most to least relevant. Each typed word must appear (in any order, ignoring
 * accents and case, with one typo tolerated). Without text, it returns all of them: first the preferred ones and then
 * the rest by name.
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

/**
 * Lines that fit what was typed, with the same rules as the maps: first the ones of that code and then the ones that
 * have it in the name. Without text, all of them in the order of the network.
 */
export function searchLines(lines: readonly NetworkLine[], query: string): readonly NetworkLine[] {
    const tokens = words(query)

    if (!tokens.length) return lines

    return lines
        .flatMap(line => {
            const score = totalScore(tokens, words(line.shortName), words(routeName(line.longName)))

            return score === undefined ? [] : [{ line, score }]
        })
        .sort((a, b) => a.score - b.score)
        .map(item => item.line)
}
