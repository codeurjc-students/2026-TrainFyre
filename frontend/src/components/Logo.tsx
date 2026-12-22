interface LogoMarkProps {
    readonly size?: number
}

/**
 * TrainFyre mark: the front of a train (windshield, headlights and rails) with a flame that comes out of the roof.
 * Drawn by hand; the flame is the brand color.
 */
export function LogoMark({ size = 44 }: LogoMarkProps) {
    return (
        <svg
            width={size}
            height={size}
            viewBox="0 0 64 64"
            fill="none"
            aria-hidden="true"
            focusable="false"
        >
            <path
                d="M32 1C32 9 42 12 42 21A10 10 0 0 1 22 21C22 15 26 14 26 8C29 10 30 12 30 15C34 11 32 6 32 1Z"
                fill="#f26b21"
            />
            <rect x="12" y="19" width="40" height="34" rx="13" style={{ fill: 'var(--signal)' }} />
            <rect x="18" y="25" width="28" height="13" rx="5" fill="#fff" />
            <path d="M32 25v13" strokeWidth="2" style={{ stroke: 'var(--signal)' }} />
            <circle cx="21" cy="46" r="3.2" fill="#ffd400" />
            <circle cx="43" cy="46" r="3.2" fill="#ffd400" />
            <path d="M16 54 10 63M48 54l6 9" strokeWidth="3.5" strokeLinecap="round" style={{ stroke: 'var(--ink)' }} />
        </svg>
    )
}
