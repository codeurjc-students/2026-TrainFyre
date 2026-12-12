import { useLayoutEffect, useState } from 'react'

const NONE = { top: 0, right: 0, bottom: 0, left: 0 }

/**
 * Cuánto tapa por la derecha un panel que flota sobre el mapa, medido en píxeles reales (lo que hay entre su borde
 * izquierdo y el de la ventana). Se vuelve a medir cuando el panel cambia de tamaño o la ventana se redimensiona.
 * Con `enabled` en falso, o sin el elemento, no tapa nada.
 */
export function useRightInset(elementId: string, enabled: boolean) {
    const [inset, setInset] = useState(NONE)

    useLayoutEffect(() => {
        const element = enabled ? document.getElementById(elementId) : null

        if (!element) return

        const measure = () => {
            const right = Math.max(0, Math.round(globalThis.innerWidth - element.getBoundingClientRect().left))

            setInset(current => (current.right === right ? current : { ...NONE, right }))
        }
        const observer = typeof ResizeObserver === 'undefined' ? undefined : new ResizeObserver(measure)

        measure()
        observer?.observe(element)
        globalThis.addEventListener('resize', measure)

        return () => {
            observer?.disconnect()
            globalThis.removeEventListener('resize', measure)
        }
    }, [elementId, enabled])

    return enabled ? inset : NONE
}
