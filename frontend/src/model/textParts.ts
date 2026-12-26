/** A piece of a text: plain, or a link with where it goes. */
export interface TextPart {
    /** Its position in the text, which tells apart two equal pieces. */
    readonly start: number
    readonly text: string
    readonly href?: string
}

/** A web address, without the punctuation that closes the sentence and not the address. */
const LINK = /https?:\/\/[^\s<>"]*[^\s<>".,;:!?)»…]/g

/** The mark of a text that was cut: a link before it is not whole and would lead nowhere. */
const CUT = '…'

/** Splits a text into its links and what goes between them, so the links can be followed. */
export function textParts(text: string): TextPart[] {
    const parts: TextPart[] = []
    let end = 0

    for (const match of text.matchAll(LINK)) {
        const href = match[0]
        const next = match.index + href.length

        if (text[next] === CUT) continue
        if (match.index > end) parts.push({ start: end, text: text.slice(end, match.index) })
        parts.push({ start: match.index, text: href, href })
        end = next
    }

    if (end < text.length) parts.push({ start: end, text: text.slice(end) })

    return parts
}
