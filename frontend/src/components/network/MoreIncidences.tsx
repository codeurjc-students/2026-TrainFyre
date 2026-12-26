import { displayName, severityLabels } from '../../model'
import { IncidenceLink } from '../IncidenceLink'
import shared from '../../styles/shared.module.css'
import { classNames } from '../../styles/classNames'
import styles from './MoreIncidences.module.css'
import { SeverityMark } from './SeverityMark'

import type { Incidence } from '../../model'

/**
 * The less serious incidences of a panel, folded: the panel is of the most serious one, which is what matters, and the
 * others are one press away.
 */
export function MoreIncidences({ incidences }: { readonly incidences: readonly Incidence[] }) {
    if (incidences.length === 0) return null

    return (
        <details className={styles.more}>
            <summary className={classNames(shared.disclosure, styles.summary)}>
                {incidences.length === 1 ? 'Y 1 incidencia más' : `Y ${incidences.length} incidencias más`}
            </summary>
            <ul className={styles.list}>
                {incidences.map(({ id, classification: { severity }, description }) => (
                    <li key={id}>
                        <IncidenceLink id={id} className={styles.item}>
                            <SeverityMark kind={severity} size={20} />
                            <span><strong>{severityLabels[severity]}.</strong>{' '}{displayName(description.name)}</span>
                        </IncidenceLink>
                    </li>
                ))}
            </ul>
        </details>
    )
}
