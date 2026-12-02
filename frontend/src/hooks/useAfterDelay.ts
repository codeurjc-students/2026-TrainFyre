import { useEffect, useState } from 'react'

/** Lo que tarda una carga en parecer lenta: antes de esto, un esqueleto solo parpadearía. */
export const SKELETON_DELAY_MS = 200

/**
 * Pasa a `true` cuando el componente que lo usa lleva `delay` ms montado. Se usa en los indicadores de
 * carga, que se montan al empezar a cargar y se desmontan al terminar: así solo se ven si la carga tarda.
 */
export function useAfterDelay(delay = SKELETON_DELAY_MS): boolean {
    const [elapsed, setElapsed] = useState(false)

    useEffect(() => {
        const timer = setTimeout(() => setElapsed(true), delay)

        return () => clearTimeout(timer)
    }, [delay])

    return elapsed
}
