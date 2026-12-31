import { useEffect, useId, useRef, useState } from 'react'

import { useGuardedTask } from '../hooks/useGuardedTask'
import { useMediaQuery } from '../hooks/useMediaQuery'
import { Notice } from './Notice'
import { buttonClasses } from './ui/buttonClasses'
import { classNames } from '../styles/classNames'
import styles from './HoldButton.module.css'

import type { CSSProperties, PointerEvent } from 'react'

interface HoldButtonProps {
    /** The action, as it is read before pressing: «Eliminar mi cuenta». */
    readonly children: string
    readonly onConfirm: () => Promise<void>
}

/** How long it has to be held, in milliseconds. */
export const HOLD_MS = 1200
/** How long the button waits for a second press after the first one. */
export const ARMED_MS = 4000
/** A press longer than this is an attempt to hold: if it is released too early, it is cancelled. */
const DELIBERATE_MS = 250
const REDUCED_MOTION = '(prefers-reduced-motion: reduce)'

type Phase = 'idle' | 'holding' | 'armed'

/** What the button says: the action, that it waits for a second press, or that it is already being processed. */
function labelOf(busy: boolean, phase: Phase, action: string): string {
    if (busy) return 'Procesando…'

    return phase === 'armed' ? 'Pulsa otra vez para confirmar' : action
}

/**
 * A button for what cannot be undone. It is confirmed by holding it: it fills with red and, if it is released before
 * it is full, it empties and nothing happens. The alternative, without timing or pointers (keyboard, screen readers,
 * reduced motion), is to press it twice in a row: the first press arms it and the second confirms.
 */
export function HoldButton({ children, onConfirm }: HoldButtonProps) {
    const [phase, setPhase] = useState<Phase>('idle')
    const { busy, error, run } = useGuardedTask()
    const reduced = useMediaQuery(REDUCED_MOTION)
    const hintId = useId()
    const timer = useRef<ReturnType<typeof setTimeout>>(undefined)
    const pressedAt = useRef(0)
    const swallowClick = useRef(false)

    useEffect(() => () => clearTimeout(timer.current), [])

    function confirm() {
        clearTimeout(timer.current)
        setPhase('idle')
        run(onConfirm)
    }

    function startHold(event: PointerEvent<HTMLButtonElement>) {
        swallowClick.current = false

        // Once armed, the next press only confirms: starting to hold would lose the armed state.
        if (reduced || busy || phase === 'armed' || event.button > 0) return

        pressedAt.current = Date.now()
        setPhase('holding')
        clearTimeout(timer.current)
        timer.current = setTimeout(() => {
            // The click that arrives on release must not count as one more press.
            swallowClick.current = true
            confirm()
        }, HOLD_MS)
    }

    function endHold() {
        if (phase !== 'holding') return

        clearTimeout(timer.current)
        setPhase('idle')

        if (Date.now() - pressedAt.current >= DELIBERATE_MS) {
            swallowClick.current = true
            // If no click arrives when released outside the button, the flag must not keep waiting for one that never
            // comes.
            setTimeout(() => { swallowClick.current = false }, DELIBERATE_MS)
        }
    }

    function press() {
        if (swallowClick.current) {
            swallowClick.current = false

            return
        }

        if (busy) return
        if (phase === 'armed') return confirm()

        setPhase('armed')
        clearTimeout(timer.current)
        timer.current = setTimeout(() => setPhase('idle'), ARMED_MS)
    }

    const label = labelOf(busy, phase, children)

    return (
        <div className={styles.wrap}>
            <button
                type="button"
                className={classNames(buttonClasses({ variant: 'danger' }), styles.hold, phase === 'armed' && styles.armed)}
                disabled={busy}
                aria-busy={busy}
                aria-describedby={hintId}
                onPointerDown={startHold}
                onPointerUp={endHold}
                onPointerLeave={endHold}
                onPointerCancel={endHold}
                // Holding Enter repeats the press by itself: it would arm the button and confirm at once.
                onKeyDown={event => { if (event.repeat) event.preventDefault() }}
                onClick={press}
            >
                <span className={styles.label}>{label}</span>
                <span
                    className={classNames(styles.fill, phase === 'holding' && styles.filling)}
                    style={{ '--hold': `${HOLD_MS}ms` } as CSSProperties}
                    aria-hidden="true"
                >
                    {label}
                </span>
            </button>
            <small id={hintId} className={styles.hint}>
                {reduced ? 'Pulsa dos veces seguidas para confirmar.' : 'Mantén pulsado, o pulsa dos veces seguidas, para confirmar.'}
            </small>
            <output className="sr-only">{phase === 'armed' ? 'Pulsa otra vez para confirmar.' : ''}</output>
            <Notice error>{error}</Notice>
        </div>
    )
}
