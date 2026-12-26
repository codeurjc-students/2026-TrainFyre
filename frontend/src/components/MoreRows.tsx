import { useEffect, useRef } from 'react'

import { Button } from './ui/Button'
import styles from './MoreRows.module.css'

import type { RefObject } from 'react'

interface MoreRowsProps {
    /** The rows of the table, to take the focus to the first new one. */
    readonly body: RefObject<HTMLTableSectionElement | null>
    readonly shown: number
    readonly total: number
    /** Shows the next ones under the ones already seen. */
    readonly onMore: () => void
}

/** The foot of a table that does not show everything: how much is seen and the button to add more. */
export function MoreRows({ body, shown, total, onMore }: MoreRowsProps) {
    /** The first of the rows just asked for: the focus goes there, because the button moves down or disappears. */
    const firstNew = useRef<number>(undefined)

    useEffect(() => {
        if (firstNew.current === undefined) return

        body.current?.rows[firstNew.current]?.querySelector('a')?.focus({ preventScroll: true })
        firstNew.current = undefined
    }, [body, shown])

    if (shown >= total) return null

    return (
        <div className={styles.more}>
            <span>Mostrando {shown} de {total}</span>
            <Button onClick={() => { firstNew.current = shown; onMore() }}>Más resultados</Button>
        </div>
    )
}
