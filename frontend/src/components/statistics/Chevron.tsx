interface ChevronProps {
    readonly direction: 'left' | 'right' | 'up' | 'down'
    /** Turns half a turn, with a transition: for what opens and closes. */
    readonly turned?: boolean
}

const PATHS = {
    left: 'M12.5 4.5 7 10l5.5 5.5',
    right: 'M7.5 4.5 13 10l-5.5 5.5',
    up: 'M4.5 12.5 10 7l5.5 5.5',
    // Downwards, half a point above the geometric center, as upwards: both look the same size to the eye.
    down: 'M4.5 7 10 12.5l5.5-5.5',
} as const

/** A drawn arrow, with the same stroke and weight in the whole page; it is decorative: the button that holds it already has a name. */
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
