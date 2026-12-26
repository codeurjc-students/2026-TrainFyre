import { useId, useState } from 'react'

import { plateColors, routeName, searchLines } from '../model'
import { CloseIcon } from './CloseIcon'
import { Field } from './Field'
import { Button } from './ui/Button'
import styles from './LineChoice.module.css'

import type { CSSProperties } from 'react'

import type { NetworkLine } from '../model'

/** The most lines shown at first: a map of buses has more than 200, which on a phone are many screens. */
const FIRST_LINES = 24

interface LineChoiceProps {
    readonly lines: readonly NetworkLine[]
    readonly label: string
    readonly isSelected: (line: NetworkLine) => boolean
    readonly onToggle: (line: NetworkLine) => void
    /** If given, it offers to check or uncheck every line of the map at once. */
    readonly onToggleAll?: (select: boolean) => void
}

/** The plate of a line: its code in Overpass 800, always readable even if the color of the API is not. */
export function LinePlate({ line }: { readonly line: NetworkLine }) {
    const { background, color, border } = plateColors(line.color, line.textColor)
    const style: CSSProperties = { background, color, ...(border && { border: `3px solid ${border}` }) }

    return <span className={styles.code} style={style}>{line.shortName}</span>
}

/** What the search found, in words. */
function foundLabel(query: string, count: number): string {
    if (!query.trim()) return ''
    if (!count) return `Ninguna línea coincide con «${query.trim()}».`

    return count === 1 ? '1 línea encontrada.' : `${count} líneas encontradas.`
}

/**
 * The lines of a map as plates that are checked or unchecked. If there are many, they can be searched and only the
 * first ones and the checked ones are shown until the rest are asked for.
 */
export function LineChoice({ lines, label, isSelected, onToggle, onToggleAll }: LineChoiceProps) {
    const [query, setQuery] = useState('')
    const [open, setOpen] = useState(false)
    const listId = useId()
    const all = lines.every(line => isSelected(line))
    const found = searchLines(lines, query)
    const visible = open ? found : found.filter((line, index) => index < FIRST_LINES || isSelected(line))

    return (
        <div className={styles.choice}>
            {lines.length > FIRST_LINES && (
                <div className={styles.search}>
                    <Field label="Buscar línea">
                        <input
                            type="text"
                            autoComplete="off"
                            placeholder="Por su código o su nombre"
                            value={query}
                            onChange={event => setQuery(event.target.value)}
                            // The lines are already filtered while typing: Enter must not send the form around it.
                            onKeyDown={event => { if (event.key === 'Enter') event.preventDefault() }}
                        />
                    </Field>
                    <output className={styles.found}>{foundLabel(query, found.length)}</output>
                </div>
            )}

            {/* With a search it would be unclear whether it checks the map or what was found. */}
            {onToggleAll && lines.length > 1 && !query.trim() && (
                <Button onClick={() => onToggleAll(!all)}>
                    {all ? 'Quitar todas las líneas' : 'Marcar todas las líneas'}
                </Button>
            )}

            <fieldset id={listId} className={styles.options} aria-label={label}>
                {visible.map(line => (
                    <label className={styles.option} key={line.id}>
                        <input type="checkbox" checked={isSelected(line)} onChange={() => onToggle(line)} />
                        <LinePlate line={line} />
                        {routeName(line.longName)}
                    </label>
                ))}
            </fieldset>

            {found.length > FIRST_LINES && (
                <Button aria-expanded={open} aria-controls={listId} onClick={() => setOpen(!open)}>
                    {open ? 'Ver menos líneas' : `Ver las ${found.length} líneas`}
                </Button>
            )}
        </div>
    )
}

interface LineTagsProps {
    readonly lines: readonly NetworkLine[]
    readonly onRemove: (line: NetworkLine) => void
}

/** The lines already chosen, each one with its button to remove it. */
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
