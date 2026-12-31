import { useEffect } from 'react'

import { useOffline } from '../hooks/useOffline'
import { Notice } from './Notice'
import { Button, ButtonLink } from './ui/Button'
import { Card } from './ui/Card'

interface RetryProps {
    readonly error: string
    readonly retry: () => void
    /** What was requested does not exist: reloading will not bring it, so `back` is offered instead of the retry button. */
    readonly missing?: boolean
    readonly back?: { readonly to: string, readonly label: string }
    /** Without its own card: inside something that already has one. */
    readonly bare?: boolean
}

const OFFLINE = 'Sin conexión a internet. Cuando vuelva se cargará de nuevo solo, o pulsa el botón.'

/** A loading error with its button to retry; without a connection it says so and retries by itself when it comes back. */
export function Retry({ error, retry, missing = false, back, bare = false }: RetryProps) {
    const offline = useOffline()
    const content = (
        <>
            <Notice error>{offline ? OFFLINE : error}</Notice>
            {missing && back
                ? <ButtonLink to={back.to}>{back.label}</ButtonLink>
                : <Button onClick={retry}>Volver a cargar</Button>}
        </>
    )

    useEffect(() => {
        globalThis.addEventListener('online', retry)

        return () => globalThis.removeEventListener('online', retry)
    }, [retry])

    return bare ? <div>{content}</div> : <Card>{content}</Card>
}
