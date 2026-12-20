import { useCallback, useEffect, useRef, useState, useSyncExternalStore } from 'react'

import { networkApi, notifySuccess } from '../../api'
import { ConfirmDialog } from '../../components/ConfirmDialog'
import { Form } from '../../components/Form'
import { Button } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { EMPTY_LINE, lineChanges, readLine, valuesOf } from '../../model'
import { LineFields, LinePreview } from './LineFields'
import { classNames } from '../../styles/classNames'
import shared from '../../styles/shared.module.css'
import styles from './Admin.module.css'

import type { LineValues, NetworkLine } from '../../model'

interface LineEditorPanelProps {
    readonly mapId: string
    /** El mapa al que pertenece la línea, para decirlo en la cabecera. */
    readonly mapName: string
    /** La línea que se edita; sin ella, se crea una nueva. */
    readonly line?: NetworkLine
    readonly onClose: () => void
    /** `keepOpen` es verdadero cuando se guardó para seguir añadiendo otra línea. */
    readonly onSaved: (keepOpen: boolean) => void
}

const COMPACT = '(max-width: 999px)'

function watchCompact(notify: () => void) {
    const query = globalThis.matchMedia?.(COMPACT)

    query?.addEventListener('change', notify)

    return () => query?.removeEventListener('change', notify)
}

/** En pantallas estrechas el panel ocupa todo el alto y se comporta como un diálogo modal. */
function useCompactScreen(): boolean {
    return useSyncExternalStore(watchCompact, () => globalThis.matchMedia?.(COMPACT).matches ?? false, () => false)
}

/** Si hay algo que guardar. Valores no válidos cuentan como cambio: el envío explicará qué falla. */
function hasChanges(line: NetworkLine | undefined, values: LineValues): boolean {
    if (!line) return true

    try {
        return lineChanges(line, values) !== undefined
    } catch {
        return true
    }
}

/** Si hay algo escrito que se perdería al cerrar: lo cambiado al editar, o cualquier campo al crear. */
function isDirty(line: NetworkLine | undefined, values: LineValues): boolean {
    if (line) return hasChanges(line, values)

    return (Object.keys(EMPTY_LINE) as (keyof LineValues)[]).some(key => values[key] !== EMPTY_LINE[key])
}

/** Mantiene el foco dentro del panel a pantalla completa: Tab del último vuelve al primero y al revés. */
function keepFocusInside(event: KeyboardEvent, root: HTMLElement | null) {
    const focusable = root?.querySelectorAll<HTMLElement>('button:not(:disabled), input:not(:disabled), select:not(:disabled), a[href]')

    if (!focusable?.length) return

    const first = focusable[0]
    const last = focusable[focusable.length - 1]

    if (event.shiftKey && document.activeElement === first) {
        event.preventDefault()
        last.focus()
    } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault()
        first.focus()
    }
}

/** Panel para crear o editar una línea: a un lado en escritorio y a pantalla completa en móvil. */
export function LineEditorPanel({ mapId, mapName, line, onClose, onSaved }: LineEditorPanelProps) {
    const [values, setValues] = useState<LineValues>(() => (line ? valuesOf(line) : { ...EMPTY_LINE }))
    const [discarding, setDiscarding] = useState(false)
    const panel = useRef<HTMLElement | null>(null)
    const attach = useCallback((element: HTMLElement | null) => { panel.current = element }, [])
    const modal = useCompactScreen()
    const dirty = isDirty(line, values)
    const title = line ? `Editar la línea ${line.shortName}` : 'Nueva línea'

    useEffect(() => {
        const previous = document.activeElement as HTMLElement | null

        // En escritorio el panel nace bajo la tarjeta de datos: se trae a la vista entero, con su placa y sus botones.
        panel.current?.scrollIntoView?.({ block: 'nearest' })
        panel.current?.querySelector<HTMLElement>('input:not([readonly]), select')?.focus({ preventScroll: true })

        return () => previous?.focus()
    }, [])

    function requestClose() {
        if (dirty) setDiscarding(true)
        else onClose()
    }

    // El teclado se escucha en el propio panel: Escape cierra (o pregunta) y, a pantalla completa, Tab no sale de él.
    useEffect(() => {
        const element = panel.current

        function onKeyDown(event: KeyboardEvent) {
            if (event.key === 'Escape') {
                event.stopPropagation()
                if (dirty) setDiscarding(true)
                else onClose()
            } else if (event.key === 'Tab' && modal) {
                keepFocusInside(event, element)
            }
        }

        element?.addEventListener('keydown', onKeyDown)

        return () => element?.removeEventListener('keydown', onKeyDown)
    }, [dirty, modal, onClose])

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

    /** Crea la línea y deja el panel listo para otra del mismo tipo y los mismos colores. */
    async function saveAndAddAnother() {
        await networkApi.createLine(mapId, readLine(values))
        notifySuccess('Línea creada.')
        setValues({ ...EMPTY_LINE, type: values.type, color: values.color, textColor: values.textColor })
        panel.current?.querySelector<HTMLElement>('input:not([readonly])')?.focus()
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
                    <Button compact onClick={requestClose}>Cerrar</Button>
                </div>
                <LinePreview values={values} />
            </div>

            <Form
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
        <>
            {modal
                ? <dialog ref={attach} open className={styles.panel} aria-label={title} aria-modal="true">{content}</dialog>
                : <aside ref={attach} className={styles.panel} aria-label={title}>{content}</aside>}

            {discarding && (
                <ConfirmDialog
                    title="¿Descartar los cambios?"
                    confirmLabel="Descartar"
                    onCancel={() => setDiscarding(false)}
                    onConfirm={async () => onClose()}
                >
                    <p>Lo que has escrito en esta línea no se ha guardado y se perderá.</p>
                </ConfirmDialog>
            )}
        </>
    )
}
