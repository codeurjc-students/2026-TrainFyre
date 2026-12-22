import { useId, useState } from 'react'

import { normalizeText, searchMaps } from '../model'
import { classNames } from '../styles/classNames'
import styles from './MapSearch.module.css'

import type { KeyboardEvent } from 'react'

import type { TransportMapSummary } from '../model'

/** Results shown at once: more than this cannot be read at a glance. */
export const MAX_RESULTS = 8

type KeyAction = 'next' | 'previous' | 'close' | 'choose'

function keyAction(key: string, open: boolean): KeyAction | undefined {
    if (key === 'ArrowDown') return 'next'
    if (key === 'ArrowUp') return 'previous'
    if (!open) return undefined
    if (key === 'Escape') return 'close'

    return key === 'Enter' ? 'choose' : undefined
}

/** The texts of the search field, to be able to search for something other than maps (lines) with the same mechanics. */
export interface SearchLabels {
    readonly placeholder: string
    /** What is announced to screen readers when the list opens. */
    readonly found: (count: number) => string
    /** What is said when nothing matches what was typed. */
    readonly none: (query: string) => string
    readonly loadingMore: string
}

const MAP_LABELS: SearchLabels = {
    placeholder: 'Busca un mapa: metro, cercanías…',
    found: count => (count === 1 ? '1 mapa encontrado.' : `${count} mapas encontrados.`),
    none: query => {
        const within = query ? ` con «${query.trim()}»` : ''

        return `No encontramos ningún mapa${within}. Prueba con otra palabra.`
    },
    loadingMore: 'Cargando más mapas…',
}

function statusText(open: boolean, count: number, labels: SearchLabels): string {
    if (!open) return ''
    if (!count) return 'Sin resultados.'

    return labels.found(count)
}

/**
 * The map that the user meant with what they typed, if there is no doubt: the exact name or the only result. This way
 * leaving the field does not throw away what was typed.
 */
function intendedMap(results: readonly TransportMapSummary[], query: string | undefined): TransportMapSummary | undefined {
    const typed = normalizeText(query ?? '')

    if (!typed) return undefined

    return results.find(map => normalizeText(map.name) === typed) ?? (results.length === 1 ? results[0] : undefined)
}

/**
 * What the user typed over the shown name, without that name: «Metro de Madrid» plus a «c» at the end gives «c»;
 * deleting a letter gives an empty text. This way the first thing typed replaces the chosen map without having to
 * select the text before.
 */
function typedOver(shown: string, next: string): string {
    let start = 0

    while (start < shown.length && start < next.length && shown[start] === next[start]) start++

    let shownEnd = shown.length
    let nextEnd = next.length

    while (shownEnd > start && nextEnd > start && shown[shownEnd - 1] === next[nextEnd - 1]) {
        shownEnd--
        nextEnd--
    }

    return next.slice(start, nextEnd)
}

interface ResultsProps {
    readonly label: string
    readonly listId: string
    readonly optionId: (index: number) => string
    readonly visible: TransportMapSummary[]
    readonly total: number
    readonly query: string | undefined
    readonly active: number
    readonly selectedId: string | undefined
    readonly onActive: (index: number) => void
    readonly onChoose: (map: TransportMapSummary) => void
    readonly loadingMore: boolean
    readonly labels: SearchLabels
}

/** The open list: results, or the notice that there are none, and how many are left to show. */
function Results({ label, listId, optionId, visible, total, query, active, selectedId, onActive, onChoose, loadingMore, labels }: ResultsProps) {
    const hidden = total - visible.length

    return (
        <div className={classNames(styles.dropdown, 'reveal')}>
            {visible.length > 0 && (
                <ul id={listId} className={styles.list} role="listbox" aria-label={label}>
                    {visible.map((map, index) => (
                        <li
                            key={map.id}
                            id={optionId(index)}
                            role="option"
                            aria-selected={map.id === selectedId}
                            className={styles.option}
                            data-active={index === active || undefined}
                            // The field must not lose the focus when an option is pressed: it is chosen on press.
                            onMouseDown={event => {
                                event.preventDefault()
                                onChoose(map)
                            }}
                            onMouseEnter={() => onActive(index)}
                        >
                            <span className={styles.name}>
                                {map.name}
                                {map.id === selectedId && (
                                    <>
                                        {' '}
                                        <span className="sr-only">(elegido)</span>
                                        <span aria-hidden="true"> ✓</span>
                                    </>
                                )}
                            </span>
                            {map.country && <span className={styles.meta}>{map.country}</span>}
                        </li>
                    ))}
                </ul>
            )}

            {total === 0 && (
                <p className={styles.empty}>{labels.none(query ?? '')}</p>
            )}

            {hidden > 0 && <p className={styles.more}>Sigue escribiendo para acotar ({hidden} más).</p>}

            {loadingMore && <p className={styles.more}>{labels.loadingMore}</p>}
        </div>
    )
}

