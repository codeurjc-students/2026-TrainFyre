import { useState } from 'react'
import { Link } from 'react-router'

import { clearMapCache, loadIncidences } from '../api'
import { MapSearch } from '../components/MapSearch'
import { LinePanel } from '../components/network/LinePanel'
import { NetworkDiagram } from '../components/network/NetworkDiagram'
import { Notice } from '../components/Notice'
import { StatusBlock } from '../components/StatusBlock'
import { Card } from '../components/ui/Card'
import { Retry } from '../components/Retry'
import { useAuth } from '../hooks/useAuth'
import { useMap, useMapSummaries } from '../hooks/useMapCatalog'
import { useResource } from '../hooks/useResource'
import { rememberMap, rememberedMap } from '../lib/browser'
import { bySeverity, lineStatuses, subscribedLineIds, timeLabel } from '../model'
import shared from '../styles/shared.module.css'
import styles from './Home.module.css'

import type { Incidence, LineStatus, Subscription, TransportMap, TransportMapSummary } from '../model'

interface NetworkViewProps {
    readonly maps: TransportMapSummary[]
    readonly loadingMore: boolean
    readonly currentId: string
    readonly detail: { data?: TransportMap, error: string, reload: () => void }
    readonly incidences: Incidence[]
    readonly subscriptions: Subscription[] | undefined
    readonly now: Date
    readonly onChoose: (id: string) => void
    readonly onRefresh: () => void
}

/** La primera respuesta de la pantalla: ¿van bien mis líneas? */
function summaryOf(mine: LineStatus[], all: LineStatus[], signedIn: boolean): string {
    const scope = signedIn && mine.length ? mine : all
    const affected = scope.filter(status => status.severity).length
    const subject = signedIn && mine.length ? 'tus líneas' : 'la red'

    if (affected === 0) return `Ninguna incidencia vigente en ${subject}.`

    return affected === 1
        ? `1 línea de ${subject} tiene una incidencia vigente.`
        : `${affected} líneas de ${subject} tienen incidencias vigentes.`
}

function Invite({ signedIn }: { readonly signedIn: boolean }) {
    return signedIn ? (
        <Notice>
            Todavía no sigues ninguna línea. Crea una alerta desde <Link to="/cuenta">tu cuenta</Link> para
            verla aquí. El aviso por correo aún no está activo: la alerta queda guardada.
        </Notice>
    ) : (
        <Notice>
            <Link to="/registro">Crea una cuenta</Link> para elegir tus líneas y guardar alertas, o{' '}
            <Link to="/acceso">accede</Link> si ya tienes una.
        </Notice>
    )
}

interface LinesProps {
    readonly name: string
    readonly statuses: LineStatus[]
    readonly mineIds: ReadonlySet<number>
    readonly signedIn: boolean
}

/** El estado de las líneas de un mapa: paneles a un lado y esquema al otro. */
function Lines({ name, statuses, mineIds, signedIn }: LinesProps) {
    const mine = bySeverity(statuses.filter(status => mineIds.has(status.line.id)))
    const others = bySeverity(statuses.filter(status => !mineIds.has(status.line.id)))
    const affectedOthers = others.filter(status => status.severity)
    const quiet = others.filter(status => !status.severity)

    return (
        <>
            <section className={styles.rail} aria-label="Estado de las líneas">
                {mine.length > 0 && (
                    <>
                        <h2>Mis líneas</h2>
                        <div className={styles.list}>
                            {mine.map(status => (
                                <LinePanel key={status.line.id} status={status} compact={!status.severity} />
                            ))}
                        </div>
                    </>
                )}

                {affectedOthers.length > 0 && (
                    <>
                        <h2>{mine.length > 0 ? 'Otras líneas con incidencias' : 'Líneas con incidencias'}</h2>
                        <div className={styles.list}>
                            {affectedOthers.map(status => <LinePanel key={status.line.id} status={status} />)}
                        </div>
                    </>
                )}

                {(!signedIn || mine.length === 0) && <Invite signedIn={signedIn} />}

                {quiet.length > 0 && (
                    <details className={styles.quiet}>
                        <summary className={shared.disclosure}>
                            {quiet.length === 1 ? '1 línea sin incidencias' : `${quiet.length} líneas sin incidencias`}
                        </summary>
                        <div className={styles.list}>
                            {quiet.map(status => <LinePanel key={status.line.id} status={status} compact />)}
                        </div>
                    </details>
                )}
            </section>

            <section className={styles.diagram} aria-label="Esquema de la red">
                <NetworkDiagram name={name} statuses={bySeverity(statuses)} mine={mineIds} />
            </section>
        </>
    )
}

