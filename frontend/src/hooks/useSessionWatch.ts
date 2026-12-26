import { useEffect } from 'react'

import { checkSession } from '../api'

/** Revalidates the session when the tab regains focus or becomes visible again. */
export function useSessionWatch() {
    useEffect(() => {
        const check = () => checkSession()

        globalThis.addEventListener('focus', check)
        document.addEventListener('visibilitychange', check)

        return () => {
            globalThis.removeEventListener('focus', check)
            document.removeEventListener('visibilitychange', check)
        }
    }, [])
}
