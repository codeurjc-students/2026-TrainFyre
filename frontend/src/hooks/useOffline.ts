import { useSyncExternalStore } from 'react'

function subscribe(notify: () => void) {
    globalThis.addEventListener('online', notify)
    globalThis.addEventListener('offline', notify)

    return () => {
        globalThis.removeEventListener('online', notify)
        globalThis.removeEventListener('offline', notify)
    }
}

/** Whether the device says that it has no connection right now; updated when it comes back or goes away. */
export function useOffline(): boolean {
    return useSyncExternalStore(subscribe, () => globalThis.navigator?.onLine === false, () => false)
}
