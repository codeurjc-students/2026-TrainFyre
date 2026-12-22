interface NavIconProps {
    readonly name: 'network' | 'incidences' | 'statistics' | 'admin'
}

const SHAPES = {
    /** Two stops joined by a route. */
    network: (
        <>
            <circle cx="6" cy="18" r="2.5" />
            <circle cx="18" cy="7" r="2.5" />
            <path d="M6 15.5V11a4 4 0 0 1 4-4h5.5" />
        </>
    ),
    /** A list: what is happening, one row at a time. It does not have the triangle, which is the severity mark. */
    incidences: <path d="M9.5 6.5H20M9.5 12H20M9.5 17.5H20M4 6.5h.01M4 12h.01M4 17.5h.01" />,
    /** Three columns of different heights. */
    statistics: <path d="M6 20v-6M12 20V5M18 20v-9" />,
    /** Sliding controls. */
    admin: (
        <>
            <path d="M4 8h9M17 8h3M4 16h3M11 16h9" />
            <circle cx="15" cy="8" r="2" />
            <circle cx="9" cy="16" r="2" />
        </>
    ),
} as const

/** The icon of a section of the bottom bar: 2.5 stroke and round caps, in the color of the text; the label names it. */
export function NavIcon({ name }: NavIconProps) {
    return (
        <svg
            width="24"
            height="24"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="2.5"
            strokeLinecap="round"
            strokeLinejoin="round"
            aria-hidden="true"
            focusable="false"
        >
            {SHAPES[name]}
        </svg>
    )
}
