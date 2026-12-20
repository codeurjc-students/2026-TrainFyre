import { classNames } from '../styles/classNames'
import styles from './Notice.module.css'

import type { ReactNode } from 'react'

interface NoticeProps {
    readonly children?: ReactNode
    readonly error?: boolean
    /** Confirma una acción completada: una marca de verificación se traza junto al texto. */
    readonly success?: boolean
}

export function Notice({ children, error = false, success = false }: NoticeProps) {
    if (!children) return null

    const done = success && !error

    return (
        <div className={classNames(styles.notice, error && styles.error, done && styles.success)} role={error ? 'alert' : 'status'}>
            {done && (
                <svg className={styles.check} viewBox="0 0 16 16" aria-hidden="true" focusable="false">
                    <path d="M3 8.5 6.5 12 13 4.5" pathLength="1" />
                </svg>
            )}
            {children}
        </div>
    )
}
