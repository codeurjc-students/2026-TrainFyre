import { useEffect } from 'react'

import { checkSession, getAuthState, renewSession } from '../api'

/** How long before it expires the session is renewed: with less, the timers of a hidden tab could arrive late. */
const RENEWAL_MARGIN_MS = 2 * 60_000
const CHECK_MS = 30_000
const SIGNS_OF_USE = ['pointerdown', 'keydown', 'wheel']

/**
 * Keeps the session open while the page is used: shortly before it expires it is renewed, if the page has been used
 * since the last time, and otherwise it ends. It is also checked on coming back to the tab.
 */
export function useSessionWatch() {
    useEffect(() => {
        let used = false
        let renewing = false

        const onUse = () => { used = true }

        async function check() {
            checkSession()

            const { session } = getAuthState()

            if (!session || !used || renewing || session.deadline - Date.now() > RENEWAL_MARGIN_MS) return

            renewing = true
            used = false

            try {
                await renewSession(session)
            } catch {
                // It is tried again until it expires. If it was the server that ended it, it is already closed.
                used = true
            } finally {
                renewing = false
            }
        }

        const timer = setInterval(check, CHECK_MS)

        globalThis.addEventListener('focus', check)
        document.addEventListener('visibilitychange', check)
        for (const sign of SIGNS_OF_USE) document.addEventListener(sign, onUse, { capture: true, passive: true })

        return () => {
            clearInterval(timer)
            globalThis.removeEventListener('focus', check)
            document.removeEventListener('visibilitychange', check)
            for (const sign of SIGNS_OF_USE) document.removeEventListener(sign, onUse, { capture: true })
        }
    }, [])
}
