import { severityLabels } from '../../model'
import { SeverityMark } from './SeverityMark'
import { classNames } from '../../styles/classNames'
import styles from './MapPlate.module.css'

import type { CSSProperties } from 'react'
import type { Plate } from '../../model'

interface MapPlateProps {
    readonly plate: Plate
    readonly selected: boolean
    readonly onSelect: (lineId: number) => void
}

/**
 * La placa de una línea sobre el mapa: su código en Overpass 800 y, si tiene incidencia, la marca de su gravedad
 * (forma, color y palabra en el nombre accesible). Es un botón: lleva al panel de la línea.
 */
export function MapPlate({ plate, selected, onSelect }: MapPlateProps) {
    const { colors, severity } = plate
    const style: CSSProperties = {
        background: colors.background,
        color: colors.color,
        // Una placa sin incidencia lleva borde de tinta: así no se confunde con los colores de gravedad.
        ['--plate-border' as string]: colors.border ?? (severity ? '#ffffff' : 'var(--ink)'),
        ...(severity ? { ['--mark-ink' as string]: `var(--sev-${severity.toLowerCase()}-bg)` } : {}),
    }
    const label = severity
        ? `Línea ${plate.shortName}, ${severityLabels[severity].toLowerCase()}. Ver su panel`
        : `Línea ${plate.shortName}. Ver su panel`

    return (
        <button
            type="button"
            className={classNames(styles.plate, selected && styles.selected)}
            style={style}
            aria-label={label}
            aria-pressed={selected}
            onClick={() => onSelect(plate.lineId)}
        >
            {plate.shortName}
            {severity && <SeverityMark kind={severity} size={22} />}
        </button>
    )
}
