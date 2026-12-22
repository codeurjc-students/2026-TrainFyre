import styles from './Card.module.css'

import type { ReactNode } from 'react'

interface CardProps {
    readonly as?: 'div' | 'section' | 'article' | 'aside'
    readonly narrow?: boolean
    readonly flush?: boolean
    readonly danger?: boolean
    readonly role?: 'alert'
    readonly children: ReactNode
}

/** Flat container: it separates with a thin border, never with a shadow. */
export function Card({ as: Tag = 'div', narrow, flush, danger, children, ...rest }: CardProps) {
    const className = [
        styles.card,
        narrow && styles.narrow,
        flush && styles.flush,
        danger && styles.danger,
    ].filter(Boolean).join(' ')

    return <Tag className={className} {...rest}>{children}</Tag>
}
