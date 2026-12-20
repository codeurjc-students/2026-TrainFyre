import { useSyncExternalStore } from 'react'

function subscribe(notify: () => void) {
    globalThis.addEventListener('online', notify)
    globalThis.addEventListener('offline', notify)

    return () => {
        globalThis.removeEventListener('online', notify)
        globalThis.removeEventListener('offline', notify)
    }
}

/** Si el dispositivo dice que no tiene conexión ahora mismo, y se actualiza cuando vuelve o se va. */
export function useOffline(): boolean {
    return useSyncExternalStore(subscribe, () => globalThis.navigator?.onLine === false, () => false)
}
