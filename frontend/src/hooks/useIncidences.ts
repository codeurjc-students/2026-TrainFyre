import { useCallback, useEffect, useRef, useState } from 'react'

import { loadIncidencePage } from '../api'
import { EMPTY_STREAM, appendIncidencePage, messageOf } from '../model'

import type { IncidenceStream } from '../model'

interface StreamState {
    readonly stream: IncidenceStream
    readonly error: string
    /** What was seen before refreshing: it is still shown until the first new page arrives, or if it fails. */
    readonly previous?: IncidenceStream
    /** When the first page of what is shown arrived. */
    readonly updatedAt?: Date
}

const INITIAL: StreamState = { stream: EMPTY_STREAM, error: '' }

/**
 * The list of incidences, which arrives by pages: the first one can be shown at once and the rest goes on in the
 * background. If a later page fails, what was downloaded is kept and it can be resumed.
 */
export function useIncidences() {
    const [state, setState] = useState<StreamState>(INITIAL)
    const [attempt, setAttempt] = useState(0)
    // What has been downloaded so far, to resume without requesting it again.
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

    /** Starts again from the first page, without removing from view what was there until the new data arrives. */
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

    /** Goes on from the page that failed, keeping what was already downloaded. */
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
        /** Not even the first page has arrived yet, and there is nothing earlier to show. */
        loading: !started && !error && !previous,
        /** Pages keep arriving. */
        loadingMore: started && !stream.complete && !error,
        /** The first page failed and there is nothing to show. */
        error: started || previous ? '' : error,
        /** A later page failed: what there is is shown. */
        partialError: started ? error : '',
        /** A new version is being requested and meanwhile the previous one is seen. */
        refreshing: !started && Boolean(previous) && !error,
        /** The refresh failed: the previous data is still seen. */
        refreshError: !started && previous ? error : '',
        updatedAt,
        reload,
        resume,
    }
}
