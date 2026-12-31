import { useEffect, useEffectEvent } from 'react'

/** How often a page in view refreshes. The server asks the providers every minute. */
export const REFRESH_MS = 2 * 60_000

/** How old the data has to be to refresh it on coming back to the tab. */
export const STALE_MS = 60_000

/**
 * Refreshes a page that is left open: every so often while it is in view, and on coming back to it. While it is hidden
 * nothing is requested. The count starts with the last data that arrived, so pressing «Actualizar» delays it.
 */
export function useAutoRefresh(updatedAt: Date | undefined, refresh: () => void, enabled = true, every = REFRESH_MS) {
    const onDue = useEffectEvent(refresh)
    const since = updatedAt?.getTime()

    useEffect(() => {
        if (!enabled || since === undefined) return

        const arrived = since

        function refreshIfOlderThan(age: number) {
            if (document.visibilityState === 'visible' && Date.now() - arrived >= age) onDue()
        }

        const onReturn = () => refreshIfOlderThan(Math.min(STALE_MS, every))
        const timer = setInterval(() => refreshIfOlderThan(0), every)

        document.addEventListener('visibilitychange', onReturn)

        return () => {
            clearInterval(timer)
            document.removeEventListener('visibilitychange', onReturn)
        }
    }, [enabled, since, every])
}
