import { Link, useNavigate } from 'react-router'

import { api, loadIncidence, loadNetwork, notify } from '../../api'
import { Action } from '../../components/Action'
import { Heading } from '../../components/Heading'
import { Retry } from '../../components/Retry'
import { StatusBlock } from '../../components/StatusBlock'
import { SeverityBadge } from '../../components/ui/Badge'
import { ButtonLink } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { useIsAdmin } from '../../hooks/useAuth'
import { useResource } from '../../hooks/useResource'
import {
    causeLabels,
    describeNetwork,
    displayDate,
    durationLabel,
} from '../../model'
import shared from '../../styles/shared.module.css'
import { IncidenceEditor } from './IncidenceEditor'
import styles from './Incidences.module.css'

import type { Incidence, TransportMap } from '../../model'

interface IncidencePageProps {
    readonly id: string
    readonly edit?: boolean
}

function IncidenceDetail({ item, maps }: { readonly item: Incidence, readonly maps: TransportMap[] }) {
    const network = describeNetwork(item.affectedNetwork, maps)

    return (
        <div className={shared.detailGrid}>
            <Card as="article">
                <SeverityBadge severity={item.classification.severity} />
                <h2>Qué está ocurriendo</h2>
                <p className={shared.preserve}>{item.description.summary}</p>
                <dl className={styles.facts}>
                    <dt>Causa</dt><dd>{causeLabels[item.classification.cause]}</dd>
                    <dt>Fecha</dt><dd>{displayDate(item.occurrence.timestamp)}</dd>
                    <dt>Duración / retraso previsto</dt><dd>{durationLabel(item.occurrence.duration)}</dd>
                </dl>
            </Card>
            <Card as="aside">
                <h2>Red afectada</h2>
                <p className={styles.mapTitle}>{network.mapName}</p>
                <div className={styles.lines}>
                    {network.lines.map(({ externalId, label, line }) => (
                        <span
                            className={styles.lineTag}
                            key={externalId}
                            style={line ? { background: `#${line.color}`, color: `#${line.textColor}`, borderColor: `#${line.color}` } : undefined}
                        >
                            {line ? label : `Línea ${label}`}
                        </span>
                    ))}
                </div>
            </Card>
        </div>
    )
}

export function IncidencePage({ id, edit = false }: IncidencePageProps) {
    const navigate = useNavigate()
    const admin = useIsAdmin()
    const network = useResource('network', loadNetwork)
    const resource = useResource(
        `incidence:${id}:${admin}`,
        signal => loadIncidence(id, admin, signal),
    )

    if (resource.loading) return <StatusBlock>Cargando incidencia…</StatusBlock>
    if (resource.error) return <Retry error={resource.error} retry={resource.reload} />
    if (!resource.data) return null

    const item = resource.data

    async function remove() {
        if (!globalThis.confirm(`¿Eliminar "${item.description.name}"? Esta acción no se puede deshacer.`)) return

        await api.deleteIncidence(id)
        notify('Incidencia eliminada.')
        navigate('/incidencias')
    }

    return (
        <>
            <Link className={styles.back} to="/incidencias">← Volver a incidencias</Link>

            <Heading
                title={edit ? 'Editar incidencia' : item.description.name}
                actions={!edit && admin ? (
                    <>
                        <ButtonLink variant="primary" to={`/incidencias/${id}/editar`}>Editar</ButtonLink>
                        <Action danger onClick={remove}>Eliminar</Action>
                    </>
                ) : undefined}
            >
                {edit ? 'Actualiza los datos publicados.' : `Identificador: ${id}`}
            </Heading>

            {edit ? <IncidenceEditor initial={item} /> : <IncidenceDetail item={item} maps={network.data ?? []} />}
        </>
    )
}
