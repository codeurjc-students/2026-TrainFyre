import { useCallback, useEffect, useRef, useState } from 'react'

import { loadIncidencePage } from '../api'
import { EMPTY_STREAM, appendIncidencePage, messageOf } from '../model'

import type { IncidenceStream } from '../model'

interface StreamState {
    readonly stream: IncidenceStream
    readonly error: string
    /** Lo que se veía antes de actualizar: se sigue mostrando hasta que llega la primera página nueva, o si esta falla. */
    readonly previous?: IncidenceStream
    /** Cuándo llegó la primera página de lo que se muestra. */
    readonly updatedAt?: Date
}

const INITIAL: StreamState = { stream: EMPTY_STREAM, error: '' }

/**
 * El listado de incidencias, que llega por páginas: la primera se puede mostrar enseguida y el resto
 * sigue en segundo plano. Si falla una página posterior, lo descargado se conserva y se puede reanudar.
 */
export function useIncidences() {
    const [state, setState] = useState<StreamState>(INITIAL)
    const [attempt, setAttempt] = useState(0)
    // Lo descargado hasta ahora, para reanudar sin volver a pedirlo.
    const progress = useRef<IncidenceStream>(EMPTY_STREAM)

    useEffect(() => {
        const controller = new AbortController()

        async function pull(): Promise<void> {
            if (progress.current.complete) return

            const page = await loadIncidencePage(progress.current.nextPage, controller.signal)

            progress.current = appendIncidencePage(progress.current, page)
            if (!controller.signal.aborted) {
                setState(state => ({
                    stream: progress.current,
                    error: '',
                    updatedAt: progress.current.nextPage === 1 ? new Date() : state.updatedAt,
                }))
            }

            await pull()
        }

        async function run() {
            try {
                await pull()
            } catch (reason) {
                if (!controller.signal.aborted) setState(state => ({ ...state, stream: progress.current, error: messageOf(reason) }))
            }
        }

        void run()

        return () => controller.abort()
    }, [attempt])

    /** Vuelve a empezar desde la primera página, sin quitar de la vista lo que ya había hasta que llegue lo nuevo. */
    const reload = useCallback(() => {
        progress.current = EMPTY_STREAM
        setState(state => ({
            stream: EMPTY_STREAM,
            error: '',
            previous: state.stream.nextPage > 0 ? state.stream : state.previous,
            updatedAt: state.updatedAt,
        }))
        setAttempt(value => value + 1)
    }, [])

    /** Sigue desde la página que falló, conservando lo ya descargado. */
    const resume = useCallback(() => {
        setState(previous => ({ ...previous, error: '' }))
        setAttempt(value => value + 1)
    }, [])

    const { stream, error, previous, updatedAt } = state
    const started = stream.nextPage > 0
    const shown = started ? stream : (previous ?? stream)

    return {
        rows: shown.rows,
        total: shown.total,
        /** Todavía no ha llegado ni la primera página, ni hay nada anterior que mostrar. */
        loading: !started && !error && !previous,
        /** Siguen llegando páginas. */
        loadingMore: started && !stream.complete && !error,
        /** Falló la primera página y no hay nada que mostrar. */
        error: started || previous ? '' : error,
        /** Falló una página posterior: se muestra lo que hay. */
        partialError: started ? error : '',
        /** Se pide una versión nueva y mientras tanto se ve la anterior. */
        refreshing: !started && Boolean(previous) && !error,
        /** Falló la actualización: se sigue viendo lo anterior. */
        refreshError: !started && previous ? error : '',
        updatedAt,
        reload,
        resume,
    }
}
