import { plateColors, routeName } from '../model'
import { CloseIcon } from './CloseIcon'
import { Button } from './ui/Button'
import styles from './LineChoice.module.css'

import type { CSSProperties } from 'react'

import type { NetworkLine } from '../model'

interface LineChoiceProps {
    readonly lines: readonly NetworkLine[]
    readonly label: string
    readonly isSelected: (line: NetworkLine) => boolean
    readonly onToggle: (line: NetworkLine) => void
    /** Si se da, ofrece marcar o quitar todas las líneas del mapa de una vez. */
    readonly onToggleAll?: (select: boolean) => void
}

/** La placa de una línea: su código en Overpass 800, siempre legible aunque el color de la API no lo sea. */
export function LinePlate({ line }: { readonly line: NetworkLine }) {
    const { background, color, border } = plateColors(line.color, line.textColor)
    const style: CSSProperties = { background, color, ...(border && { border: `3px solid ${border}` }) }

    return <span className={styles.code} style={style}>{line.shortName}</span>
}

/** Las líneas de un mapa como placas que se marcan o desmarcan. */
export function LineChoice({ lines, label, isSelected, onToggle, onToggleAll }: LineChoiceProps) {
    const all = lines.every(line => isSelected(line))

    return (
        <div className={styles.choice}>
            {onToggleAll && lines.length > 1 && (
                <Button onClick={() => onToggleAll(!all)}>
                    {all ? 'Quitar todas las líneas' : 'Marcar todas las líneas'}
                </Button>
            )}

            <fieldset className={styles.options} aria-label={label}>
                {lines.map(line => (
                    <label className={styles.option} key={line.id}>
                        <input type="checkbox" checked={isSelected(line)} onChange={() => onToggle(line)} />
                        <LinePlate line={line} />
                        {routeName(line.longName)}
                    </label>
                ))}
            </fieldset>
        </div>
    )
}

interface LineTagsProps {
    readonly lines: readonly NetworkLine[]
    readonly onRemove: (line: NetworkLine) => void
}

/** Las líneas ya elegidas, cada una con su botón para quitarla. */
export function LineTags({ lines, onRemove }: LineTagsProps) {
    return (
        <ul className={styles.options}>
            {lines.map(line => (
                <li className={styles.tag} key={`${line.id}:${line.externalId}`}>
                    <span className={styles.tagText}>
                        <LinePlate line={line} />
                        {line.longName ? routeName(line.longName) : null}
                    </span>
                    <button
                        type="button"
                        className={styles.remove}
                        aria-label={`Quitar la línea ${line.shortName}`}
                        onClick={() => onRemove(line)}
                    >
                        <CloseIcon />
                    </button>
                </li>
            ))}
        </ul>
    )
}
