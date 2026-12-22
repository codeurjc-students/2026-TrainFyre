import { useSyncExternalStore } from 'react'

/** Whether the media query matches now, evaluated again when it changes. Without `matchMedia`, never. */
export function useMediaQuery(query: string): boolean {
    return useSyncExternalStore(
        notify => {
            const list = globalThis.matchMedia?.(query)

            list?.addEventListener('change', notify)

            return () => list?.removeEventListener('change', notify)
        },
        () => globalThis.matchMedia?.(query).matches ?? false,
        () => false,
    )
}
