import { useCallback, useEffect, useRef, useState } from 'react'

import { messageOf } from '../model'

async function execute(task: () => Promise<void>, fail: (message: string) => void) {
    try {
        await task()
    } catch (reason) {
        fail(messageOf(reason))
    }
}

/**
 * Runs an asynchronous task avoiding duplicate submissions and exposing the "busy" state and the last readable error.
 * What is disabled meanwhile loses the focus: at the end it goes back to where it was.
 */
export function useGuardedTask() {
    const locked = useRef(false)
    const origin = useRef<Element | null>(null)
    const [busy, setBusy] = useState(false)
    const [error, setError] = useState('')

    const run = useCallback((task: () => Promise<void>) => {
        if (locked.current) return

        locked.current = true
        origin.current = document.activeElement
        setBusy(true)
        setError('')

        void execute(task, setError).finally(() => {
            locked.current = false
            setBusy(false)
        })
    }, [])

    useEffect(() => {
        if (busy || document.activeElement !== document.body) return
        if (origin.current instanceof HTMLElement) origin.current.focus()
    }, [busy])

    return { busy, error, run }
}
