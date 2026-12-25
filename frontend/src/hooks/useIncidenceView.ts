import { useEffect, useEffectEvent, useLayoutEffect, useRef, useState } from 'react'
import { useSearchParams } from 'react-router'

import { readIncidenceView, writeIncidenceView } from '../model'

import type { IncidenceView } from '../model'

/** How long without typing until the search is written in the address: Safari limits how often it can change. */
export const TYPING_PAUSE_MS = 300

/**
 * Filters, page and view of the list of incidences. They live in the address: on coming back from an incidence, the
 * list is as it was. The text of the search is seen at once, but it is written when the typing stops.
 */
export function useIncidenceView() {
    const [params, setParams] = useSearchParams()
    const written = readIncidenceView(params)
    /** What is typed in the search, until the address says the same. */
    const [typed, setTyped] = useState<string>()
    const view = typed === undefined ? written : withText(written, typed)

    if (typed === written.filters.text) setTyped(undefined)

    // Several changes in a row (choosing a map empties the lines) are chained over the last thing written, not over
    // what was painted.
    const pending = useRef<IncidenceView>(undefined)

    useLayoutEffect(() => {
        pending.current = undefined
    }, [params])

    /** Changes the list and returns how it is left; unless the change says otherwise, it goes back to the start. */
    function show(changes: (current: IncidenceView) => Partial<IncidenceView>): IncidenceView {
        const current = pending.current ?? view
        const next = { ...current, page: 0, ...changes(current) }

        pending.current = next
        setTyped(next.filters.text)
        // The history entry is replaced: «back» leads to the previous page, it does not undo a filter.
        setParams(writeIncidenceView(next), { replace: true })

        return next
    }

    function type(text: string) {
        if (pending.current) pending.current = withText(pending.current, text)
        setTyped(text)
    }

    /** Writes what is still being typed, without waiting for the pause. */
    function settle() {
        if (typed !== undefined) show(current => withText(current, typed))
    }

    const onPause = useEffectEvent(settle)

    useEffect(() => {
        if (typed === undefined) return

        const timer = setTimeout(() => onPause(), TYPING_PAUSE_MS)

        return () => clearTimeout(timer)
    }, [typed])

    return { view, show, type, settle }
}

function withText(view: IncidenceView, text: string): IncidenceView {
    return { ...view, page: 0, filters: { ...view.filters, text } }
}
