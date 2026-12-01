import { useState } from 'react'
import { Link } from 'react-router'

import { loadIncidences, loadNetwork } from '../api'
import { LinePanel } from '../components/network/LinePanel'
import { NetworkDiagram } from '../components/network/NetworkDiagram'
import { Notice } from '../components/Notice'
import { StatusBlock } from '../components/StatusBlock'
import { Card } from '../components/ui/Card'
import { Retry } from '../components/Retry'
import { useAuth } from '../hooks/useAuth'
import { useResource } from '../hooks/useResource'
import { bySeverity, lineStatuses, subscribedLineIds, timeLabel } from '../model'
import shared from '../styles/shared.module.css'
import styles from './Home.module.css'

import type { Incidence, LineStatus, Subscription, TransportMap } from '../model'

interface NetworkViewProps {
    readonly maps: TransportMap[]
    readonly incidences: Incidence[]
    readonly subscriptions: Subscription[] | undefined
    readonly now: Date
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

function NetworkView({ maps, incidences, subscriptions, now, onRefresh }: NetworkViewProps) {
    const [selectedId, setSelectedId] = useState<string>()
    const mineIds = subscribedLineIds(subscriptions ?? [])
    const map = maps.find(candidate => candidate.id === selectedId)
        ?? maps.find(candidate => candidate.lines.some(line => mineIds.has(line.id)))
        ?? maps[0]
    const statuses = lineStatuses(map, incidences, now)
    const mine = bySeverity(statuses.filter(status => mineIds.has(status.line.id)))
    const others = bySeverity(statuses.filter(status => !mineIds.has(status.line.id)))
    const affectedOthers = others.filter(status => status.severity)
    const quiet = others.filter(status => !status.severity)
    const signedIn = subscriptions !== undefined

    return (
        <div className={styles.page}>
            <header className={styles.head}>
                <h1>{signedIn ? 'Tus líneas hoy' : 'Estado de la red'}</h1>
                <p className={styles.summary}>{summaryOf(mine, statuses, signedIn)}</p>
                <p className={styles.meta}>
                    <span>Actualizado a las {timeLabel(now)}</span>
                    <button type="button" className={styles.refresh} onClick={onRefresh}>Actualizar</button>
                </p>

                {maps.length > 1 && (
                    <div className={styles.maps} role="group" aria-label="Red">
                        {maps.map(candidate => (
                            <button
                                key={candidate.id}
                                type="button"
                                aria-pressed={candidate.id === map.id}
                                onClick={() => setSelectedId(candidate.id)}
                            >
                                {candidate.name}
                            </button>
                        ))}
                    </div>
                )}
            </header>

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
                <NetworkDiagram name={map.name} statuses={bySeverity(statuses)} mine={mineIds} />
            </section>
        </div>
    )
}

export function Home() {
    const { session } = useAuth()
    const network = useResource('network', loadNetwork)
    const incidences = useResource('incidences', loadIncidences)
    const [now, setNow] = useState(() => new Date())

    function refresh() {
        setNow(new Date())
        network.reload()
        incidences.reload()
    }

    if (network.loading || incidences.loading) {
        return <StatusBlock>Cargando la red…</StatusBlock>
    }

    const error = network.error || incidences.error

    if (error) return <Retry error={error} retry={refresh} />

    if (!network.data?.length || !incidences.data) {
        return (
            <Card as="section" narrow>
                <h1>Todavía no hay redes</h1>
                <p>Cuando se publique un mapa con sus líneas aparecerá aquí, con su estado.</p>
            </Card>
        )
    }

    return (
        <NetworkView
            maps={network.data}
            incidences={incidences.data}
            subscriptions={session?.user.alertSubscriptions}
            now={now}
            onRefresh={refresh}
        />
    )
}
