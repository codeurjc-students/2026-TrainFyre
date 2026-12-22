import { useRef } from 'react'

/**
 * Brings an element into view when an action has changed it and it is above what is seen. `request` is called on
 * acting; `attach` is the reference of the element: when it appears with the request pending, and only if it is off
 * screen at the top, it scrolls to it.
 */
export function useReveal() {
    const wanted = useRef(false)

    return {
        request: () => { wanted.current = true },
        attach: (element: HTMLElement | null) => {
            if (!element || !wanted.current) return

            wanted.current = false

            if (element.getBoundingClientRect().top < 0) element.scrollIntoView?.({ block: 'start' })
        },
    }
}
