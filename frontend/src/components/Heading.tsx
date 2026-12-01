import shared from '../styles/shared.module.css'
import styles from './Heading.module.css'

import type { ReactNode } from 'react'

interface HeadingProps {
    readonly title: string
    readonly children?: ReactNode
    readonly actions?: ReactNode
}

export function Heading({ title, children, actions }: HeadingProps) {
    return (
        <div className={styles.heading}>
            <div className={styles.text}>
                <h1>{title}</h1>
                {children && <p className={styles.lead}>{children}</p>}
            </div>
            {actions && <div className={shared.actions}>{actions}</div>}
        </div>
    )
}
