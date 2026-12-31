import { useEffect, useLayoutEffect, useRef } from 'react'

import { pageTitle, routeName } from '../model'

import type { NetworkLine } from '../model'

const focusOn = (id: string) => document.getElementById(id)?.focus({ preventScroll: true })

interface Places {
    /** The title of the line, once it is open. */
    readonly lineTitle: string
    /** The title of the page, where one ends if what opened the line is no longer there (a plate of the map). */
    readonly pageTitle: string
    /** The panel that scrolls on wide screens. */
    readonly panel: string
}

/**
 * Opening a line is like going to another page: one starts at its top, with its name in the tab and announced; closing
 * it, also with the button of the browser, goes back to what opened it. `key` is the line of the address: arriving with
 * a shared link moves nothing.
 */
export function useLineArrival(key: string | undefined, line: NetworkLine | undefined, places: Places) {
    const shown = useRef(key)
    const opener = useRef<Element | null>(null)
    const { lineTitle, pageTitle: heading, panel } = places

    // Before the browser takes the focus away from the list, which is now hidden.
    useLayoutEffect(() => {
        if (shown.current === key) return

        if (key) {
            if (!shown.current) opener.current = document.activeElement
            globalThis.scrollTo({ top: 0 })
            document.getElementById(panel)?.scrollTo?.({ top: 0 })
            focusOn(lineTitle)
        } else if (opener.current instanceof HTMLElement && opener.current !== document.body && opener.current.isConnected) {
            opener.current.focus()
        } else {
            focusOn(heading)
        }

        shown.current = key
    }, [key, lineTitle, heading, panel])

    const title = line && `Línea ${line.shortName}: ${routeName(line.longName)}`

    useEffect(() => {
        if (!title) return

        document.title = `${title} · TrainFyre`

        return () => { document.title = `${pageTitle('/')} · TrainFyre` }
    }, [title])
}
