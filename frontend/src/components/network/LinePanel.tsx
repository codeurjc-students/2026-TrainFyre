import { Link } from 'react-router'

import { routeName, severityLabels, timeLabel } from '../../model'
import { SeverityMark } from './SeverityMark'
import styles from './LinePanel.module.css'

import type { LineStatus } from '../../model'

interface LinePanelProps {
    readonly status: LineStatus
    /** Versión de una sola fila, para las líneas que el usuario no sigue. */
    readonly compact?: boolean
}

/** La línea con su veredicto, siempre dicho con palabras. */
function verdict({ incidence, until }: LineStatus): string {
    if (!incidence || !until) return 'Sin incidencias'

    const instant = incidence.occurrence.duration === 'PT0S'

    return instant ? incidence.description.name : `${incidence.description.name} · hasta las ${timeLabel(until)}`
}

export function LinePanel({ status, compact = false }: LinePanelProps) {
    const { line, severity, incidence } = status
    const tone = severity ?? 'OK'
    const className = `${styles.panel} ${styles[`tone-${tone}`]}${compact ? ` ${styles.compact}` : ''}`

    return (
        <article className={className} aria-label={`Línea ${line.shortName}`}>
            <span
                className={styles.plate}
                style={{ background: `#${line.color}`, color: `#${line.textColor}` }}
            >
                {line.shortName}
            </span>

            <div className={styles.body}>
                <h3 className={styles.name}>{routeName(line.longName)}</h3>
                <p className={styles.verdict}>
                    {severity && <span className={styles.severity}>{severityLabels[severity]}. </span>}
                    {verdict(status)}
                </p>
            </div>

            <SeverityMark kind={tone} />

            {incidence && (
                <Link className={styles.link} to={`/incidencias/${incidence.id}`}>
                    Ver incidencia<span className="sr-only"> de la línea {line.shortName}</span>
                </Link>
            )}
        </article>
    )
}
