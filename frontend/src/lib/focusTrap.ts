const FOCUSABLE = 'button:not(:disabled), input:not(:disabled), select:not(:disabled), a[href]'

/**
 * Keeps Tab inside `root`: from the last element it goes to the first and the other way round. If the focus was lost
 * (it is outside, or on a button that is disabled now), it comes back in.
 */
export function keepFocusInside(event: KeyboardEvent, root: HTMLElement) {
    const items = [...root.querySelectorAll<HTMLElement>(FOCUSABLE)]
    const [from, to] = event.shiftKey ? [items[0], items.at(-1)] : [items.at(-1), items[0]]

    const current = document.activeElement
    const inside = root.contains(current) && !current?.matches(':disabled')

    if (inside && current !== from) return

    event.preventDefault()
    to?.focus()
}
