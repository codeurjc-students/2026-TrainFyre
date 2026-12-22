import { useLayoutEffect, useState } from 'react'

const NONE = { top: 0, right: 0, bottom: 0, left: 0 }

/**
 * How much a panel that floats over the map covers on the right, measured in real pixels (what there is between its
 * left edge and the one of the window). It is measured again when the panel changes its size or the window is resized.
 * With `enabled` false, or without the element, it covers nothing.
 */
export function useRightInset(elementId: string, enabled: boolean) {
    const [inset, setInset] = useState(NONE)

    useLayoutEffect(() => {
        const element = enabled ? document.getElementById(elementId) : null

        if (!element) return

        const measure = () => {
            const right = Math.max(0, Math.round(globalThis.innerWidth - element.getBoundingClientRect().left))

            setInset(current => (current.right === right ? current : { ...NONE, right }))
        }
        const observer = typeof ResizeObserver === 'undefined' ? undefined : new ResizeObserver(measure)

        measure()
        observer?.observe(element)
        globalThis.addEventListener('resize', measure)

        return () => {
            observer?.disconnect()
            globalThis.removeEventListener('resize', measure)
        }
    }, [elementId, enabled])

    return enabled ? inset : NONE
}
