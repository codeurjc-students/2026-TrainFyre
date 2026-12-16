import { useId, useState } from 'react'

import { Chevron } from './Chevron'
import styles from './Fold.module.css'

import type { ReactNode } from 'react'

interface FoldProps {
    /** La pregunta que responde la sección: «¿Cuándo empiezan?». */
    readonly title: string
    /** Una línea con lo esencial de la respuesta, visible aunque la sección esté cerrada. */
    readonly hint?: string
    readonly defaultOpen?: boolean
    readonly children: ReactNode
}

/** Una sección que se pliega: el contenido solo se monta (y pide sus datos) cuando se abre. */
export function Fold({ title, hint, defaultOpen = false, children }: FoldProps) {
    const [open, setOpen] = useState(defaultOpen)
    const panel = useId()

    return (
        <section className={styles.fold}>
            <h2 className={styles.title}>
                <button type="button" className={styles.header} aria-expanded={open} aria-controls={panel} onClick={() => setOpen(value => !value)}>
                    <span className={styles.text}>
                        <span className={styles.name}>{title}</span>
                        {hint && <span className={styles.hint}>{hint}</span>}
                    </span>
                    <Chevron direction={open ? 'up' : 'down'} />
                </button>
            </h2>
            <div id={panel} className={styles.panel} hidden={!open}>
                {open && children}
            </div>
        </section>
    )
}
