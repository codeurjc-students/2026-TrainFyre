import { useEffect, useState } from 'react'

/** How long a load takes to feel slow: before this, a skeleton would only flicker. */
export const SKELETON_DELAY_MS = 200

/**
 * Becomes `true` when the component that uses it has been mounted for `delay` ms. It is used in the loading
 * indicators, which are mounted when the load starts and unmounted when it ends: this way they are only seen if the
 * load takes long.
 */
export function useAfterDelay(delay = SKELETON_DELAY_MS): boolean {
    const [elapsed, setElapsed] = useState(false)

    useEffect(() => {
        const timer = setTimeout(() => setElapsed(true), delay)

        return () => clearTimeout(timer)
    }, [delay])

    return elapsed
}
