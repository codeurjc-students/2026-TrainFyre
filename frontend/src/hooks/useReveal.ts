import { useRef } from 'react'

/**
 * Lleva la vista a un elemento cuando una acción lo ha cambiado y ha quedado por encima de lo que se ve.
 * `request` se llama al actuar; `attach` es la referencia del elemento: cuando aparece con la petición
 * pendiente, y solo si está fuera de pantalla por arriba, se desplaza hasta él.
 */
export function useReveal() {
    const wanted = useRef(false)

    return {
        request: () => { wanted.current = true },
        attach: (element: HTMLElement | null) => {
            if (!element || !wanted.current) return

            wanted.current = false

            if (element.getBoundingClientRect().top < 0) element.scrollIntoView?.({ block: 'start' })
        },
    }
}