interface MapSearchProps {
    readonly label: string
    readonly maps: readonly TransportMapSummary[]
    readonly selectedId?: string
    /** Maps offered first when nothing has been typed yet. */
    readonly preferredIds?: readonly string[]
    /** Whether the field can be emptied to remove the choice. */
    readonly clearable?: boolean
    readonly hint?: string
    /** More maps are still arriving from the server: the results may grow. */
    readonly loadingMore?: boolean
    readonly onSelect: (map: TransportMapSummary | undefined) => void
    /** What is searched for; maps by default. */
    readonly labels?: SearchLabels
}

/**
 * Search field for maps with the list of results below. It is a combobox: an approximate idea can be typed ("metro
 * madrid") or the list can be browsed with the arrows.
 */
export function MapSearch({
    label,
    maps,
    selectedId,
    preferredIds = [],
    clearable = false,
    hint,
    loadingMore = false,
    onSelect,
    labels = MAP_LABELS,
}: MapSearchProps) {
    const base = useId()
    const inputId = `${base}-input`
    const listId = `${base}-list`
    const selected = maps.find(map => map.id === selectedId)
    // `undefined` means that it is not being edited: the field shows the chosen map.
    const [query, setQuery] = useState<string>()
    const [open, setOpen] = useState(false)
    const [active, setActive] = useState(0)

    const results = searchMaps(maps, query ?? '', selected ? [selected.id, ...preferredIds] : preferredIds)
    const visible = results.slice(0, MAX_RESULTS)
    // The list only exists, and the field only controls it, when it is open and there are results.
    const listed = open && visible.length > 0
    const optionId = (index: number) => `${base}-option-${index}`

    function choose(map: TransportMapSummary) {
        onSelect(map)
        setQuery(undefined)
        setOpen(false)
    }

    /** Escape cancels: it goes back to the chosen map without confirming what was typed. */
    function cancel() {
        setQuery(undefined)
        setOpen(false)
    }

    /** On leaving the field it keeps what the user meant, if there is no doubt. */
    function settle() {
        const intended = intendedMap(results, query)

        if (intended && intended.id !== selectedId) choose(intended)
        else cancel()
    }

    function move(step: number) {
        // With the list closed, the arrow only opens it: the first item is the chosen one.
        if (!open) {
            setOpen(true)
            setActive(0)
            return
        }

        setActive(index => (visible.length ? (index + step + visible.length) % visible.length : 0))
    }

    function onKeyDown(event: KeyboardEvent<HTMLInputElement>) {
        const action = keyAction(event.key, open)

        if (!action) return

        // Enter chooses the option instead of submitting the form that contains the field.
        event.preventDefault()
        if (action === 'next') move(1)
        else if (action === 'previous') move(-1)
        else if (action === 'close') cancel()
        else if (visible[active]) choose(visible[active])
    }

    return (
        <div className={styles.box}>
            <label className={styles.label} htmlFor={inputId}>{label}</label>

            <div className={styles.anchor}>
                <input
                    id={inputId}
                    className={styles.input}
                    type="text"
                    role="combobox"
                    autoComplete="off"
                    aria-expanded={listed}
                    aria-controls={listed ? listId : undefined}
                    aria-autocomplete="list"
                    aria-activedescendant={listed ? optionId(active) : undefined}
                    placeholder={labels.placeholder}
                    value={query ?? selected?.name ?? ''}
                    // A click reopens the list even if the field already had the focus (e.g. after choosing a map).
                    onClick={() => setOpen(true)}
                    // Tabbing to the field does not open the list: it opens with a click, on typing or with the arrow.
                    // Focusing or pressing does not select the text (on phones it brought up the selection bar over a
                    // field that is, above all, a selector): the first thing typed replaces the shown map.
                    onChange={event => {
                        const value = query === undefined && selected ? typedOver(selected.name, event.target.value) : event.target.value

                        setQuery(value)
                        setOpen(true)
                        setActive(0)
                        if (!value && clearable && selected) onSelect(undefined)
                    }}
                    onKeyDown={onKeyDown}
                    // The field is the only focusable part of the search: the options do not take its focus.
                    onBlur={settle}
                />

                {open && (
                    <Results
                        label={label}
                        listId={listId}
                        optionId={optionId}
                        visible={visible}
                        total={results.length}
                        query={query}
                        active={active}
                        selectedId={selectedId}
                        onActive={setActive}
                        onChoose={choose}
                        loadingMore={loadingMore}
                        labels={labels}
                    />
                )}
            </div>

            {hint && <small className={styles.hint}>{hint}</small>}

            <output className="sr-only">{statusText(open, results.length, labels)}</output>
        </div>
    )
}
