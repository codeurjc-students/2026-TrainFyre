import { useEffect } from 'react'

import { useNow } from '../hooks/useNow'
import { useOffline } from '../hooks/useOffline'
import { ageLabel, timeLabel } from '../model'
import styles from './Freshness.module.css'
import { Notice } from './Notice'
import { Button } from './ui/Button'

interface FreshnessProps {
    /** When the data on screen arrived. */
    readonly updatedAt: Date
    /** A new version is being requested while this data is still shown. */
    readonly refreshing: boolean
    /** Why the last refresh failed, or empty if it went well. */
    readonly failed: string
    readonly retry: () => void
}

const MINUTE_MS = 60_000

/**
 * How old the data on screen is. If a refresh fails, the previous data is kept and this is said, with its time and its
 * age, so that nobody takes as current what is not; without a connection it retries by itself when it comes back.
 */
export function Freshness({ updatedAt, refreshing, failed, retry }: FreshnessProps) {
    const now = useNow(MINUTE_MS)
    const offline = useOffline()
    const time = `de las ${timeLabel(updatedAt)}`
    const age = ` (${ageLabel(now - updatedAt.getTime())})`

    useEffect(() => {
        if (!failed) return

        globalThis.addEventListener('online', retry)

        return () => globalThis.removeEventListener('online', retry)
    }, [failed, retry])

    if (failed) {
        return (
            <Notice error>
                <span className={styles.failed}>
                    <span>
                        {/* The age changes every minute, and the whole notice would be announced again with it. */}
                        {offline ? 'Sin conexión.' : 'No se pudo actualizar.'} Lo que ves es {time}<span aria-hidden="true">{age}</span>.
                        {offline && ' Se actualizará solo al volver.'}
                    </span>
                    <Button compact onClick={retry}>Reintentar</Button>
                </span>
            </Notice>
        )
    }

    return <p className={styles.freshness}>Datos {time}{age}{refreshing && ' · Actualizando…'}</p>
}
