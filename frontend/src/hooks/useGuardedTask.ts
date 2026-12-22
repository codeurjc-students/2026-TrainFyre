import { useCallback, useRef, useState } from 'react'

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
 */
export function useGuardedTask() {
    const locked = useRef(false)
    const [busy, setBusy] = useState(false)
    const [error, setError] = useState('')

    const run = useCallback((task: () => Promise<void>) => {
        if (locked.current) return

        locked.current = true
        setBusy(true)
        setError('')

        void execute(task, setError).finally(() => {
            locked.current = false
            setBusy(false)
        })
    }, [])

    return { busy, error, run }
}
