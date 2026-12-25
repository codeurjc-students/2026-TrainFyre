import { useState } from 'react'

/**
 * The same object while its `key` is the same. A refresh brings new objects even if nothing has changed; with this,
 * what is costly to draw (the map) is only drawn again when there is something new to say.
 */
export function useSteady<T>(value: T, key: string | undefined): T {
    const [steady, setSteady] = useState({ value, key })

    if (steady.key === key) return steady.value

    setSteady({ value, key })

    return value
}
