import { useState } from 'react'
import { Link } from 'react-router'

import { clearMapCache, loadIncidences } from '../api'
import { MapSearch } from '../components/MapSearch'
import { LinePanel } from '../components/network/LinePanel'
import { NetworkDiagram } from '../components/network/NetworkDiagram'
import { Notice } from '../components/Notice'
import { DiagramSkeleton, FieldSkeleton, LinePanelsSkeleton, Loading, PendingText } from '../components/ui/Skeleton'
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

/** El estado de una carga que llega por su cuenta. */
interface Zone<T> {
    readonly data?: T
    readonly loading: boolean
    readonly error: string
    readonly reload: () => void
}

interface NetworkViewProps {
    readonly maps: TransportMapSummary[] | undefined
    readonly catalog: Zone<TransportMapSummary[]> & { readonly loadingMore: boolean }
    readonly currentId: string | undefined
    readonly detail: Zone<TransportMap>
    readonly incidences: Zone<Incidence[]>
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

interface PanelListProps {
    readonly statuses: LineStatus[]
    readonly mineIds: ReadonlySet<number>
    readonly signedIn: boolean
}

/** Las filas de paneles de las líneas, ya conocido su estado. */
function PanelList({ statuses, mineIds, signedIn }: PanelListProps) {
    const mine = bySeverity(statuses.filter(status => mineIds.has(status.line.id)))
    const others = bySeverity(statuses.filter(status => !mineIds.has(status.line.id)))
    const affectedOthers = others.filter(status => status.severity)
    const quiet = others.filter(status => !status.severity)

    return (
        <>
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
        </>
    )
}

interface LinesViewProps {
    readonly catalog: Zone<TransportMapSummary[]>
    readonly detail: Zone<TransportMap>
    readonly incidences: Zone<Incidence[]>
    readonly statuses: LineStatus[]
    readonly mineIds: ReadonlySet<number>
    readonly signedIn: boolean
}

/**
 * Paneles a un lado y esquema al otro. Cada zona se pinta en cuanto tiene sus datos: los paneles esperan al
 * mapa y a las incidencias; el esquema, solo al mapa (en gris hasta conocer el estado). Los esqueletos viven
 * siempre en el mismo sitio del árbol: al llegar el mapa no se reinician ni se mueve nada.
 */
function LinesView({ catalog, detail, incidences, statuses, mineIds, signedIn }: LinesViewProps) {
    const failure = [catalog, detail].find(zone => zone.error)

    if (failure) return <div className={styles.status}><Retry error={failure.error} retry={failure.reload} /></div>

    const map = detail.data
    const panelsPending = !map || (!incidences.data && !incidences.error)

    return (
        <>
            <section className={styles.rail} aria-label="Estado de las líneas">
                {panelsPending && (
                    <Loading label={map ? 'Cargando el estado de las líneas…' : 'Cargando las líneas…'}>
                        <LinePanelsSkeleton />
                    </Loading>
                )}
                {!panelsPending && incidences.error && <Retry error={incidences.error} retry={incidences.reload} />}
                {!panelsPending && !incidences.error && <PanelList statuses={statuses} mineIds={mineIds} signedIn={signedIn} />}
            </section>

            <section className={styles.diagram} aria-label="Esquema de la red">
                {map ? (
                    <NetworkDiagram name={map.name} statuses={bySeverity(statuses)} mine={mineIds} neutral={!incidences.data} />
                ) : (
                    <Loading label="Cargando el esquema…">
                        <DiagramSkeleton />
                    </Loading>
                )}
            </section>
        </>
    )
}

function NetworkView({ maps, catalog, currentId, detail, incidences, subscriptions, now, onChoose, onRefresh }: NetworkViewProps) {
    const signedIn = subscriptions !== undefined
    const map = detail.data
    const mineIds = subscribedLineIds(subscriptions ?? [])
    // Hasta que llegan las incidencias no se afirma nada del estado: los estados salen todos sin incidencia
    // pero el esquema se pinta en gris y los paneles son un esqueleto.
    const statuses = map ? lineStatuses(map, incidences.data ?? [], now) : []
    const mine = statuses.filter(status => mineIds.has(status.line.id))
    const failed = catalog.error || detail.error

    return (
        <div className={styles.page}>
            <header className={styles.head}>
                <h1>{signedIn ? 'Tus líneas hoy' : 'Estado de la red'}</h1>
                {/* El resumen reserva su sitio desde el principio: al llegar el texto, nada se desplaza. */}
                {!failed && (
                    <p className={styles.summary}>
                        {map && incidences.data
                            ? summaryOf(mine, statuses, signedIn)
                            : <PendingText>Comprobando el estado de las líneas…</PendingText>}
                    </p>
                )}
                <p className={styles.meta}>
                    <span>Actualizado a las {timeLabel(now)}</span>
                    <button type="button" className={styles.refresh} onClick={onRefresh}>Actualizar</button>
                </p>

                {catalog.loading && (
                    <div className={styles.chooser}>
                        <Loading label="Cargando los mapas…">
                            <FieldSkeleton />
                        </Loading>
                    </div>
                )}

                {maps && maps.length > 1 && (
                    <div className={styles.chooser}>
                        <MapSearch
                            label="Mapa"
                            maps={maps}
                            loadingMore={catalog.loadingMore}
                            selectedId={currentId}
                            onSelect={choice => choice && onChoose(choice.id)}
                        />
                    </div>
                )}
            </header>

            <LinesView
                catalog={catalog}
                detail={detail}
                incidences={incidences}
                statuses={statuses}
                mineIds={mineIds}
                signedIn={signedIn}
            />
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
    const { catalog, maps, current } = useChosenMap(chosenId)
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

    if (!catalog.loading && !catalog.error && !maps?.length) {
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
            catalog={{ ...catalog, loadingMore: catalog.loadingMore }}
            currentId={current?.id}
            detail={detail}
            incidences={incidences}
            subscriptions={session?.user.alertSubscriptions}
            now={now}
            onChoose={choose}
            onRefresh={refresh}
        />
    )
}
