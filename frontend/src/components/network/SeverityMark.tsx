import type { Severity } from '../../model'

/** One mark per severity. The shape, not only the color, says how serious it is. */
export type MarkKind = Severity | 'OK'

interface SeverityMarkProps {
    readonly kind: MarkKind
    readonly size?: number
}

const TRIANGLE = 'M12 2.5 22.5 21H1.5Z'
const OCTAGON = 'M8 2h8l6 6v8l-6 6H8l-6-6V8Z'

function Glyph({ kind }: { readonly kind: MarkKind }) {
    switch (kind) {
        case 'OK':
            return (
                <>
                    <circle cx="12" cy="12" r="10" fill="none" stroke="currentColor" strokeWidth="2.5" />
                    <path d="m7 12.5 3.4 3.4L17 9" fill="none" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" strokeLinejoin="round" />
                </>
            )
        case 'INFORMATIONAL':
            return (
                <>
                    <circle cx="12" cy="12" r="10" fill="currentColor" />
                    <path d="M12 11v6M12 7.2v.2" stroke="var(--mark-ink)" strokeWidth="2.6" strokeLinecap="round" />
                </>
            )
        case 'LOW':
            return (
                <>
                    <path d={TRIANGLE} fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinejoin="round" />
                    <path d="M12 9.5v5M12 17.6v.2" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" />
                </>
            )
        case 'MODERATE':
            return (
                <>
                    <path d={TRIANGLE} fill="currentColor" stroke="currentColor" strokeWidth="1.5" strokeLinejoin="round" />
                    <path d="M12 9.5v5M12 17.6v.2" stroke="var(--mark-ink)" strokeWidth="2.4" strokeLinecap="round" />
                </>
            )
        case 'HIGH':
            return (
                <>
                    <path d={TRIANGLE} fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinejoin="round" />
                    <path d="M12 7.2 18.7 19H5.3Z" fill="currentColor" stroke="currentColor" strokeWidth="1.4" strokeLinejoin="round" />
                    <path d="M12 10.6v3.6M12 16.4v.2" stroke="var(--mark-ink)" strokeWidth="2" strokeLinecap="round" />
                </>
            )
        case 'CRITICAL':
            return (
                <>
                    <path d={OCTAGON} fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinejoin="round" />
                    <path d="M8.9 5h6.2l3.9 3.9v6.2L15.1 19H8.9L5 15.1V8.9Z" fill="currentColor" />
                    <path d="m9.4 9.4 5.2 5.2m0-5.2-5.2 5.2" stroke="var(--mark-ink)" strokeWidth="2.4" strokeLinecap="round" />
                </>
            )
    }
}

export function SeverityMark({ kind, size = 28 }: SeverityMarkProps) {
    return (
        <svg
            width={size}
            height={size}
            viewBox="0 0 24 24"
            aria-hidden="true"
            focusable="false"
            style={{ flex: 'none' }}
        >
            <Glyph kind={kind} />
        </svg>
    )
}
