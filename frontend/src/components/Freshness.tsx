import { useEffect } from 'react'

import { useNow } from '../hooks/useNow'
import { useOffline } from '../hooks/useOffline'
import { ageLabel, timeLabel } from '../model'
import styles from './Freshness.module.css'
import { Notice } from './Notice'
import { Button } from './ui/Button'

interface FreshnessProps {
    /** Cuándo llegaron los datos que se ven. */
    readonly updatedAt: Date
    /** Se está pidiendo una versión nueva mientras se siguen viendo estos datos. */
    readonly refreshing: boolean
    /** Por qué falló la última actualización, o vacío si fue bien. */
    readonly failed: string
    readonly retry: () => void
}

const MINUTE_MS = 60_000

/**
 * De cuándo son los datos que se ven. Si una actualización falla se conservan los de antes y se dice, con su hora y
 * su antigüedad, para que nadie tome por actual lo que no lo es; sin conexión se reintenta solo al volver.
 */
export function Freshness({ updatedAt, refreshing, failed, retry }: FreshnessProps) {
    const now = useNow(MINUTE_MS)
    const offline = useOffline()
    const age = `de las ${timeLabel(updatedAt)} (${ageLabel(now - updatedAt.getTime())})`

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
                        {offline ? 'Sin conexión.' : 'No se pudo actualizar.'} Lo que ves es {age}.
                        {offline && ' Se actualizará solo al volver.'}
                    </span>
                    <Button compact onClick={retry}>Reintentar</Button>
                </span>
            </Notice>
        )
    }

    return <p className={styles.freshness}>Datos {age}{refreshing && ' · Actualizando…'}</p>
}
