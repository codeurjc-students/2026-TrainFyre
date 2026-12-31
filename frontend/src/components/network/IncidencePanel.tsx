import { Link } from 'react-router'

import { displayName, lineAddress, plateColors, routeName, severityLabels, timingLabel, withoutFinalStop } from '../../model'
import { IncidenceLink } from '../IncidenceLink'
import { MoreIncidences } from './MoreIncidences'
import { SeverityMark } from './SeverityMark'
import { classNames } from '../../styles/classNames'
import linePanel from './LinePanel.module.css'
import styles from './IncidencePanel.module.css'

import type { IncidenceGroup } from '../../model'

interface IncidencePanelProps {
    readonly group: IncidenceGroup
    /** Every line of the incidence is one of those being looked at on the map. */
    readonly selected: boolean
    /** If given, the panel of several lines offers to show all of them on the map. */
    readonly onLocate?: (lineIds: readonly number[]) => void
}

/**
 * One signal panel per incidence: what happens, until when and the lines it affects, with their codes. An incidence
 * that touches seventeen lines is a single notice, not seventeen identical panels; one that touches a single line (the
 * usual case in EMT notices) uses the compact version, which takes less than half.
 */
export function IncidencePanel({ group, selected, onLocate }: IncidencePanelProps) {
    const { incidence, severity, lines, map, others } = group
    const single = lines.length === 1
    const instant = incidence.occurrence.duration === 'PT0S'
    const count = single ? routeName(lines[0].longName) : `${lines.length} líneas afectadas`
    // Without the final period of the title: the accessible name has its own periods and must not read «EMT.. Línea».
    const title = displayName(incidence.description.name)
    const who = single ? `Línea ${lines[0].shortName}` : `${lines.length} líneas`
    const name = `${severityLabels[severity]}. ${withoutFinalStop(title)}. ${who}`
    const locatable = onLocate && !single && lines.some(line => line.hasGeometry)

    return (
        <article
            data-lines={lines.map(line => line.id).join(' ')}
            className={classNames(linePanel.panel, linePanel[`tone-${severity}`], styles.group, single && styles.compact, selected && linePanel.selected)}
            // The name includes the line (or how many there are): two notices with the same title are not confused.
            aria-label={name}
            aria-current={selected || undefined}
        >
            <div className={linePanel.body}>
                <h3 className={linePanel.verdict}>
                    <span className={linePanel.severity}>{severityLabels[severity]}.</span>{' '}{title}
                </h3>
                <p className={linePanel.route}>{count}</p>
                {!instant && <p className={linePanel.until}>{timingLabel(incidence, map)}</p>}
            </div>

            <SeverityMark kind={severity} size={single ? 28 : 36} />

            <ul className={styles.plates} aria-label="Líneas afectadas">
                {lines.map(line => {
                    const colors = plateColors(line.color, line.textColor)

                    return (
                        <li key={line.id}>
                            <Link
                                to={lineAddress(map, line)}
                                className={styles.plate}
                                style={{ background: colors.background, color: colors.color, borderColor: colors.border ?? '#ffffff' }}
                                aria-label={`Ver la línea ${line.shortName}`}
                            >
                                {line.shortName}
                            </Link>
                        </li>
                    )
                })}
            </ul>

            <div className={styles.actions}>
                <IncidenceLink id={incidence.id} className={linePanel.link}>
                    Ver incidencia{' '}<span className="sr-only">{title}</span>
                </IncidenceLink>

                {single && <Link to={lineAddress(map, lines[0])} className={linePanel.locate}>Ver la línea{' '}<span className="sr-only">{lines[0].shortName}</span></Link>}
                {locatable && (
                    <button type="button" className={linePanel.locate} onClick={() => onLocate(lines.map(line => line.id))}>
                        Ver en el mapa{' '}
                        <span className="sr-only">las {lines.length} líneas de {title}</span>
                    </button>
                )}
            </div>

            <MoreIncidences incidences={others} />
        </article>
    )
}
