import { stampPeriod } from '../../model'
import styles from './Stamp.module.css'

import type { Granularity } from '../../model'

interface StampProps {
    readonly score: number
    /** What the score is of. */
    readonly name: string
    readonly granularity: Granularity
    readonly periodStart: string
}

/** What fits around it: a longer name could not be read. */
const MAX_LETTERS = 32
const LARGEST_LETTER = 17
/** The length of the arc of the name, in letters of size one. */
const ARC = 410

/** The score as the date stamp of an old station. Only drawn: its title and its figures already say the same. */
export function Stamp({ score, name, granularity, periodStart }: StampProps) {
    const around = name.length > MAX_LETTERS ? 'TrainFyre' : name

    return (
        <svg className={styles.stamp} viewBox="0 0 200 200" aria-hidden="true">
            <defs>
                <path id="stamp-top" d="M34.2 138a76 76 0 1 1 131.6 0" />
                <path id="stamp-bottom" d="M14 100a86 86 0 0 0 172 0" />
            </defs>
            <circle className={styles.ring} cx="100" cy="100" r="96" strokeWidth="5" />
            <circle className={styles.ring} cx="100" cy="100" r="66" strokeWidth="2.5" />
            <text fontSize={Math.min(LARGEST_LETTER, ARC / around.length)} letterSpacing="1">
                <textPath href="#stamp-top" startOffset="50%">{around.toUpperCase()}</textPath>
            </text>
            <text fontSize="16" letterSpacing="2.5">
                <textPath href="#stamp-bottom" startOffset="50%">FIABILIDAD</textPath>
            </text>
            <text x="100" y="113" fontSize="64">{score}</text>
            <text x="100" y="138" fontSize="14">{stampPeriod(granularity, periodStart)}</text>
        </svg>
    )
}
