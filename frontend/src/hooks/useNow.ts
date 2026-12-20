import { useEffect, useState } from 'react'

/** La hora actual en milisegundos, que se renueva cada `intervalMs`: para textos como «hace 3 min» que han de envejecer solos. */
export function useNow(intervalMs: number): number {
    const [now, setNow] = useState(() => Date.now())

    useEffect(() => {
        const timer = setInterval(() => setNow(Date.now()), intervalMs)

        return () => clearInterval(timer)
    }, [intervalMs])

    return now
}
