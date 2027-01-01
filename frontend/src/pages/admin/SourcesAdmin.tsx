import { loadSources } from '../../api'
import { Freshness } from '../../components/Freshness'
import { Heading } from '../../components/Heading'
import { Retry } from '../../components/Retry'
import { MarkBadge } from '../../components/ui/Badge'
import { Button } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { Loading, TableRowsSkeleton } from '../../components/ui/Skeleton'
import { useResource } from '../../hooks/useResource'
import { sourceGroups, sourcesHeadline } from '../../model'
import shared from '../../styles/shared.module.css'
import { AdminNav } from './AdminNav'
import styles from './SourcesAdmin.module.css'

import type { MarkKind } from '../../components/network/SeverityMark'
import type { SourceRow, SourceState } from '../../model'

const STATES: Record<SourceState, { readonly mark: MarkKind, readonly word: string }> = {
    OK: { mark: 'OK', word: 'Al día' },
    REVIEW: { mark: 'MODERATE', word: 'Revisar' },
    FAILING: { mark: 'HIGH', word: 'Falla' },
}

function Source({ name, content, state, age, reason, note }: SourceRow) {
    const { mark, word } = STATES[state]

    return (
        <li className={styles.source}>
            <div>
                <strong className={styles.name}>{name}</strong>
                <span className={shared.muted}>{content}</span>
            </div>
            <div><MarkBadge kind={mark}>{word}</MarkBadge></div>
            <p className={styles.fact}>{age}</p>
            {(reason || note) && <p className={styles.fact}>{reason && <strong>{reason}</strong>} {note}</p>}
        </li>
    )
}

/** Where the data comes from and whether it goes on arriving. It is only to read: nothing can be changed here. */
export function SourcesAdmin() {
    const { data, error, loading, updatedAt, refreshing, refreshError, reload } = useResource('sources', loadSources, { keepPrevious: true })

    function body() {
        if (loading) {
            return (
                <Loading label="Cargando las fuentes…">
                    <Card flush><TableRowsSkeleton /></Card>
                </Loading>
            )
        }

        if (!data || !updatedAt) return <Retry error={error} retry={reload} />

        // As it was when it arrived: with the clock, a page left open would say that everything has stopped.
        const groups = sourceGroups(data, updatedAt)

        return (
            <>
                <Freshness updatedAt={updatedAt} refreshing={refreshing} failed={refreshError} retry={reload} />
                <h2 className={styles.headline}>{sourcesHeadline(groups)}</h2>
                {groups.map(({ provider, name, rows }) => (
                    <Card key={provider} flush as="section">
                        <h3 className={styles.provider}>{name}</h3>
                        <ul className={styles.sources}>
                            {rows.map(row => <Source key={row.kind} {...row} />)}
                        </ul>
                    </Card>
                ))}
            </>
        )
    }

    return (
        <div className={shared.stack}>
            <AdminNav />
            <Heading title="Fuentes de datos" actions={<Button onClick={reload}>Actualizar</Button>}>
                De dónde salen los datos de TrainFyre y si siguen llegando.
            </Heading>
            {body()}
        </div>
    )
}
