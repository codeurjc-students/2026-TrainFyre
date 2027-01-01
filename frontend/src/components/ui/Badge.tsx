import { severityLabels } from '../../model'
import { classNames } from '../../styles/classNames'
import { SeverityMark } from '../network/SeverityMark'
import styles from './Badge.module.css'

import type { ReactNode } from 'react'
import type { Severity } from '../../model'
import type { MarkKind } from '../network/SeverityMark'

export function Badge({ children }: { readonly children: ReactNode }) {
    return <span className={styles.badge}>{children}</span>
}

interface MarkBadgeProps {
    readonly kind: MarkKind
    readonly children: ReactNode
}

/** Color, mark and word, never only color. */
export function MarkBadge({ kind, children }: MarkBadgeProps) {
    return (
        <span className={classNames(styles.badge, styles[kind])}>
            <SeverityMark kind={kind} size={16} />
            {children}
        </span>
    )
}

export function SeverityBadge({ severity }: { readonly severity: Severity }) {
    return <MarkBadge kind={severity}>{severityLabels[severity]}</MarkBadge>
}
