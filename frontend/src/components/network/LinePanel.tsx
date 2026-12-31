import { Link } from 'react-router'

import { displayName, lineAddress, routeName, severityLabels, timingLabel } from '../../model'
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
    /** Only the state: whoever shows it already says which line it is. */
    readonly bare?: boolean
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

/** When it ends; an instant notice does not say it. */
function Until({ status: { incidence, map } }: { readonly status: LineStatus }) {
    if (!incidence || incidence.occurrence.duration === 'PT0S') return null

    return <p className={styles.until}>{timingLabel(incidence, map)}</p>
}

/** Opens the line. If it has no incidences there is nothing else to do with it: its whole row is the link. */
function LineLink({ status: { line, map }, row }: { readonly status: LineStatus, readonly row: boolean }) {
    return (
        <Link to={lineAddress(map, line)} className={classNames(styles.locate, row && styles.locateRow)}>
            Ver la línea{' '}<span className="sr-only">{line.shortName}</span>
        </Link>
    )
}

export function LinePanel({ status, compact = false, bare = false }: LinePanelProps) {
    const { line, severity, incidence, others } = status
    const tone = severity ?? 'OK'
    /** A quiet line in a single row: the title of its block already says that it runs well. */
    const quiet = compact && !incidence && !bare
    const className = classNames(styles.panel, styles[`tone-${tone}`], compact && styles.compact, bare && styles.bare)

    return (
        <article data-lines={line.id} className={className} aria-label={`Línea ${line.shortName}`}>
            {!bare && (
                <span
                    className={styles.plate}
                    style={{ background: `#${line.color}`, color: `#${line.textColor}` }}
                >
                    {line.shortName}
                </span>
            )}

            <div className={styles.body}>
                <Verdict status={status} hidden={quiet} />
                {!bare && <p className={styles.route}>{routeName(line.longName)}</p>}
                <Until status={status} />
            </div>

            <SeverityMark kind={tone} size={compact ? 28 : 36} />

            {incidence && (
                <IncidenceLink id={incidence.id} className={styles.link}>
                    Ver incidencia{' '}<span className="sr-only">de la línea {line.shortName}</span>
                </IncidenceLink>
            )}

            {!bare && <LineLink status={status} row={quiet} />}
            <MoreIncidences incidences={others} />
        </article>
    )
}
