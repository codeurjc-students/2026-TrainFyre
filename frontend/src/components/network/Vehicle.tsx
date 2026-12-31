import styles from './Vehicle.module.css'
import { VehicleIcon } from './VehicleIcon'

import type { CSSProperties, ReactNode } from 'react'
import type { LineType } from '../../model'

interface Model {
    /** What it takes, seen from above and looking up. */
    readonly width: number
    readonly length: number
    readonly body: ReactNode
}

/** From above, each type by what tells it apart: how long it is, its joints and its front, the one with the large glass. */
const MODELS: Readonly<Record<LineType, Model>> = {
    // Three long cars with a rounded cab at each end.
    RAIL: {
        width: 24, length: 92, body: (
            <>
                <path className={styles.shell} d="M12 1.5c5.5 0 9 4 9 9.5v70c0 5.5-3.5 9.5-9 9.5S3 86.5 3 81V11c0-5.5 3.5-9.5 9-9.5Z" />
                <path className={styles.color} d="M8 20h8v52H8Z" />
                <path className={styles.glass} d="M6.5 13c0-4 2-7 5.5-7s5.5 3 5.5 7ZM8.5 84h7v2h-7Z" />
                <path className={styles.joint} d="M3 31h18M3 61h18" />
            </>
        ),
    },
    // Three short cars, square and close together.
    METRO: {
        width: 22, length: 74, body: (
            <>
                <path className={styles.shell} d="M6 1.5h10a4 4 0 0 1 4 4v63a4 4 0 0 1-4 4H6a4 4 0 0 1-4-4v-63a4 4 0 0 1 4-4Z" />
                <path className={styles.color} d="M3 13h16v5H3ZM3 56h16v5H3Z" />
                <path className={styles.glass} d="M5.5 5h11v4.5h-11ZM7.5 67h7v2h-7Z" />
                <path className={styles.joint} d="M2 25.5h18M2 48.5h18" />
            </>
        ),
    },
    // Narrow, with many joints to turn in the streets.
    TRAM: {
        width: 18, length: 80, body: (
            <>
                <path className={styles.shell} d="M9 1.5c4 0 6.5 3 6.5 8v61c0 5-2.5 8-6.5 8s-6.5-3-6.5-8v-61c0-5 2.5-8 6.5-8Z" />
                <path className={styles.color} d="M3.5 17h11v8h-11ZM3.5 55h11v8h-11Z" />
                <path className={styles.glass} d="M5 12c0-4 1.5-6 4-6s4 2 4 6ZM6 72h6v2H6Z" />
                <path className={styles.joint} d="M2.5 17h13M2.5 25h13M2.5 40h13M2.5 55h13M2.5 63h13" />
            </>
        ),
    },
    // Short, with one front, its mirrors and the hatches of the roof.
    BUS: {
        width: 26, length: 56, body: (
            <>
                <path className={styles.joint} d="M4 9H1.5V5M22 9h2.5V5" />
                <path className={styles.shell} d="M8 1.5h10a4 4 0 0 1 4 4v46a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3v-46a4 4 0 0 1 4-4Z" />
                <path className={styles.color} d="M5 14h16v28H5Z" />
                <path className={styles.glass} d="M7 4.5h12V10H7ZM9.5 49.5h7v2h-7Z" />
                <path className={styles.hatch} d="M9.5 18.5h7v6h-7ZM9.5 31.5h7v6h-7Z" />
            </>
        ),
    },
    // A hull with its bow and the bridge.
    FERRY: {
        width: 28, length: 66, body: (
            <>
                <path className={styles.shell} d="M14 1.5C21 9 26 18 26 28v32a4 4 0 0 1-4 4H6a4 4 0 0 1-4-4V28C2 18 7 9 14 1.5Z" />
                <path className={styles.color} d="M7 28h14v29H7Z" />
                <path className={styles.glass} d="M8 23c1.5-3 3.5-4 6-4s4.5 1 6 4v4H8Z" />
                <path className={styles.hatch} d="M11 36h6v13h-6Z" />
            </>
        ),
    },
    OTHER: {
        width: 24, length: 44, body: (
            <>
                <path className={styles.shell} d="M12 1.5c5.5 0 10 4.5 10 10v21c0 5.5-4.5 10-10 10s-10-4.5-10-10v-21c0-5.5 4.5-10 10-10Z" />
                <path className={styles.color} d="M6 20h12v14H6Z" />
                <path className={styles.glass} d="m12 6 5 9H7Z" />
            </>
        ),
    },
}

interface VehicleModelProps {
    readonly type: LineType
    /** The color of the line, without `#`. */
    readonly color: string
    /** Which way it looks, in degrees from the north and clockwise. */
    readonly bearing: number
}

/** A vehicle seen from above, with the color of its line. Only a drawing: its stop says the rest in words. */
function VehicleModel({ type, color, bearing }: VehicleModelProps) {
    const { width, length, body } = MODELS[type]
    const style: CSSProperties = { ['--line-color' as string]: `#${color}`, ['--bearing' as string]: `${bearing}deg` }

    return (
        <span className={styles.turned} style={style}>
            <svg className={styles.model} viewBox={`0 0 ${width} ${length}`} width={width} height={length} aria-hidden="true">{body}</svg>
        </span>
    )
}

/**
 * A vehicle on the map: its sign from far and its drawing from near, one fading into the other. If it is not known which
 * way it looks, it is always the sign.
 */
export function Vehicle({ type, color, bearing }: Omit<VehicleModelProps, 'bearing'> & { readonly bearing?: number }) {
    return (
        <>
            <span className={styles.sign}><VehicleIcon type={type} /></span>
            {bearing !== undefined && <VehicleModel type={type} color={color} bearing={bearing} />}
        </>
    )
}
