import { useId } from 'react'

import { DIAGRAM_WIDTH, layoutLanes, severityLabels, terminals } from '../../model'
import { SeverityMark } from './SeverityMark'
import styles from './NetworkDiagram.module.css'

import type { CSSProperties } from 'react'
import type { Lane, LineStatus, Severity } from '../../model'

interface NetworkDiagramProps {
    readonly name: string
    readonly statuses: LineStatus[]
    /** Líneas del usuario. Vacío: todas se dibujan con el mismo énfasis. */
    readonly mine: ReadonlySet<number>
}

const STROKE_STRONG = 14
const STROKE_FAINT = 6
const CASING = 30
const MARK_SIZE = 30
const LABEL_MAX = 28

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

function labelOf(status: LineStatus): string {
    const ends = terminals(status.line.longName)
    const label = ends ? `${ends[0]} – ${ends[1]}` : status.line.longName

    return label.length > LABEL_MAX ? `${label.slice(0, LABEL_MAX - 1)}…` : label
}

function toneStyle(severity: Severity): CSSProperties {
    const tone = TONES[severity]

    return {
        color: `var(--sev-${tone}-fg)`,
        ['--mark-ink' as string]: `var(--sev-${tone}-bg)`,
    }
}

interface LaneViewProps {
    readonly status: LineStatus
    readonly lane: Lane
    readonly strong: boolean
    /** Posición de la línea: escalona la animación de entrada. */
    readonly index: number
}

function LaneView({ status, lane, strong, index }: LaneViewProps) {
    const { line, severity } = status
    const tone = severity ? TONES[severity] : undefined

    return (
        <g>
            <title>{`${line.shortName}: ${line.longName}`}</title>

            {severity && (
                <path
                    className={styles.casing}
                    d={`M${lane.mark.x - 90} ${lane.mark.y}H${lane.mark.x + 90}`}
                    stroke={`var(--sev-${tone}-bg)`}
                    strokeWidth={CASING}
                />
            )}

            <path
                d={pathOf(lane)}
                pathLength="1"
                style={{ ['--i' as string]: index }}
                className={styles.track}
                stroke={strong ? `#${line.color}` : 'var(--line-strong)'}
                strokeWidth={strong ? STROKE_STRONG : STROKE_FAINT}
                opacity={strong ? 1 : 0.7}
            />

            <rect
                className={styles.plate}
                x={lane.plate.x - 6}
                y={lane.plate.y - 20}
                width="66"
                height="40"
                rx="10"
                fill={`#${line.color}`}
            />
            <text
                className={styles.code}
                x={lane.plate.x + 27}
                y={lane.plate.y + 8}
                textAnchor="middle"
                fill={`#${line.textColor}`}
            >
                {line.shortName}
            </text>

            <text className={strong ? styles.label : styles.labelFaint} x={lane.label.x} y={lane.label.y + 6}>
                {labelOf(status)}
            </text>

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
 * Esquema de líneas: las del usuario en grueso y con su color, el resto atenuado.
 * Es un complemento visual: el veredicto de cada línea está también escrito en su panel.
 */
export function NetworkDiagram({ name, statuses, mine }: NetworkDiagramProps) {
    const id = useId()
    const layout = layoutLanes(statuses.length)
    const affected = statuses.filter(status => status.severity)
    const emphasizeAll = mine.size === 0
    const worst = affected.length
        ? ` Con incidencia: ${affected.map(status => `${status.line.shortName} (${severityLabels[status.severity!].toLowerCase()})`).join(', ')}.`
        : ' Ninguna línea tiene incidencias vigentes.'

    return (
        <div className={styles.scroll} tabIndex={0} role="region" aria-label={`Esquema de ${name}`}>
            <svg
                className={styles.svg}
                viewBox={`0 0 ${DIAGRAM_WIDTH} ${layout.height}`}
                role="img"
                aria-labelledby={`${id}-title`}
                fill="none"
                strokeLinecap="round"
                strokeLinejoin="round"
            >
                <title id={`${id}-title`}>{`Esquema de ${statuses.length} líneas de ${name}.${worst}`}</title>
                {statuses.map((status, index) => (
                    <LaneView
                        key={status.line.id}
                        status={status}
                        lane={layout.lanes[index]}
                        strong={emphasizeAll || mine.has(status.line.id)}
                        index={index}
                    />
                ))}
            </svg>
        </div>
    )
}
