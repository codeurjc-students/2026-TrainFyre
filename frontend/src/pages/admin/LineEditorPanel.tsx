import { useCallback, useEffect, useRef, useState, useSyncExternalStore } from 'react'

import { networkApi, notifySuccess } from '../../api'
import { Form } from '../../components/Form'
import { Button } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { keepFocusInside } from '../../lib/focusTrap'
import { EMPTY_LINE, lineChanges, readLine, valuesOf } from '../../model'
import { LineFields, LinePreview } from './LineFields'
import { classNames } from '../../styles/classNames'
import shared from '../../styles/shared.module.css'
import styles from './Admin.module.css'

import type { LineValues, NetworkLine } from '../../model'

interface LineEditorPanelProps {
    readonly mapId: string
    /** The map the line belongs to, to say it in the header. */
    readonly mapName: string
    /** The line being edited; without it, a new one is created. */
    readonly line?: NetworkLine
    /** Whether there is something typed that would be lost on leaving. */
    readonly onDirty: (dirty: boolean) => void
    /** Whoever opened it asks first if there is something to lose. */
    readonly onClose: () => void
    /** `keepOpen` is true when it was saved to go on adding another line. */
    readonly onSaved: (keepOpen: boolean) => void
}

const COMPACT = '(max-width: 999px)'

function watchCompact(notify: () => void) {
    const query = globalThis.matchMedia?.(COMPACT)

    query?.addEventListener('change', notify)

    return () => query?.removeEventListener('change', notify)
}

/** On narrow screens the panel takes the full height and behaves as a modal dialog. */
function useCompactScreen(): boolean {
    return useSyncExternalStore(watchCompact, () => globalThis.matchMedia?.(COMPACT).matches ?? false, () => false)
}

/** Whether there is something to save. Invalid values count as a change: the submission will explain what is wrong. */
function hasChanges(line: NetworkLine | undefined, values: LineValues): boolean {
    if (!line) return true

    try {
        return lineChanges(line, values) !== undefined
    } catch {
        return true
    }
}

/** Whether there is something typed that would be lost on closing: what changed when editing, or in the new form when creating. */
function isDirty(line: NetworkLine | undefined, values: LineValues, blank: LineValues): boolean {
    if (line) return hasChanges(line, values)

    return (Object.keys(blank) as (keyof LineValues)[]).some(key => values[key] !== blank[key])
}

/** Panel to create or edit a line: on one side on desktop and in full screen on phones. */
export function LineEditorPanel({ mapId, mapName, line, onDirty, onClose, onSaved }: LineEditorPanelProps) {
    const [values, setValues] = useState<LineValues>(() => (line ? valuesOf(line) : { ...EMPTY_LINE }))
    /** How many lines have been added in a row, and how the form of the next one starts. */
    const [{ added, blank }, setFresh] = useState({ added: 0, blank: EMPTY_LINE })
    const panel = useRef<HTMLElement | null>(null)
    const attach = useCallback((element: HTMLElement | null) => { panel.current = element }, [])
    const modal = useCompactScreen()
    const dirty = isDirty(line, values, blank)
    const title = line ? `Editar la línea ${line.shortName}` : 'Nueva línea'

    useEffect(() => {
        const previous = document.activeElement as HTMLElement | null

        // On desktop the panel appears under the data card: it is brought into view whole, with its plate and its
        // buttons.
        panel.current?.scrollIntoView?.({ block: 'nearest' })
        panel.current?.querySelector<HTMLElement>('input:not([readonly]), select')?.focus({ preventScroll: true })

        return () => previous?.focus()
    }, [])

    useEffect(() => {
        if (added > 0) panel.current?.querySelector<HTMLElement>('input:not([readonly])')?.focus()
    }, [added])

    useEffect(() => {
        onDirty(dirty)

        return () => onDirty(false)
    }, [dirty, onDirty])

    // The keyboard is listened to in the panel itself: Escape closes and, in full screen, Tab does not leave
    // it.
    useEffect(() => {
        const element = panel.current!

        function onKeyDown(event: KeyboardEvent) {
            if (event.key === 'Escape') {
                event.stopPropagation()
                onClose()
            } else if (event.key === 'Tab' && modal) {
                keepFocusInside(event, element)
            }
        }

        element.addEventListener('keydown', onKeyDown)

        return () => element.removeEventListener('keydown', onKeyDown)
    }, [modal, onClose])

    async function save() {
        if (line) {
            const changes = lineChanges(line, values)

            if (!changes) return

            await networkApi.updateLine(mapId, line.id, changes)
            notifySuccess('Línea actualizada.')
        } else {
            await networkApi.createLine(mapId, readLine(values))
            notifySuccess('Línea creada.')
        }

        onSaved(false)
    }

    /** Creates the line and leaves the panel ready for another one of the same type and the same colors. */
    async function saveAndAddAnother() {
        await networkApi.createLine(mapId, readLine(values))
        notifySuccess('Línea creada.')

        const next = { ...EMPTY_LINE, type: values.type, color: values.color, textColor: values.textColor }

        setValues(next)
        setFresh({ added: added + 1, blank: next })
        onSaved(true)
    }

    const content = (
        <Card as="section">
            <div className={styles.panelTop}>
                <div className={styles.panelHead}>
                    <div>
                        <h2>{title}</h2>
                        <p className={classNames(shared.muted, shared.small)}>En {mapName}</p>
                    </div>
                    <Button compact onClick={onClose}>Cerrar</Button>
                </div>
                <LinePreview values={values} />
            </div>

            <Form
                key={added}
                label={line ? 'Guardar cambios' : 'Crear línea'}
                disabled={!hasChanges(line, values)}
                actionsClassName={styles.panelActions}
                alternate={line ? undefined : { label: 'Crear y añadir otra', onSubmit: saveAndAddAnother }}
                onSubmit={save}
            >
                <LineFields values={values} onChange={setValues} lockId={Boolean(line)} inlinePreview={false} />
            </Form>
        </Card>
    )

    return (
        modal
            ? <dialog ref={attach} open className={styles.panel} aria-label={title} aria-modal="true">{content}</dialog>
            : <aside ref={attach} className={styles.panel} aria-label={title}>{content}</aside>
    )
}
