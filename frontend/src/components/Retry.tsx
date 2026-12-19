import { useEffect } from 'react'

import { useOffline } from '../hooks/useOffline'
import { Notice } from './Notice'
import { Button, ButtonLink } from './ui/Button'
import { Card } from './ui/Card'

interface RetryProps {
    readonly error: string
    readonly retry: () => void
    /** Lo pedido no existe: recargar no lo traerá, así que se ofrece `back` en lugar del botón de reintentar. */
    readonly missing?: boolean
    readonly back?: { readonly to: string, readonly label: string }
}

const OFFLINE = 'Sin conexión a internet. Cuando vuelva se cargará de nuevo solo, o pulsa el botón.'

/** Un error de carga con su botón para reintentar; sin conexión lo dice y reintenta solo al volver. */
export function Retry({ error, retry, missing = false, back }: RetryProps) {
    const offline = useOffline()

    useEffect(() => {
        globalThis.addEventListener('online', retry)

        return () => globalThis.removeEventListener('online', retry)
    }, [retry])

    return (
        <Card>
            <Notice error>{offline ? OFFLINE : error}</Notice>
            {missing && back
                ? <ButtonLink to={back.to}>{back.label}</ButtonLink>
                : <Button onClick={retry}>Volver a cargar</Button>}
        </Card>
    )
}
