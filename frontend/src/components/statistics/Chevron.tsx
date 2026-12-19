interface ChevronProps {
    readonly direction: 'left' | 'right' | 'up' | 'down'
    /** Gira media vuelta, con transición: para lo que se abre y se cierra. */
    readonly turned?: boolean
}

const PATHS = {
    left: 'M12.5 4.5 7 10l5.5 5.5',
    right: 'M7.5 4.5 13 10l-5.5 5.5',
    up: 'M4.5 12.5 10 7l5.5 5.5',
    // Hacia abajo, medio punto más arriba que el centro geométrico, como hacia arriba: las dos miden lo mismo al ojo.
    down: 'M4.5 7 10 12.5l5.5-5.5',
} as const

/** Una flecha dibujada, del mismo trazo y grosor en toda la página; es decorativa: el botón que la lleva ya se nombra. */
export function Chevron({ direction, turned = false }: ChevronProps) {
    return (
        <svg
            width="20"
            height="20"
            viewBox="0 0 20 20"
            fill="none"
            stroke="currentColor"
            strokeWidth="2.5"
            strokeLinecap="round"
            strokeLinejoin="round"
            aria-hidden="true"
            focusable="false"
            style={{ transform: turned ? 'rotate(180deg)' : undefined, transition: 'transform var(--duration-base) var(--ease-out)' }}
        >
            <path d={PATHS[direction]} />
        </svg>
    )
}
