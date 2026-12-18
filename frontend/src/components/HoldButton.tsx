import { useEffect, useId, useRef, useState } from 'react'

import { useGuardedTask } from '../hooks/useGuardedTask'
import { useMediaQuery } from '../hooks/useMediaQuery'
import { Notice } from './Notice'
import { buttonClasses } from './ui/buttonClasses'
import { classNames } from '../styles/classNames'
import styles from './HoldButton.module.css'

import type { CSSProperties, PointerEvent } from 'react'

interface HoldButtonProps {
    /** La acción, tal como se lee antes de pulsar: «Eliminar mi cuenta». */
    readonly children: string
    readonly onConfirm: () => Promise<void>
}

/** Cuánto hay que mantener pulsado, en milisegundos. */
export const HOLD_MS = 1200
/** Cuánto espera el botón una segunda pulsación después de la primera. */
export const ARMED_MS = 4000
/** Una pulsación más larga que esto es un intento de mantener: si se suelta antes de tiempo, se cancela. */
const DELIBERATE_MS = 250
const REDUCED_MOTION = '(prefers-reduced-motion: reduce)'

type Phase = 'idle' | 'holding' | 'armed'

/** Lo que dice el botón: la acción, que espera una segunda pulsación, o que ya se está procesando. */
function labelOf(busy: boolean, phase: Phase, action: string): string {
    if (busy) return 'Procesando…'

    return phase === 'armed' ? 'Pulsa otra vez para confirmar' : action
}

/**
 * Un botón para lo que no tiene vuelta atrás. Se confirma manteniéndolo pulsado: se va rellenando de rojo y, si se
 * suelta antes de llenarse, se vacía y no pasa nada. La alternativa, sin tiempos ni punteros (teclado, lectores de
 * pantalla, «reducir movimiento»), es pulsarlo dos veces seguidas: la primera lo arma y la segunda confirma.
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

        // Ya armado, la siguiente pulsación solo confirma: empezar a mantener haría perder el estado armado.
        if (reduced || busy || phase === 'armed' || event.button > 0) return

        pressedAt.current = Date.now()
        setPhase('holding')
        clearTimeout(timer.current)
        timer.current = setTimeout(() => {
            // El clic que llega al soltar no ha de contar como una pulsación más.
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
            // Si al soltar fuera del botón no llega ningún clic, la marca no ha de quedarse esperando a uno que no viene.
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
            <span className="sr-only" role="status">{phase === 'armed' ? 'Pulsa otra vez para confirmar.' : ''}</span>
            <Notice error>{error}</Notice>
        </div>
    )
}
