import { useId, useState } from 'react'

import { normalizeText, searchMaps } from '../model'
import { classNames } from '../styles/classNames'
import styles from './MapSearch.module.css'

import type { KeyboardEvent } from 'react'

import type { TransportMapSummary } from '../model'

/** Resultados que se muestran a la vez: más que esto no se lee de un vistazo. */
export const MAX_RESULTS = 8

type KeyAction = 'next' | 'previous' | 'close' | 'choose'

function keyAction(key: string, open: boolean): KeyAction | undefined {
    if (key === 'ArrowDown') return 'next'
    if (key === 'ArrowUp') return 'previous'
    if (!open) return undefined
    if (key === 'Escape') return 'close'

    return key === 'Enter' ? 'choose' : undefined
}

/** Los textos del buscador, para poder buscar otra cosa que mapas (líneas) con la misma mecánica. */
export interface SearchLabels {
    readonly placeholder: string
    /** Lo que se anuncia a los lectores de pantalla al abrir la lista. */
    readonly found: (count: number) => string
    /** Lo que se dice cuando nada coincide con lo escrito. */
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
 * El mapa que el usuario quiso decir con lo que escribió, si no hay duda: el nombre exacto o el único
 * resultado. Así salir del campo no tira lo escrito.
 */
function intendedMap(results: readonly TransportMapSummary[], query: string | undefined): TransportMapSummary | undefined {
    const typed = normalizeText(query ?? '')

    if (!typed) return undefined

    return results.find(map => normalizeText(map.name) === typed) ?? (results.length === 1 ? results[0] : undefined)
}

/**
 * Lo que el usuario escribió sobre el nombre mostrado, sin ese nombre: «Metro de Madrid» más una «c» al final
 * da «c»; borrar una letra da vacío. Así lo primero que se escribe sustituye al mapa elegido sin tener que
 * seleccionar el texto antes.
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

/** La lista desplegada: resultados, o el aviso de que no hay ninguno, y cuántos quedan por mostrar. */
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
                            // El campo no debe perder el foco al pulsar una opción: se elige al pulsar.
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
    /** Mapas que se ofrecen primero cuando todavía no se ha escrito nada. */
    readonly preferredIds?: readonly string[]
    /** Si se puede vaciar el campo para quitar la elección. */
    readonly clearable?: boolean
    readonly hint?: string
    /** Todavía llegan más mapas del servidor: los resultados pueden crecer. */
    readonly loadingMore?: boolean
    readonly onSelect: (map: TransportMapSummary | undefined) => void
    /** Qué se busca; por defecto, mapas. */
    readonly labels?: SearchLabels
}

/**
 * Campo de búsqueda de mapas con la lista de resultados debajo. Es un combobox: se puede escribir
 * una idea aproximada ("metro madrid") o recorrer la lista con flechas.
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
    // `undefined` significa que no se está editando: el campo muestra el mapa elegido.
    const [query, setQuery] = useState<string>()
    const [open, setOpen] = useState(false)
    const [active, setActive] = useState(0)

    const results = searchMaps(maps, query ?? '', selected ? [selected.id, ...preferredIds] : preferredIds)
    const visible = results.slice(0, MAX_RESULTS)
    // La lista solo existe, y el campo solo la controla, cuando está abierta y hay resultados.
    const listed = open && visible.length > 0
    const optionId = (index: number) => `${base}-option-${index}`

    function choose(map: TransportMapSummary) {
        onSelect(map)
        setQuery(undefined)
        setOpen(false)
    }

    /** Escape cancela: vuelve al mapa elegido sin confirmar lo escrito. */
    function cancel() {
        setQuery(undefined)
        setOpen(false)
    }

    /** Al salir del campo se queda con lo que el usuario quiso decir, si no hay duda. */
    function settle() {
        const intended = intendedMap(results, query)

        if (intended && intended.id !== selectedId) choose(intended)
        else cancel()
    }

    function move(step: number) {
        // Con la lista cerrada, la flecha solo la abre: el primer elemento es el elegido.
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

        // Intro elige la opción en lugar de enviar el formulario que contiene el campo.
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
                    // Un clic reabre la lista aunque el campo ya tuviera el foco (p. ej. tras elegir un mapa).
                    onClick={() => setOpen(true)}
                    // Tabular hasta el campo no abre la lista: se abre con un clic, al escribir o con la flecha.
                    // Enfocar o pulsar no selecciona el texto (en el móvil sacaba la barra de selección sobre un
                    // campo que es, ante todo, un selector): lo primero que se escribe sustituye al mapa mostrado.
                    onChange={event => {
                        const value = query === undefined && selected ? typedOver(selected.name, event.target.value) : event.target.value

                        setQuery(value)
                        setOpen(true)
                        setActive(0)
                        if (!value && clearable && selected) onSelect(undefined)
                    }}
                    onKeyDown={onKeyDown}
                    // El campo es lo único enfocable del buscador: las opciones no le quitan el foco.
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
