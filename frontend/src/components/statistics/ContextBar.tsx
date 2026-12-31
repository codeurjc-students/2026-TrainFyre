import { useDisclosure } from '../../hooks/useDisclosure'
import { Button } from '../ui/Button'
import { Chevron } from './Chevron'
import styles from './ContextBar.module.css'

import type { ReactNode } from 'react'

interface ContextBarProps {
    /** What the page is about: the map, and the line if there is one. */
    readonly subject: string
    /** The period on screen, in words. */
    readonly period: string
    /** Go to the period before or after; nothing if there is none with statistics. */
    readonly onPrevious?: () => void
    readonly onNext?: () => void
    /** The controls that open with «Cambiar»: map, line, size and date. */
    readonly children: ReactNode
}

/**
 * The bar that sticks to the top on phones: it says what is being looked at, lets the period be changed and opens the
 * other controls. This way, anywhere in the page, one knows what it is and can change it without going back to the
 * top.
 */
export function ContextBar({ subject, period, onPrevious, onNext, children }: ContextBarProps) {
    const { open, panelId, toggle, close } = useDisclosure()

    return (
        <div className={styles.bar}>
            <div className={styles.row}>
                <button type="button" className={styles.step} aria-label="Periodo anterior" disabled={!onPrevious} onClick={onPrevious}>
                    <Chevron direction="left" />
                </button>
                <button type="button" className={styles.context} aria-expanded={open} aria-controls={panelId} aria-label={`Cambiar mapa, línea o periodo. Ahora: ${subject} ${period}`} onClick={toggle}>
                    <span className={styles.text}>
                        <span className={styles.subject}>{subject}</span>{' '}
                        <output className={styles.period}>{period}</output>
                    </span>
                    <Chevron direction="down" turned={open} />
                </button>
                <button type="button" className={styles.step} aria-label="Periodo siguiente" disabled={!onNext} onClick={onNext}>
                    <Chevron direction="right" />
                </button>
            </div>
            <div id={panelId} className={styles.panel} hidden={!open}>
                {open && (
                    <div className={`${styles.content} reveal`}>
                        {children}
                        <Button onClick={close}>Ver las estadísticas</Button>
                    </div>
                )}
            </div>
        </div>
    )
}
