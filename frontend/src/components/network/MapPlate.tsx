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
 * The plate of a line on the map: its code in Overpass 800 and, if it has an incidence, the mark of its severity
 * (shape, color and word in the accessible name). It is a button: it leads to the panel of the line.
 */
export function MapPlate({ plate, selected, onSelect }: MapPlateProps) {
    const { colors, severity } = plate
    const style: CSSProperties = {
        background: colors.background,
        color: colors.color,
        // A plate without incidences has an ink border: this way it is not confused with the severity colors.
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
