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
    /** La línea que se está mirando en el mapa. */
    readonly selected?: boolean
    /** Si se da y la línea tiene trazado, el panel ofrece enseñarla en el mapa. */
    readonly onLocate?: (lineIds: readonly number[]) => void
}

interface LocateProps {
    readonly line: LineStatus['line']
    readonly onLocate?: (lineIds: readonly number[]) => void
    /** La fila entera es el botón (una línea sin incidencias no tiene otra acción). */
    readonly row?: boolean
}

/** Llevar el mapa a la línea; solo si hay mapa que lo atienda y la línea tiene trazado. */
function Locate({ line, onLocate, row = false }: LocateProps) {
    if (!onLocate || !line.hasGeometry) return null

    return (
        <button type="button" className={classNames(styles.locate, row && styles.locateRow)} onClick={() => onLocate([line.id])}>
            Ver en el mapa{' '}<span className="sr-only">la línea {line.shortName}</span>
        </button>
    )
}

export function LinePanel({ status, compact = false, selected = false, onLocate }: LinePanelProps) {
    const { line, severity, incidence, until } = status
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

            <Locate line={line} onLocate={onLocate} row={compact && !incidence} />
        </article>
    )
}
