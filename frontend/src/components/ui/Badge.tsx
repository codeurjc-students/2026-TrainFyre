import { severityLabels } from '../../model'
import { SeverityMark } from '../network/SeverityMark'
import styles from './Badge.module.css'

import type { ReactNode } from 'react'
import type { Severity } from '../../model'

export function Badge({ children }: { readonly children: ReactNode }) {
    return <span className={styles.badge}>{children}</span>
}

/** Etiqueta de gravedad: color, marca y palabra, nunca solo color. */
export function SeverityBadge({ severity }: { readonly severity: Severity }) {
    return (
        <span className={`${styles.badge} ${styles[severity]}`}>
            <SeverityMark kind={severity} size={16} />
            {severityLabels[severity]}
        </span>
    )
}