function NetworkView({ maps, loadingMore, currentId, detail, incidences, subscriptions, now, onChoose, onRefresh }: NetworkViewProps) {
    const signedIn = subscriptions !== undefined

    const map = detail.data
    const mineIds = subscribedLineIds(subscriptions ?? [])
    const statuses = map ? lineStatuses(map, incidences, now) : []
    const mine = statuses.filter(status => mineIds.has(status.line.id))

    function body() {
        if (detail.error) return <div className={styles.status}><Retry error={detail.error} retry={detail.reload} /></div>
        if (!map) return <div className={styles.status}><StatusBlock>Cargando las líneas…</StatusBlock></div>

        return <Lines name={map.name} statuses={statuses} mineIds={mineIds} signedIn={signedIn} />
    }

    return (
        <div className={styles.page}>
            <header className={styles.head}>
                <h1>{signedIn ? 'Tus líneas hoy' : 'Estado de la red'}</h1>
                {map && <p className={styles.summary}>{summaryOf(mine, statuses, signedIn)}</p>}
                <p className={styles.meta}>
                    <span>Actualizado a las {timeLabel(now)}</span>
                    <button type="button" className={styles.refresh} onClick={onRefresh}>Actualizar</button>
                </p>

                {maps.length > 1 && (
                    <div className={styles.chooser}>
                        <MapSearch
                            label="Mapa"
                            maps={maps}
                            loadingMore={loadingMore}
                            selectedId={currentId}
                            onSelect={choice => choice && onChoose(choice.id)}
                        />
                    </div>
                )}
            </header>

            {body()}
        </div>
    )
}

/**
 * El listado de mapas y el mapa que se muestra: el recordado, o el primero. El recordado se pide por su
 * id porque puede no estar aún entre las primeras páginas del listado, que llegan poco a poco.
 */
function useChosenMap(chosenId: string | undefined) {
    const catalog = useMapSummaries()
    const wanted = useMap(chosenId)
    const waiting = chosenId !== undefined && wanted.loading
    const known = wanted.data && catalog.data?.some(candidate => candidate.id === wanted.data?.id)
    const maps = catalog.data && wanted.data && !known ? [wanted.data, ...catalog.data] : catalog.data
    const current = maps?.find(candidate => candidate.id === chosenId) ?? (waiting ? undefined : maps?.[0])

    return { catalog, maps, current, waiting }
}

export function Home() {
    const { session } = useAuth()
    const incidences = useResource('incidences', loadIncidences)
    const [now, setNow] = useState(() => new Date())
    const [chosenId, setChosenId] = useState(rememberedMap)
    const { catalog, maps, current, waiting } = useChosenMap(chosenId)
    const detail = useMap(current?.id)

    function refresh() {
        setNow(new Date())
        clearMapCache()
        catalog.reload()
        detail.reload()
        incidences.reload()
    }

    function choose(id: string) {
        setChosenId(id)
        rememberMap(id)
    }

    if (catalog.loading || incidences.loading || (waiting && !current)) {
        return <StatusBlock>Cargando la red…</StatusBlock>
    }

    const error = catalog.error || incidences.error

    if (error) return <Retry error={error} retry={refresh} />

    if (!maps?.length || !current || !incidences.data) {
        return (
            <Card as="section" narrow>
                <h1>Todavía no hay redes</h1>
                <p>Cuando se publique un mapa con sus líneas aparecerá aquí, con su estado.</p>
            </Card>
        )
    }

    return (
        <NetworkView
            maps={maps}
            loadingMore={catalog.loadingMore}
            currentId={current.id}
            detail={detail}
            incidences={incidences.data}
            subscriptions={session?.user.alertSubscriptions}
            now={now}
            onChoose={choose}
            onRefresh={refresh}
        />
    )
}
