import { useEffect, useState } from 'react'

/** How far one has to have scrolled down from the top to start hiding, in pixels. */
const TOP_ZONE = 80
/** How much the scroll has to move since the last gesture to count as a new one and not as a tremor. */
const GESTURE = 8
const BOTTOM_ZONE = 4

/**
 * Whether something fixed (the bottom bar of phones) has to hide: it hides on scrolling down and reappears as soon as
 * one scrolls up, and it is always seen at the very top and at the end of the page. Whoever uses it has to leave it
 * visible while it has the focus.
 */
export function useScrollHidden(): boolean {
    const [hidden, setHidden] = useState(false)

    useEffect(() => {
        let last = globalThis.scrollY

        function onScroll() {
            const y = globalThis.scrollY
            const atBottom = globalThis.innerHeight + y >= document.documentElement.scrollHeight - BOTTOM_ZONE

            if (y < TOP_ZONE || atBottom) {
                setHidden(false)
                last = y
            } else if (Math.abs(y - last) > GESTURE) {
                // The reference only moves with each gesture: a slow scroll adds up until it counts.
                setHidden(y > last)
                last = y
            }
        }

        globalThis.addEventListener('scroll', onScroll, { passive: true })

        return () => globalThis.removeEventListener('scroll', onScroll)
    }, [])

    return hidden
}
