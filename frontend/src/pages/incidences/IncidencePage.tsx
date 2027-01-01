import { useEffect, useId, useState } from 'react'
import { Link } from 'react-router'

import { api, loadIncidence, notifySuccess } from '../../api'
import { HoldButton } from '../../components/HoldButton'
import { Heading } from '../../components/Heading'
import { LinePlate } from '../../components/LineChoice'
import { LinkedText } from '../../components/LinkedText'
import { Retry } from '../../components/Retry'
import { SeverityMark } from '../../components/network/SeverityMark'
import { Button, ButtonLink } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { IncidenceDetailSkeleton, InlineSkeleton, Loading } from '../../components/ui/Skeleton'
import { useIsAdmin } from '../../hooks/useAuth'
import { useGoBack } from '../../hooks/useGoBack'
import { useNetworksOf } from '../../hooks/useMapCatalog'
import { useResource } from '../../hooks/useResource'
import {
    causeLabels,
    dayShare,
    describeNetwork,
    displayName,
    elapsedLabel,
    FROM_APP,
    incidenceTitle,
    mapShare,
    severityLabels,
    startLabel,
    timingLabel,
    untilLabel,
} from '../../model'
import shared from '../../styles/shared.module.css'
import { IncidenceEditor } from './IncidenceEditor'
import { classNames } from '../../styles/classNames'
import styles from './Incidences.module.css'

import type { ReactNode } from 'react'
import type { Incidence, NetworkDescription, NetworkLine, TransportMap } from '../../model'

interface IncidencePageProps {
    readonly id: string
    readonly edit?: boolean
}

interface IncidenceDetailProps {
    readonly item: Incidence
    readonly maps: TransportMap[]
    /** The names of the map and the lines have not arrived yet. */
    readonly namesLoading?: boolean
    /** Only for administration: actions and the identifier, which is no use to a rider. */
    readonly actions?: ReactNode
    readonly identifier?: string
}

function IncidenceDetail({ item, maps, namesLoading = false, actions, identifier }: IncidenceDetailProps) {
    const network = describeNetwork(item.affectedNetwork, maps)

    const { severity } = item.classification
    const instant = item.occurrence.duration === 'PT0S'
    const name = displayName(item.description.name)
    const title = incidenceTitle(network.lines.map(line => line.label), name)

    useEffect(() => {
        if (!namesLoading) document.title = `${title} · TrainFyre`
    }, [namesLoading, title])

    return (
        <div className={shared.stack}>
            <section className={classNames(styles.verdict, styles[`tone-${severity}`])} aria-label="Veredicto">
                <SeverityMark kind={severity} size={44} />
                <div className={styles.verdictText}>
                    <h1>
                        <span className={styles.severity}>{severityLabels[severity]}.</span>{' '}
                        {name}
                    </h1>
                    {!instant && <p className={styles.until}>{timingLabel(item, network.map)}</p>}
                </div>
                <AffectedLines lines={network.lines} loading={namesLoading} />
                {actions && <div className={styles.actions}>{actions}</div>}
            </section>

            <Card as="article">
                <h2>Qué está ocurriendo</h2>
                <p className={shared.preserve}><LinkedText>{item.description.summary}</LinkedText></p>
                <dl className={styles.facts}>
                    {identifier && <><dt>Identificador</dt><dd>{identifier}</dd></>}
                    <dt>Red</dt><dd>{namesLoading ? <InlineSkeleton /> : network.mapName}</dd>
                    <dt>Causa</dt><dd>{causeLabels[item.classification.cause]}</dd>
                    <dt>Desde</dt><dd>{startLabel(item, network.map)}</dd>
                    <dt>Hasta</dt><dd>{untilLabel(item, network.map)}</dd>
                    <dt>Duración</dt><dd>{elapsedLabel(item, network.map)}</dd>
                    {severity !== 'INFORMATIONAL' && <Impact item={item} network={network} loading={namesLoading} />}
                </dl>
            </Card>
        </div>
    )
}

interface ImpactProps {
    readonly item: Incidence
    readonly network: NetworkDescription
    readonly loading: boolean
}

/** How much of the map and of today it takes, when it is known. A notice has none, because it does not affect the service. */
function Impact({ item, network, loading }: ImpactProps) {
    const ofMap = loading ? <InlineSkeleton /> : mapShare(network)
    const ofDay = dayShare(item, network.map)

    return (
        <>
            {ofMap && <><dt>Parte del mapa</dt><dd>{ofMap}</dd></>}
            {ofDay && <><dt>Parte del día</dt><dd>{ofDay}</dd></>}
        </>
    )
}

/** The most plates that are shown at first: about four rows on a phone. */
const FIRST_PLATES = 24

interface AffectedLinesProps {
    readonly lines: NetworkDescription['lines']
    readonly loading: boolean
}

/** The plates of the affected lines. When a whole network is affected, the first ones and a button for the rest. */
function AffectedLines({ lines, loading }: AffectedLinesProps) {
    const [open, setOpen] = useState(false)
    const listId = useId()

    return (
        <div className={styles.lines}>
            <ul id={listId} className={styles.plates} aria-label="Líneas afectadas">
                {(open ? lines : lines.slice(0, FIRST_PLATES)).map(({ externalId, label, line }) => (
                    <li key={externalId}><AffectedLine label={label} line={line} loading={loading} /></li>
                ))}
            </ul>

            {lines.length > FIRST_PLATES && (
                <Button aria-expanded={open} aria-controls={listId} onClick={() => setOpen(!open)}>
                    {open ? 'Ver menos líneas' : `Ver las ${lines.length} líneas`}
                </Button>
            )}
        </div>
    )
}

interface AffectedLineProps {
    readonly label: string
    readonly line: NetworkLine | undefined
    readonly loading: boolean
}

/** An affected line: its readable plate, the label if its name is not known yet, or a placeholder while it arrives. */
function AffectedLine({ label, line, loading }: AffectedLineProps) {
    if (loading) return <InlineSkeleton width="3rem" />
    if (line) return <LinePlate line={line} />

    return <span className={styles.lineTag}>{`Línea ${label}`}</span>
}

const LIST = '/incidencias'

export function IncidencePage({ id, edit = false }: IncidencePageProps) {
    const { fromApp, goBack } = useGoBack()
    const admin = useIsAdmin()
    const resource = useResource(`incidence:${id}`, signal => loadIncidence(id, signal))
    const network = useNetworksOf(resource.data ? [resource.data.affectedNetwork] : [])

    if (resource.loading) {
        return (
            <Loading label="Cargando incidencia…">
                <IncidenceDetailSkeleton />
            </Loading>
        )
    }

    if (resource.error) {
        return (
            <>
                <h1 className="sr-only">Incidencia</h1>
                <Retry error={resource.error} retry={resource.reload} missing={resource.missing} back={{ to: LIST, label: 'Ver todas las incidencias' }} />
            </>
        )
    }
    if (!resource.data) return null

    const item = resource.data

    async function remove() {
        await api.deleteIncidence(id)
        notifySuccess('Incidencia eliminada.')
        goBack(LIST)
    }

    return (
        <>
            {fromApp
                ? <button type="button" className={styles.back} onClick={() => goBack(LIST)}>← Volver</button>
                : <Link className={styles.back} to={LIST}>← Ver todas las incidencias</Link>}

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
                            <ButtonLink variant="primary" to={`/incidencias/${id}/editar`} state={FROM_APP}>Editar</ButtonLink>
                            <HoldButton onConfirm={remove}>Eliminar</HoldButton>
                        </>
                    ) : undefined}
                />
            )}
        </>
    )
}
