import { useEffect, useLayoutEffect, useRef } from 'react'

/** Cuánto se espera, como mucho, a que la página crezca lo bastante para volver al punto guardado. */
export const RESTORE_TIMEOUT_MS = 3000

/** Posición vertical de cada entrada del historial, por su clave. Vive lo que la pestaña. */
const positions = new Map<string, number>()

/** Gestos con los que la persona toma el control: si aparecen, deja de buscarse el punto guardado. */
const TAKEOVER = ['wheel', 'touchstart', 'keydown', 'pointerdown'] as const

function reachable(target: number): boolean {
    return document.documentElement.scrollHeight - globalThis.innerHeight >= target
}

/**
 * Espera a que la página mida lo bastante (los datos llegan después de pintar) y vuelve al punto guardado.
 * Se rinde si pasa el tiempo o si la persona empieza a moverse por su cuenta. Devuelve cómo cancelarlo.
 */
function restore(target: number): () => void {
    let observer: ResizeObserver | undefined

    function stop() {
        observer?.disconnect()
        clearTimeout(timer)
        for (const type of TAKEOVER) globalThis.removeEventListener(type, stop)
    }

    function attempt() {
        if (!reachable(target)) return
        globalThis.scrollTo({ top: target })
        stop()
    }

    const timer = setTimeout(stop, RESTORE_TIMEOUT_MS)

    for (const type of TAKEOVER) globalThis.addEventListener(type, stop, { passive: true })
    if (typeof ResizeObserver !== 'undefined') {
        observer = new ResizeObserver(attempt)
        observer.observe(document.body)
    }
    attempt()

    return stop
}

/**
 * Al ir a otra página se empieza arriba; al volver atrás (o adelante) se recupera el punto en que se dejó,
 * como en una web de toda la vida. `key` identifica la entrada del historial; `back` dice si se llega por él.
 */
export function useScrollMemory(path: string, key: string, back: boolean) {
    const current = useRef(key)
    const arrival = useRef(back)

    // Antes de pintar: el desplazamiento que provoca la página nueva ya cuenta para su propia entrada.
    useLayoutEffect(() => {
        current.current = key
        arrival.current = back
    }, [key, back])

    useEffect(() => {
        if ('scrollRestoration' in history) history.scrollRestoration = 'manual'

        const save = () => positions.set(current.current, globalThis.scrollY)

        globalThis.addEventListener('scroll', save, { passive: true })

        return () => globalThis.removeEventListener('scroll', save)
    }, [])

    useEffect(() => {
        const saved = arrival.current ? positions.get(current.current) : undefined

        if (!saved) {
            globalThis.scrollTo({ top: 0 })
            return
        }

        return restore(saved)
        // Solo al cambiar de página: los filtros que se guardan en la dirección no mueven la vista.
    }, [path])
}
