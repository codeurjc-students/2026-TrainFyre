import { Link, useNavigate } from 'react-router'

import { api, loadIncidence, notifySuccess } from '../../api'
import { HoldButton } from '../../components/HoldButton'
import { Heading } from '../../components/Heading'
import { LinePlate } from '../../components/LineChoice'
import { Notice } from '../../components/Notice'
import { Retry } from '../../components/Retry'
import { SeverityMark } from '../../components/network/SeverityMark'
import { ButtonLink } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { IncidenceDetailSkeleton, InlineSkeleton, Loading } from '../../components/ui/Skeleton'
import { useIsAdmin } from '../../hooks/useAuth'
import { useNetworksOf } from '../../hooks/useMapCatalog'
import { useResource } from '../../hooks/useResource'
import {
    causeLabels,
    describeNetwork,
    displayDate,
    durationLabel,
    severityLabels,
    timingLabel,
} from '../../model'
import shared from '../../styles/shared.module.css'
import { IncidenceEditor } from './IncidenceEditor'
import { classNames } from '../../styles/classNames'
import styles from './Incidences.module.css'

import type { ReactNode } from 'react'
import type { Incidence, NetworkLine, TransportMap } from '../../model'

interface IncidencePageProps {
    readonly id: string
    readonly edit?: boolean
}

interface IncidenceDetailProps {
    readonly item: Incidence
    readonly maps: TransportMap[]
    /** Los nombres del mapa y de las líneas aún no han llegado. */
    readonly namesLoading?: boolean
    /** Solo para administración: acciones y el identificador, que no le sirve a un viajero. */
    readonly actions?: ReactNode
    readonly identifier?: string
}

function IncidenceDetail({ item, maps, namesLoading = false, actions, identifier }: IncidenceDetailProps) {
    const network = describeNetwork(item.affectedNetwork, maps)

    const { severity } = item.classification
    const instant = item.occurrence.duration === 'PT0S'

    return (
        <div className={shared.stack}>
            <section className={classNames(styles.verdict, styles[`tone-${severity}`])} aria-label="Veredicto">
                <SeverityMark kind={severity} size={44} />
                <div className={styles.verdictText}>
                    <h1>
                        <span className={styles.severity}>{severityLabels[severity]}.</span>{' '}
                        {item.description.name}
                    </h1>
                    {!instant && <p className={styles.until}>{timingLabel(item)}</p>}
                </div>
                <div className={styles.lines}>
                    {network.lines.map(({ externalId, label, line }) => (
                        <AffectedLine key={externalId} label={label} line={line} loading={namesLoading} />
                    ))}
                </div>
                {actions && <div className={styles.actions}>{actions}</div>}
            </section>

            <Card as="article">
                <h2>Qué está ocurriendo</h2>
                <p className={shared.preserve}>{item.description.summary}</p>
                <dl className={styles.facts}>
                    {identifier && <><dt>Identificador</dt><dd>{identifier}</dd></>}
                    <dt>Red</dt><dd>{namesLoading ? <InlineSkeleton /> : network.mapName}</dd>
                    <dt>Causa</dt><dd>{causeLabels[item.classification.cause]}</dd>
                    <dt>Fecha</dt><dd>{displayDate(item.occurrence.timestamp)}</dd>
                    <dt>Duración / retraso previsto</dt><dd>{durationLabel(item.occurrence.duration)}</dd>
                </dl>
            </Card>
        </div>
    )
}

interface AffectedLineProps {
    readonly label: string
    readonly line: NetworkLine | undefined
    readonly loading: boolean
}

/** Una línea afectada: su placa legible, la etiqueta si aún no se conoce su nombre, o un hueco mientras llega. */
function AffectedLine({ label, line, loading }: AffectedLineProps) {
    if (loading) return <InlineSkeleton width="3rem" />
    if (line) return <LinePlate line={line} />

    return <span className={styles.lineTag}>{`Línea ${label}`}</span>
}

export function IncidencePage({ id, edit = false }: IncidencePageProps) {
    const navigate = useNavigate()
    const admin = useIsAdmin()
    const resource = useResource(
        `incidence:${id}:${admin}`,
        signal => loadIncidence(id, admin, signal),
    )
    const network = useNetworksOf(resource.data ? [resource.data.affectedNetwork] : [])

    if (resource.loading) {
        return (
            <Loading label="Cargando incidencia…">
                <IncidenceDetailSkeleton />
            </Loading>
        )
    }

    // Si no existe, recargar no la traerá: se ofrece volver al listado.
    if (resource.missing) {
        return (
            <Card>
                <Notice error>{resource.error}</Notice>
                <ButtonLink to="/incidencias">Volver a incidencias</ButtonLink>
            </Card>
        )
    }

    if (resource.error) return <Retry error={resource.error} retry={resource.reload} />
    if (!resource.data) return null

    const item = resource.data

    async function remove() {
        await api.deleteIncidence(id)
        notifySuccess('Incidencia eliminada.')
        navigate('/incidencias')
    }

    return (
        <>
            <Link className={styles.back} to="/incidencias">← Volver a incidencias</Link>

            {edit ? (
                <>
                    <Heading title="Editar incidencia">Actualiza los datos publicados.</Heading>
                    <IncidenceEditor initial={item} />
                </>
            ) : (
                <IncidenceDetail
                    item={item}
                    maps={network.data ?? []}
                    namesLoading={network.loading}
                    identifier={admin ? id : undefined}
                    actions={admin ? (
                        <>
                            <ButtonLink variant="primary" to={`/incidencias/${id}/editar`}>Editar</ButtonLink>
                            <HoldButton onConfirm={remove}>Eliminar</HoldButton>
                        </>
                    ) : undefined}
                />
            )}
        </>
    )
}
