import { useId, useState } from 'react'

import { DIAGRAM_WIDTH, PLATE_HEIGHT, PLATE_WIDTH, layoutLanes, severityLabels } from '../../model'
import { SeverityMark } from './SeverityMark'
import { classNames } from '../../styles/classNames'
import styles from './NetworkDiagram.module.css'

import type { CSSProperties } from 'react'
import type { Lane, LineStatus, Point, Severity } from '../../model'

interface NetworkDiagramProps {
    readonly name: string
    readonly statuses: LineStatus[]
    /** Lines of the user. Empty: all of them are drawn with the same emphasis. */
    readonly mine: ReadonlySet<number>
    /** The status of the lines is not known yet: tracks and plates in gray, without claiming anything. */
    readonly neutral?: boolean
}

const STROKE_STRONG = 14
const STROKE_FAINT = 6
const CASING = 34
const MARK_SIZE = 34

const TONES: Record<Severity, string> = {
    CRITICAL: 'critical',
    HIGH: 'high',
    MODERATE: 'moderate',
    LOW: 'low',
    INFORMATIONAL: 'informational',
}

function pathOf(lane: Lane): string {
    return lane.points.map((point, index) => `${index === 0 ? 'M' : 'L'}${point.x} ${point.y}`).join(' ')
}

function toneStyle(severity: Severity): CSSProperties {
    const tone = TONES[severity]

    return {
        color: `var(--sev-${tone}-fg)`,
        ['--mark-ink' as string]: `var(--sev-${tone}-bg)`,
    }
}

/** What the diagram says of the lines with incidences, or that it is not known yet. */
function summaryOf(neutral: boolean, affected: LineStatus[]): string {
    if (neutral) return ' Todavía se está cargando el estado de las líneas.'
    if (!affected.length) return ' Ninguna línea tiene incidencias vigentes.'

    const names = affected.map(status => status.line.shortName + ' (' + severityLabels[status.severity!].toLowerCase() + ')')

    return ` Con incidencia: ${names.join(', ')}.`
}

interface PlateProps {
    readonly at: Point
    readonly status: LineStatus
    readonly neutral: boolean
}

/** Plate with the code of the line; it is repeated at both ends of the track. */
function Plate({ at, status, neutral }: PlateProps) {
    const { line } = status

    return (
        <g>
            <rect
                className={styles.plate}
                x={at.x - PLATE_WIDTH / 2}
                y={at.y - PLATE_HEIGHT / 2}
                width={PLATE_WIDTH}
                height={PLATE_HEIGHT}
                rx="11"
                fill={neutral ? 'var(--line-strong)' : `#${line.color}`}
            />
            <text className={styles.code} x={at.x} y={at.y + 9} textAnchor="middle" fill={neutral ? 'var(--ink)' : `#${line.textColor}`}>
                {line.shortName}
            </text>
        </g>
    )
}

interface LaneViewProps {
    readonly status: LineStatus
    readonly lane: Lane
    readonly strong: boolean
    /** Position of the line: it staggers the entrance animation. */
    readonly index: number
    readonly neutral: boolean
}

function LaneView({ status, lane, strong, index, neutral }: LaneViewProps) {
    const { line } = status
    const severity = neutral ? undefined : status.severity
    const tone = severity ? TONES[severity] : undefined

    return (
        <g>
            <title>{`${line.shortName}: ${line.longName}`}</title>

            {severity && (
                <path
                    className={styles.casing}
                    d={pathOf(lane)}
                    stroke={`var(--sev-${tone}-bg)`}
                    strokeWidth={CASING}
                />
            )}

            <path
                d={pathOf(lane)}
                pathLength="1"
                style={{ ['--i' as string]: index }}
                className={styles.track}
                stroke={strong && !neutral ? `#${line.color}` : 'var(--line-strong)'}
                strokeWidth={strong || neutral ? STROKE_STRONG : STROKE_FAINT}
                opacity={strong || neutral ? 1 : 0.7}
            />

            <Plate at={lane.plate} status={status} neutral={neutral} />
            <Plate at={lane.endPlate} status={status} neutral={neutral} />

            {severity && (
                <g
                    transform={`translate(${lane.mark.x - MARK_SIZE / 2} ${lane.mark.y - MARK_SIZE / 2})`}
                    style={toneStyle(severity)}
                >
                    <g className={styles.mark}>
                        <circle
                            className={styles.disc}
                            cx={MARK_SIZE / 2}
                            cy={MARK_SIZE / 2}
                            r={MARK_SIZE / 2 + 5}
                            fill={`var(--sev-${tone}-bg)`}
                        />
                        <SeverityMark kind={severity} size={MARK_SIZE} />
                    </g>
                </g>
            )}
        </g>
    )
}

/**
 * Line diagram: the ones of the user are thick and in their color, the rest dimmed. It is a visual complement: the
 * verdict of each line is also written in its panel.
 */
export function NetworkDiagram({ name, statuses, mine, neutral = false }: NetworkDiagramProps) {
    const id = useId()
    // If the diagram was born gray and the status arrives later, the marks appear without waiting for the drawing.
    const [startedNeutral] = useState(neutral)
    const late = startedNeutral && !neutral
    const layout = layoutLanes(statuses.length)
    const affected = neutral ? [] : statuses.filter(status => status.severity)
    const emphasizeAll = mine.size === 0
    const worst = summaryOf(neutral, affected)
    const count = statuses.length === 1 ? '1 línea' : `${statuses.length} líneas`

    return (
        <figure className={styles.frame} aria-label={`Esquema de ${name}`}>
            <svg
                className={classNames(styles.svg, late && styles.late)}
                style={{ ['--lines' as string]: statuses.length }}
                viewBox={`0 0 ${DIAGRAM_WIDTH} ${layout.height}`}
                role="img"
                aria-labelledby={`${id}-title`}
                fill="none"
                strokeLinecap="round"
                strokeLinejoin="round"
            >
                <title id={`${id}-title`}>{`Esquema de ${count} de ${name}.${worst}`}</title>
                {statuses.map((status, index) => (
                    <LaneView
                        key={status.line.id}
                        status={status}
                        lane={layout.lanes[index]}
                        strong={emphasizeAll || mine.has(status.line.id)}
                        index={index}
                        neutral={neutral}
                    />
                ))}
            </svg>
        </figure>
    )
}
