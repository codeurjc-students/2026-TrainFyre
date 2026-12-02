import { classNames } from '../styles/classNames'
import styles from './Notice.module.css'

import type { ReactNode } from 'react'

interface NoticeProps {
    readonly children?: ReactNode
    readonly error?: boolean
}

export function Notice({ children, error = false }: NoticeProps) {
    if (!children) return null

    return (
        <div className={classNames(styles.notice, error && styles.error)} role={error ? 'alert' : 'status'}>
            {children}
        </div>
    )
}
