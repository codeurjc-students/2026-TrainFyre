import type { LineType } from '../../model'

/** The front of each vehicle, as the signs of the stations draw it. */
const FRONTS: Readonly<Record<LineType, string>> = {
    RAIL: 'M8 3h8a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3H8a3 3 0 0 1-3-3V6a3 3 0 0 1 3-3ZM5 11h14M8.5 17 7 21M15.5 17l1.5 4',
    METRO: 'M3.5 20v-8a8.5 8.5 0 0 1 17 0v8M8 9.5h8v7H8ZM10 16.5 8.5 20M14 16.5l1.5 3.5',
    TRAM: 'M9 2.5h6M12 2.5V6M8 6h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2ZM6 12.5h12M8 21.5h8',
    BUS: 'M6 4h12a2 2 0 0 1 2 2v12H4V6a2 2 0 0 1 2-2ZM4 12h16M7.5 18v3M16.5 18v3',
    FERRY: 'M4 13.5h16L17.5 19h-11ZM7 13.5V8h10v5.5M12 8V4M3 22h18',
    OTHER: 'M12 3.5 19 20l-7-3.5L5 20Z',
}

/** What runs on the line, small. It is always beside its name or its place, which say it in words. */
export function VehicleIcon({ type }: { readonly type: LineType }) {
    return (
        <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round">
            <path d={FRONTS[type]} />
        </svg>
    )
}
