import { useState } from 'react'

import { REFRESH_MS, useAutoRefresh } from './useAutoRefresh'
import { useNow } from './useNow'
import { useResource } from './useResource'

/** The server reads what the vehicles do as often as this. */
export const LIVE_REFRESH_MS = 20_000

const NOTHING: readonly never[] = []

/**
 * What is happening now, renewed while the page is in view. It is an extra: if it cannot be known, or once it is older
 * than `expiry`, there is nothing and nobody is told. While there is nothing it is asked less often, because most of
 * the providers do not say it. Without `load`, nothing is asked.
 */
export function useLiveList<T>(key: string, load: ((signal: AbortSignal) => Promise<readonly T[]>) | undefined, expiry: number): readonly T[] {
    const { data, updatedAt, loading, refreshing, reload } = useResource(
        key,
        signal => load?.(signal) ?? Promise.resolve(NOTHING),
        { keepPrevious: true },
    )
    const [opened] = useState(() => new Date())
    const now = useNow(LIVE_REFRESH_MS)
    const items = data ?? NOTHING

    // One that is taking long is not cut to start again.
    useAutoRefresh(updatedAt ?? opened, reload, Boolean(load) && !loading && !refreshing, items.length > 0 ? LIVE_REFRESH_MS : REFRESH_MS)

    return updatedAt && now - updatedAt.getTime() < expiry ? items : NOTHING
}
