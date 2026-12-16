import { useId, useState } from 'react'

import { Button } from '../ui/Button'
import { Chevron } from './Chevron'
import styles from './ContextBar.module.css'

import type { ReactNode } from 'react'

interface ContextBarProps {
    /** De qué habla la página: el mapa, y la línea si hay una. */
    readonly subject: string
    /** El periodo que se ve, en palabras. */
    readonly period: string
    readonly canNext: boolean
    readonly onStep: (steps: -1 | 1) => void
    /** Los controles que se abren con «Cambiar»: mapa, línea, tamaño y fecha. */
    readonly children: ReactNode
}

/**
 * La barra que se queda pegada arriba en el móvil: dice qué se mira, deja pasar de periodo y abre el resto de
 * controles. Así, mire donde mire en la página, se sabe qué es y se puede cambiar sin volver arriba.
 */
export function ContextBar({ subject, period, canNext, onStep, children }: ContextBarProps) {
    const [open, setOpen] = useState(false)
    const panel = useId()

    return (
        <div className={styles.bar}>
            <div className={styles.row}>
                <button type="button" className={styles.step} aria-label="Periodo anterior" onClick={() => onStep(-1)}>
                    <Chevron direction="left" />
                </button>
                <button type="button" className={styles.context} aria-expanded={open} aria-controls={panel} aria-label={`Cambiar mapa, línea o periodo. Ahora: ${subject}, ${period}`} onClick={() => setOpen(value => !value)}>
                    <span className={styles.text}>
                        <span className={styles.subject}>{subject}</span>
                        <output className={styles.period}>{period}</output>
                    </span>
                    <Chevron direction={open ? 'up' : 'down'} />
                </button>
                <button type="button" className={styles.step} aria-label="Periodo siguiente" disabled={!canNext} onClick={() => onStep(1)}>
                    <Chevron direction="right" />
                </button>
            </div>
            <div id={panel} className={styles.panel} hidden={!open}>
                {open && (
                    <>
                        {children}
                        <Button onClick={() => setOpen(false)}>Ver las estadísticas</Button>
                    </>
                )}
            </div>
        </div>
    )
}
