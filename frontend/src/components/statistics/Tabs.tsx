import { useRef } from 'react'

import { classNames } from '../../styles/classNames'
import styles from './Tabs.module.css'

import type { KeyboardEvent, ReactNode } from 'react'

export interface TabItem {
    readonly id: string
    readonly label: string
}

interface TabsProps {
    /** Qué agrupan las pestañas; lo anuncian los lectores de pantalla. */
    readonly label: string
    readonly tabs: readonly TabItem[]
    readonly selected: string
    readonly onSelect: (id: string) => void
}

/** El identificador del botón de una pestaña, para que su panel diga de cuál depende. */
function tabId(id: string): string {
    return `tab-${id}`
}

/** El identificador del panel de una pestaña. */
function panelId(id: string): string {
    return `panel-${id}`
}

interface TabPanelProps {
    /** La pestaña a la que pertenece el panel. */
    readonly tab: string
    readonly className?: string
    readonly children: ReactNode
}

/** El contenido de la pestaña elegida, ligado a su botón para los lectores de pantalla. */
export function TabPanel({ tab, className, children }: TabPanelProps) {
    return (
        <div role="tabpanel" id={panelId(tab)} aria-labelledby={tabId(tab)} tabIndex={0} className={className}>
            {children}
        </div>
    )
}

function targetOf(key: string, index: number, count: number): number | undefined {
    switch (key) {
        case 'ArrowRight':
            return (index + 1) % count
        case 'ArrowLeft':
            return (index + count - 1) % count
        case 'Home':
            return 0
        case 'End':
            return count - 1
        default:
            return undefined
    }
}

/** Pestañas con el teclado de siempre: flechas, inicio y fin mueven y activan; solo la elegida entra con Tab. */
export function Tabs({ label, tabs, selected, onSelect }: TabsProps) {
    const buttons = useRef<(HTMLButtonElement | null)[]>([])

    function onKeyDown(event: KeyboardEvent, index: number) {
        const target = targetOf(event.key, index, tabs.length)

        if (target === undefined) return

        event.preventDefault()
        onSelect(tabs[target].id)
        buttons.current[target]?.focus()
    }

    return (
        <div className={styles.tabs} role="tablist" aria-label={label}>
            {tabs.map((tab, index) => (
                <button
                    key={tab.id}
                    ref={element => { buttons.current[index] = element }}
                    id={tabId(tab.id)}
                    type="button"
                    role="tab"
                    aria-selected={tab.id === selected}
                    aria-controls={panelId(tab.id)}
                    tabIndex={tab.id === selected ? 0 : -1}
                    className={classNames(styles.tab, tab.id === selected && styles.selected)}
                    onClick={() => onSelect(tab.id)}
                    onKeyDown={event => onKeyDown(event, index)}
                >
                    {tab.label}
                </button>
            ))}
        </div>
    )
}
