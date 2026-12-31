import { useState } from 'react'

/**
 * The last value of a key while its next one arrives (`undefined`): what is seen stays in place, with what the rider
 * had opened or chosen, instead of going through a skeleton. The value has to be the same object between renders.
 */
export function useLast<T>(key: string, value: T | undefined): T | undefined {
    const [last, setLast] = useState({ key, value })

    if (value !== undefined && (last.key !== key || last.value !== value)) setLast({ key, value })
    if (value !== undefined) return value

    return last.key === key ? last.value : undefined
}
