import { useSyncExternalStore } from 'react'

/** Si la consulta de medios se cumple ahora, y se vuelve a evaluar cuando cambia. Sin `matchMedia`, nunca. */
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
