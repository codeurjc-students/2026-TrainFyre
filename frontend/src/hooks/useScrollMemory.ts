import { useEffect, useLayoutEffect, useRef } from 'react'

/** How long to wait, at most, for the page to grow enough to go back to the stored point. */
export const RESTORE_TIMEOUT_MS = 3000

/** Vertical position of each history entry, by its key. It lives as long as the tab. */
const positions = new Map<string, number>()

/** Gestures with which the person takes control: if they appear, the stored point is no longer looked for. */
const TAKEOVER = ['wheel', 'touchstart', 'keydown', 'pointerdown'] as const

function reachable(target: number): boolean {
    return document.documentElement.scrollHeight - globalThis.innerHeight >= target
}

/**
 * Waits until the page is tall enough (the data arrives after painting) and goes back to the stored point. It gives up
 * if the time passes or if the person starts to move on their own. Returns how to cancel it.
 */
function restore(target: number): () => void {
    let observer: ResizeObserver | undefined

    function stop() {
        observer?.disconnect()
        clearTimeout(timer)
        for (const type of TAKEOVER) globalThis.removeEventListener(type, stop)
    }

    function attempt() {
        if (!reachable(target)) return
        globalThis.scrollTo({ top: target })
        stop()
    }

    const timer = setTimeout(stop, RESTORE_TIMEOUT_MS)

    for (const type of TAKEOVER) globalThis.addEventListener(type, stop, { passive: true })
    if (typeof ResizeObserver !== 'undefined') {
        observer = new ResizeObserver(attempt)
        observer.observe(document.body)
    }
    attempt()

    return stop
}

/**
 * Going to another page starts at the top; going back (or forward) recovers the point where it was left, as in any
 * traditional website. `key` identifies the history entry; `back` says whether it was reached through it.
 */
export function useScrollMemory(path: string, key: string, back: boolean) {
    const current = useRef(key)
    const arrival = useRef(back)
    const shown = useRef(path)

    // Before painting: the scroll caused by the new page already counts for its own entry.
    useLayoutEffect(() => {
        // Another address of the same page (a filter, more results) is still at the same point.
        if (shown.current === path && !back) positions.set(key, globalThis.scrollY)
        shown.current = path
        current.current = key
        arrival.current = back
    }, [path, key, back])

    useEffect(() => {
        if ('scrollRestoration' in history) history.scrollRestoration = 'manual'

        const save = () => positions.set(current.current, globalThis.scrollY)

        globalThis.addEventListener('scroll', save, { passive: true })

        return () => globalThis.removeEventListener('scroll', save)
    }, [])

    useEffect(() => {
        const saved = arrival.current ? positions.get(current.current) : undefined

        if (!saved) {
            globalThis.scrollTo({ top: 0 })
            return
        }

        return restore(saved)
        // Only when the page changes: the filters stored in the address do not move the view.
    }, [path])
}
