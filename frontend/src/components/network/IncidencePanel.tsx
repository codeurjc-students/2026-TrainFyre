import { Link } from 'react-router'

import { displayName, plateColors, routeName, severityLabels, timeLabel, withoutFinalStop } from '../../model'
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
 * incidencia que toca a diecisiete líneas es un solo aviso, no diecisiete paneles iguales; la que toca a una sola
 * (lo normal en los avisos de EMT) usa la versión compacta, que ocupa menos de la mitad.
 */
export function IncidencePanel({ group, selected, onLocate }: IncidencePanelProps) {
    const { incidence, severity, until, lines } = group
    const single = lines.length === 1
    const instant = incidence.occurrence.duration === 'PT0S'
    const count = single ? routeName(lines[0].longName) : `${lines.length} líneas afectadas`
    // Sin el punto final del título: el nombre accesible lleva sus propios puntos y no debe quedar «EMT.. Línea».
    const title = displayName(incidence.description.name)
    const who = single ? `Línea ${lines[0].shortName}` : `${lines.length} líneas`
    const name = `${severityLabels[severity]}. ${withoutFinalStop(title)}. ${who}`
    const locatable = onLocate && lines.some(line => line.hasGeometry)

    return (
        <article
            data-lines={lines.map(line => line.id).join(' ')}
            className={classNames(linePanel.panel, linePanel[`tone-${severity}`], styles.group, single && styles.compact, selected && linePanel.selected)}
            // El nombre incluye la línea (o cuántas son): dos avisos con el mismo título no se confunden.
            aria-label={name}
            aria-current={selected || undefined}
        >
            <div className={linePanel.body}>
                <h3 className={linePanel.verdict}>
                    <span className={linePanel.severity}>{severityLabels[severity]}.</span>{' '}{title}
                </h3>
                <p className={linePanel.route}>{count}</p>
                {!instant && <p className={linePanel.until}>Hasta las {timeLabel(until)}</p>}
            </div>

            <SeverityMark kind={severity} size={single ? 28 : 36} />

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

            <div className={styles.actions}>
                <Link className={linePanel.link} to={`/incidencias/${incidence.id}`}>
                    Ver incidencia{' '}<span className="sr-only">{title}</span>
                </Link>

                {locatable && (
                    <button type="button" className={linePanel.locate} onClick={() => onLocate(lines.map(line => line.id))}>
                        Ver en el mapa{' '}
                        <span className="sr-only">{single ? `la línea ${lines[0].shortName}` : `las ${lines.length} líneas de ${title}`}</span>
                    </button>
                )}
            </div>
        </article>
    )
}
