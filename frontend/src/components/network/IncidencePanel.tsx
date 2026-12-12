import { Link } from 'react-router'

import { plateColors, routeName, severityLabels, timeLabel } from '../../model'
import { SeverityMark } from './SeverityMark'
import { classNames } from '../../styles/classNames'
import linePanel from './LinePanel.module.css'
import styles from './IncidencePanel.module.css'

import type { IncidenceGroup } from '../../model'

interface IncidencePanelProps {
    readonly group: IncidenceGroup
    /** Todas las líneas de la incidencia son las que se miran en el mapa. */
    readonly selected: boolean
    /** Si se da, el panel ofrece enseñar todas las líneas de la incidencia en el mapa. */
    readonly onLocate?: (lineIds: readonly number[]) => void
}

/**
 * Un panel de señal por incidencia: lo que pasa, hasta cuándo y las líneas a las que afecta, con sus códigos. Una
 * incidencia que toca a diecisiete líneas es un solo aviso, no diecisiete paneles iguales.
 */
export function IncidencePanel({ group, selected, onLocate }: IncidencePanelProps) {
    const { incidence, severity, until, lines } = group
    const instant = incidence.occurrence.duration === 'PT0S'
    const count = lines.length === 1 ? '1 línea afectada' : `${lines.length} líneas afectadas`
    const locatable = onLocate && lines.some(line => line.hasGeometry)

    return (
        <article
            data-lines={lines.map(line => line.id).join(' ')}
            className={classNames(linePanel.panel, linePanel[`tone-${severity}`], styles.group, selected && linePanel.selected)}
            aria-label={`${severityLabels[severity]}. ${incidence.description.name}`}
            aria-current={selected || undefined}
        >
            <div className={linePanel.body}>
                <h3 className={linePanel.verdict}>
                    <span className={linePanel.severity}>{severityLabels[severity]}.</span>{' '}{incidence.description.name}
                </h3>
                <p className={linePanel.route}>{count}{lines.length === 1 ? ` · ${routeName(lines[0].longName)}` : ''}</p>
                {!instant && <p className={linePanel.until}>Hasta las {timeLabel(until)}</p>}
            </div>

            <SeverityMark kind={severity} size={36} />

            <ul className={styles.plates} aria-label="Líneas afectadas">
                {lines.map(line => {
                    const colors = plateColors(line.color, line.textColor)

                    return (
                        <li
                            key={line.id}
                            className={styles.plate}
                            style={{ background: colors.background, color: colors.color, borderColor: colors.border ?? '#ffffff' }}
                        >
                            {line.shortName}
                        </li>
                    )
                })}
            </ul>

            <Link className={linePanel.link} to={`/incidencias/${incidence.id}`}>
                Ver incidencia{' '}<span className="sr-only">: {incidence.description.name}</span>
            </Link>

            {locatable && (
                <button type="button" className={linePanel.locate} onClick={() => onLocate(lines.map(line => line.id))}>
                    Ver en el mapa{' '}<span className="sr-only">las {lines.length} líneas de esta incidencia</span>
                </button>
            )}
        </article>
    )
}
