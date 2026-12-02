import { Link } from 'react-router'

import { routeName, severityLabels, timeLabel } from '../../model'
import { SeverityMark } from './SeverityMark'
import { classNames } from '../../styles/classNames'
import styles from './LinePanel.module.css'

import type { LineStatus } from '../../model'

interface LinePanelProps {
    readonly status: LineStatus
    /** Versión de una sola fila, para las líneas sin incidencia. */
    readonly compact?: boolean
}

export function LinePanel({ status, compact = false }: LinePanelProps) {
    const { line, severity, incidence, until } = status
    const tone = severity ?? 'OK'
    const instant = incidence?.occurrence.duration === 'PT0S'
    const className = classNames(styles.panel, styles[`tone-${tone}`], compact && styles.compact)

    return (
        <article className={className} aria-label={`Línea ${line.shortName}`}>
            <span
                className={styles.plate}
                style={{ background: `#${line.color}`, color: `#${line.textColor}` }}
            >
                {line.shortName}
            </span>

            <div className={styles.body}>
                {/* El veredicto va primero: es lo que el viajero necesita leer. */}
                <h3 className={styles.verdict}>
                    {severity && <><span className={styles.severity}>{severityLabels[severity]}.</span>{' '}</>}
                    {incidence ? incidence.description.name : 'Sin incidencias'}
                </h3>
                <p className={styles.route}>{routeName(line.longName)}</p>
                {until && !instant && <p className={styles.until}>Hasta las {timeLabel(until)}</p>}
            </div>

            <SeverityMark kind={tone} size={compact ? 28 : 36} />

            {incidence && (
                <Link className={styles.link} to={`/incidencias/${incidence.id}`}>
                    Ver incidencia{' '}<span className="sr-only">de la línea {line.shortName}</span>
                </Link>
            )}
        </article>
    )
}
