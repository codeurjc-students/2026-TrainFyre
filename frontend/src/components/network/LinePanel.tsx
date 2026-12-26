import { displayName, routeName, severityLabels, timingLabel } from '../../model'
import { IncidenceLink } from '../IncidenceLink'
import { MoreIncidences } from './MoreIncidences'
import { SeverityMark } from './SeverityMark'
import { classNames } from '../../styles/classNames'
import styles from './LinePanel.module.css'

import type { LineStatus } from '../../model'

interface LinePanelProps {
    readonly status: LineStatus
    /** Single-row version, for the lines without incidences. */
    readonly compact?: boolean
    /** The line being looked at on the map. */
    readonly selected?: boolean
    /** If given and the line has geometry, the panel offers to show it on the map. */
    readonly onLocate?: (lineIds: readonly number[]) => void
}

interface LocateProps {
    readonly line: LineStatus['line']
    readonly onLocate?: (lineIds: readonly number[]) => void
    /** The whole row is the button (a line without incidences has no other action). */
    readonly row?: boolean
}

/** Take the map to the line; only if there is a map to handle it and the line has geometry. */
function Locate({ line, onLocate, row = false }: LocateProps) {
    if (!onLocate || !line.hasGeometry) return null

    return (
        <button type="button" className={classNames(styles.locate, row && styles.locateRow)} onClick={() => onLocate([line.id])}>
            Ver en el mapa{' '}<span className="sr-only">la línea {line.shortName}</span>
        </button>
    )
}

/**
 * The verdict comes first: it is what the rider needs to read. In the row of a quiet line, the title of the block and
 * the mark already say it, and only the screen reader hears it.
 */
function Verdict({ status, hidden }: { readonly status: LineStatus, readonly hidden: boolean }) {
    const { severity, incidence } = status

    return (
        <h3 className={classNames(styles.verdict, hidden && 'sr-only')}>
            {severity && <><span className={styles.severity}>{severityLabels[severity]}.</span>{' '}</>}
            {incidence ? displayName(incidence.description.name) : 'Sin incidencias'}
        </h3>
    )
}

export function LinePanel({ status, compact = false, selected = false, onLocate }: LinePanelProps) {
    const { line, map, severity, incidence, others } = status
    const tone = severity ?? 'OK'
    const instant = incidence?.occurrence.duration === 'PT0S'
    const className = classNames(styles.panel, styles[`tone-${tone}`], compact && styles.compact, selected && styles.selected)

    return (
        <article data-lines={line.id} className={className} aria-label={`Línea ${line.shortName}`} aria-current={selected || undefined}>
            <span
                className={styles.plate}
                style={{ background: `#${line.color}`, color: `#${line.textColor}` }}
            >
                {line.shortName}
            </span>

            <div className={styles.body}>
                <Verdict status={status} hidden={compact && !incidence} />
                <p className={styles.route}>{routeName(line.longName)}</p>
                {incidence && !instant && <p className={styles.until}>{timingLabel(incidence, map)}</p>}
            </div>

            <SeverityMark kind={tone} size={compact ? 28 : 36} />

            {incidence && (
                <IncidenceLink id={incidence.id} className={styles.link}>
                    Ver incidencia{' '}<span className="sr-only">de la línea {line.shortName}</span>
                </IncidenceLink>
            )}

            <Locate line={line} onLocate={onLocate} row={compact && !incidence} />
            <MoreIncidences incidences={others} />
        </article>
    )
}
