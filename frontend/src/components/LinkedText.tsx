import { textParts } from '../model'

/** A text of a provider whose web addresses can be followed. It is never read as HTML. */
export function LinkedText({ children }: { readonly children: string }) {
    return textParts(children).map(({ start, text, href }) => (href
        ? <a key={start} href={href} rel="noreferrer noopener">{text}</a>
        : text))
}
