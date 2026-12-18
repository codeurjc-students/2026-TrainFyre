import { useEffect, useState } from 'react'

/** Cuánto hay que haber bajado desde arriba para empezar a esconder, en píxeles. */
const TOP_ZONE = 80
/** Cuánto ha de moverse el scroll desde el último gesto para contar como uno nuevo y no como un temblor. */
const GESTURE = 8
const BOTTOM_ZONE = 4

/**
 * Si algo fijo (la barra inferior del móvil) ha de esconderse: se esconde al bajar y reaparece en cuanto se sube, y se
 * ve siempre arriba del todo y al final de la página. Quien lo usa ha de dejarlo visible mientras tenga el foco.
 */
export function useScrollHidden(): boolean {
    const [hidden, setHidden] = useState(false)

    useEffect(() => {
        let last = globalThis.scrollY

        function onScroll() {
            const y = globalThis.scrollY
            const atBottom = globalThis.innerHeight + y >= document.documentElement.scrollHeight - BOTTOM_ZONE

            if (y < TOP_ZONE || atBottom) {
                setHidden(false)
                last = y
            } else if (Math.abs(y - last) > GESTURE) {
                // La referencia solo avanza con cada gesto: un desplazamiento lento se va acumulando hasta contar.
                setHidden(y > last)
                last = y
            }
        }

        globalThis.addEventListener('scroll', onScroll, { passive: true })

        return () => globalThis.removeEventListener('scroll', onScroll)
    }, [])

    return hidden
}
