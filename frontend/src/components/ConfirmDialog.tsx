import { useEffect, useId, useRef, useState } from 'react'

import { useGuardedTask } from '../hooks/useGuardedTask'
import { Notice } from './Notice'
import { Button } from './ui/Button'
import styles from './ConfirmDialog.module.css'

import type { ReactNode } from 'react'

interface ConfirmDialogProps {
    readonly title: string
    readonly children: ReactNode
    readonly confirmLabel: string
    /** Si se da, hay que escribir exactamente este texto para poder confirmar (acciones sin vuelta atrás). */
    readonly requireText?: string
    readonly onConfirm: () => Promise<void>
    readonly onCancel: () => void
}

const FOCUSABLE = 'button:not(:disabled), input:not(:disabled), a[href]'

/**
 * Diálogo de confirmación para borrar. Atrapa el foco mientras está abierto, se cierra con Escape y devuelve
 * el foco a donde estaba. Con `requireText`, el botón de confirmar espera a que se escriba ese texto.
 */
export function ConfirmDialog({ title, children, confirmLabel, requireText, onConfirm, onCancel }: ConfirmDialogProps) {
    const titleId = useId()
    const inputId = useId()
    const bodyId = useId()
    const box = useRef<HTMLDialogElement>(null)
    const [typed, setTyped] = useState('')
    const { busy, error, run } = useGuardedTask()
    const confirmed = !requireText || typed.trim().toLowerCase() === requireText.trim().toLowerCase()

    useEffect(() => {
        const previous = document.activeElement as HTMLElement | null
        const first = box.current?.querySelector<HTMLElement>(requireText ? 'input' : 'button')

        first?.focus()

        return () => previous?.focus()
    }, [requireText])

    useEffect(() => {
        function onKeyDown(event: globalThis.KeyboardEvent) {
            if (event.key === 'Escape') {
                event.stopPropagation()
                if (!busy) onCancel()
                return
            }

            if (event.key !== 'Tab') return

            const items = [...box.current!.querySelectorAll<HTMLElement>(FOCUSABLE)]
            const first = items[0]
            const last = items.at(-1)!

            if (event.shiftKey && document.activeElement === first) {
                event.preventDefault()
                last.focus()
            } else if (!event.shiftKey && document.activeElement === last) {
                event.preventDefault()
                first.focus()
            }
        }

        document.addEventListener('keydown', onKeyDown)

        return () => document.removeEventListener('keydown', onKeyDown)
    }, [busy, onCancel])

    return (
        <div className={styles.overlay}>
            <dialog ref={box} open className={styles.dialog} role="alertdialog" aria-modal="true" aria-labelledby={titleId} aria-describedby={bodyId}>
                <h2 id={titleId}>{title}</h2>

                <div id={bodyId} className={styles.body}>{children}</div>

                {requireText && (
                    <label className={styles.confirmField} htmlFor={inputId}>
                        <span>Para confirmar, escribe <strong>{requireText}</strong></span>
                        <input
                            id={inputId}
                            value={typed}
                            autoComplete="off"
                            onChange={event => setTyped(event.target.value)}
                        />
                    </label>
                )}

                <Notice error>{error}</Notice>

                <div className={styles.actions}>
                    <Button onClick={onCancel} disabled={busy}>Cancelar</Button>
                    <Button variant="danger" disabled={!confirmed || busy} aria-busy={busy} onClick={() => run(onConfirm)}>
                        {busy ? 'Procesando…' : confirmLabel}
                    </Button>
                </div>
            </dialog>
        </div>
    )
}
