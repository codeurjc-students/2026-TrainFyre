import { useEffect, useState } from 'react'

/** The current time in milliseconds, renewed every `intervalMs`: for texts such as «hace 3 min» that have to age by themselves. */
export function useNow(intervalMs: number): number {
    const [now, setNow] = useState(() => Date.now())

    useEffect(() => {
        const timer = setInterval(() => setNow(Date.now()), intervalMs)

        return () => clearInterval(timer)
    }, [intervalMs])

    return now
}
