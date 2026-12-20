import { useCallback, useEffect, useEffectEvent, useState } from 'react'

import { ApiError } from '../api'
import { messageOf } from '../model'

interface Settled<T> {
    id: string
    data?: T
    error: string
    /** El servidor dijo que no existe (404): volver a intentarlo no lo hará aparecer. */
    missing?: boolean
}

/** Lo último que llegó bien para una clave, con su hora. */
interface Last<T> {
    readonly key: string
    readonly data: T
    readonly at: Date
}

interface ResourceOptions {
    /**
     * Al recargar la misma clave se sigue devolviendo lo anterior mientras llega lo nuevo, y si la recarga falla
     * también: en lugar de quedarse sin nada, quien lo muestra puede decir de cuándo es y que no se pudo actualizar.
     */
    readonly keepPrevious?: boolean
}

/** Lo que se ve de un recurso según lo que ha llegado y lo que había antes (solo si se pidió conservarlo). */
function viewOf<T>(settled: Settled<T> | undefined, last: Last<T> | undefined, key: string, keepPrevious: boolean) {
    const failed = settled?.error ?? ''
    const previous = keepPrevious && last?.key === key ? last : undefined

    return {
        data: settled && !failed ? settled.data : previous?.data,
        /** Falló la carga y no hay nada anterior que mostrar. */
        error: previous ? '' : failed,
        loading: !settled && !previous,
        /** Se pide una versión nueva y mientras tanto se ve la anterior. */
        refreshing: !settled && Boolean(previous),
        /** Falló la actualización: se sigue viendo lo anterior. */
        refreshError: previous ? failed : '',
        /** Cuándo llegó lo último que se ha cargado bien para esta clave. */
        updatedAt: last?.key === key ? last.at : undefined,
    }
}

/**
 * Carga un recurso asíncrono y lo recarga cuando cambia `key` o se llama a `reload`.
 * Cancela la petición en curso al desmontar o al cambiar de clave.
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

    // Lo pedido no existe (y no hay nada anterior que mostrar): en lugar de reintentar, se ofrece volver.
    return { ...view, missing: Boolean(view.error) && settled?.missing === true, reload }
}
