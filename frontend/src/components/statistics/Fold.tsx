import { useDisclosure } from '../../hooks/useDisclosure'
import { Chevron } from './Chevron'
import styles from './Fold.module.css'

import type { ReactNode } from 'react'

interface FoldProps {
    /** The question that the section answers: «¿Cuándo empiezan?». */
    readonly title: string
    /** A line with the essence of the answer, visible even if the section is closed. */
    readonly hint?: string
    readonly defaultOpen?: boolean
    readonly children: ReactNode
}

/** A folding section: the content is only mounted (and requests its data) when it is opened. */
export function Fold({ title, hint, defaultOpen = false, children }: FoldProps) {
    const { open, panelId, toggle } = useDisclosure(defaultOpen)

    return (
        <section className={styles.fold}>
            <h2 className={styles.title}>
                <button type="button" className={styles.header} aria-expanded={open} aria-controls={panelId} onClick={toggle}>
                    <span className={styles.text}>
                        <span className={styles.name}>{title}</span>
                        {hint && <span className={styles.hint}>{hint}</span>}
                    </span>
                    <Chevron direction="down" turned={open} />
                </button>
            </h2>
            <div id={panelId} className={styles.panel} hidden={!open}>
                {open && <div className="reveal">{children}</div>}
            </div>
        </section>
    )
}
