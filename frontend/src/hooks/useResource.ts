import { useCallback, useEffect, useEffectEvent, useState } from 'react'

import { ApiError } from '../api'
import { messageOf } from '../model'

interface Settled<T> {
    id: string
    data?: T
    error: string
    /** The server said that it does not exist (404): trying again will not make it appear. */
    missing?: boolean
}

/** The last thing that arrived correctly for a key, with its time. */
interface Last<T> {
    readonly key: string
    readonly data: T
    readonly at: Date
}

interface ResourceOptions {
    /**
     * When the same key is reloaded, the previous data is still returned while the new data arrives, and also if the
     * reload fails: instead of being left with nothing, whoever shows it can say how old it is and that it could not
     * be updated.
     */
    readonly keepPrevious?: boolean
}

/** What is seen of a resource depending on what has arrived and what was there before (only if keeping it was requested). */
function viewOf<T>(settled: Settled<T> | undefined, last: Last<T> | undefined, key: string, keepPrevious: boolean) {
    const failed = settled?.error ?? ''
    const previous = keepPrevious && last?.key === key ? last : undefined

    return {
        data: settled && !failed ? settled.data : previous?.data,
        /** The load failed and there is nothing earlier to show. */
        error: previous ? '' : failed,
        loading: !settled && !previous,
        /** A new version is being requested and meanwhile the previous one is seen. */
        refreshing: !settled && Boolean(previous),
        /** The refresh failed: the previous data is still seen. */
        refreshError: previous ? failed : '',
        /** When the last thing loaded correctly for this key arrived. */
        updatedAt: last?.key === key ? last.at : undefined,
    }
}

/**
 * Loads an asynchronous resource and reloads it when `key` changes or `reload` is called. It cancels the request in
 * progress on unmount or when the key changes.
 */
export function useResource<T>(
    key: string,
    loader: (signal: AbortSignal) => Promise<T>,
    { keepPrevious = false }: ResourceOptions = {},
) {
    const [revision, setRevision] = useState(0)
    const [result, setResult] = useState<Settled<T>>()
    const [last, setLast] = useState<Last<T>>()
    const load = useEffectEvent(loader)
    const id = `${key}#${revision}`

    useEffect(() => {
        const controller = new AbortController()

        load(controller.signal)
            .then(data => {
                if (controller.signal.aborted) return

                setResult({ id, data, error: '' })
                setLast({ key, data, at: new Date() })
            })
            .catch((reason: unknown) => {
                if (!controller.signal.aborted) {
                    setResult({ id, error: messageOf(reason), missing: reason instanceof ApiError && reason.status === 404 })
                }
            })

        return () => controller.abort()
    }, [id, key])

    const reload = useCallback(() => setRevision(value => value + 1), [])

    const settled = result?.id === id ? result : undefined
    const view = viewOf(settled, last, key, keepPrevious)

    // What was requested does not exist (and there is nothing earlier to show): instead of retrying, going back is
    // offered.
    return { ...view, missing: Boolean(view.error) && settled?.missing === true, reload }
}
