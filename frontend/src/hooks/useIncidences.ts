import { useCallback, useEffect, useRef, useState } from 'react'

import { loadIncidencePage } from '../api'
import { EMPTY_STREAM, appendIncidencePage, messageOf } from '../model'

import type { IncidenceStream } from '../model'

interface StreamState {
    readonly stream: IncidenceStream
    readonly error: string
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
            if (!controller.signal.aborted) setState({ stream: progress.current, error: '' })

            await pull()
        }

        async function run() {
            try {
                await pull()
            } catch (reason) {
                if (!controller.signal.aborted) setState({ stream: progress.current, error: messageOf(reason) })
            }
        }

        void run()

        return () => controller.abort()
    }, [attempt])

    /** Vuelve a empezar desde la primera página. */
    const reload = useCallback(() => {
        progress.current = EMPTY_STREAM
        setState(INITIAL)
        setAttempt(value => value + 1)
    }, [])

    /** Sigue desde la página que falló, conservando lo ya descargado. */
    const resume = useCallback(() => {
        setState(previous => ({ ...previous, error: '' }))
        setAttempt(value => value + 1)
    }, [])

    const { stream, error } = state
    const started = stream.nextPage > 0

    return {
        rows: stream.rows,
        total: stream.total,
        /** Todavía no ha llegado ni la primera página. */
        loading: !started && !error,
        /** Siguen llegando páginas. */
        loadingMore: started && !stream.complete && !error,
        /** Falló la primera página: no hay nada que mostrar. */
        error: started ? '' : error,
        /** Falló una página posterior: se muestra lo que hay. */
        partialError: started ? error : '',
        reload,
        resume,
    }
}
