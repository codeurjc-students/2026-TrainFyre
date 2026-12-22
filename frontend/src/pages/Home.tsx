import { useId, useMemo, useState } from 'react'

import { clearMapCache, loadIncidences } from '../api'
import { Freshness } from '../components/Freshness'
import { MapSearch } from '../components/MapSearch'
import { IncidencePanel } from '../components/network/IncidencePanel'
import { LinePanel } from '../components/network/LinePanel'
import { NetworkStage } from '../components/network/NetworkStage'
import { SeverityMark } from '../components/network/SeverityMark'
import { DiagramSkeleton, FieldSkeleton, LinePanelsSkeleton, Loading, PendingText } from '../components/ui/Skeleton'
import { Card } from '../components/ui/Card'
import { ButtonLink } from '../components/ui/Button'
import { Retry } from '../components/Retry'
import { useAuth } from '../hooks/useAuth'
import { useMap, useMapSummaries } from '../hooks/useMapCatalog'
import { useMediaQuery } from '../hooks/useMediaQuery'
import { useRightInset } from '../hooks/useRightInset'
import { useResource } from '../hooks/useResource'
import { rememberMap, rememberedMap } from '../lib/browser'
import { bySeverity, incidenceGroups, lineStatuses, severityLabels, severityOrder, severitySections, subscribedLineIds } from '../model'
import { classNames } from '../styles/classNames'
import shared from '../styles/shared.module.css'
import styles from './Home.module.css'

import type { Incidence, LineStatus, Subscription, TransportMap, TransportMapSummary } from '../model'

/** El estado de una carga que llega por su cuenta. */
interface Zone<T> {
    readonly data?: T
    readonly loading: boolean
    readonly error: string
    readonly reload: () => void
    /** Si se conserva lo anterior al recargar: cuándo llegó, si se está actualizando y por qué falló. */
    readonly updatedAt?: Date
    readonly refreshing?: boolean
    readonly refreshError?: string
}

/** El ancho desde el que el mapa es el fondo y los paneles flotan; por debajo, todo va en columna. */
const WIDE = '(min-width: 1200px)'

/** El panel de líneas: el mapa mide cuánto tapa para encuadrarse y colocar las placas en lo que queda libre. */
const RAIL_ID = 'estado-lineas'

/** La tarjeta del título, el resumen y el selector de mapa: flota sobre el mapa y las placas no se ponen debajo. */
const HEAD_ID = 'cabecera-mapa'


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

/** El título dice lo mismo que el resumen: «tus líneas» solo si sigues alguna línea de este mapa. */
function titleOf(mine: LineStatus[], signedIn: boolean): string {
    return signedIn && mine.length > 0 ? 'Tus líneas hoy' : 'Estado de la red'
}

/** La primera respuesta de la pantalla: ¿van bien mis líneas? */
function summaryOf(mine: LineStatus[], all: LineStatus[], signedIn: boolean): string {
    const scope = signedIn && mine.length ? mine : all
    const affected = scope.filter(status => status.severity)
    const subject = signedIn && mine.length ? 'tus líneas' : 'la red'

    if (affected.length === 0) return `Ninguna incidencia vigente en ${subject}.`
    if (affected.length === 1) return `1 línea de ${subject} tiene una incidencia vigente.`

    // Una incidencia que toca a muchas líneas es un solo aviso: se cuentan los avisos y, luego, las líneas.
    const incidences = incidenceGroups(affected).length

    if (incidences === affected.length) return `${affected.length} líneas de ${subject} tienen una incidencia vigente.`

    return incidences === 1
        ? `1 incidencia afecta a ${affected.length} líneas de ${subject}.`
        : `${incidences} incidencias afectan a ${affected.length} líneas de ${subject}.`
}

/**
 * La invitación a seguir líneas: un título que dice qué se gana, una frase y una acción principal clara.
 * Mirar el estado de la red nunca exige cuenta; la invitación va después de las incidencias, no antes.
 */
function Invite({ signedIn }: { readonly signedIn: boolean }) {
    const titleId = useId()

    return (
        <section className={styles.invite} aria-labelledby={titleId}>
            {signedIn ? (
                <>
                    <h2 id={titleId}>Todavía no sigues ninguna línea</h2>
                    <p>Crea una alerta: tus líneas saldrán aquí primero y te escribiremos si una incidencia les afecta en tu horario.</p>
                    <div className={styles.inviteActions}>
                        <ButtonLink variant="primary" to="/cuenta">Crear una alerta</ButtonLink>
                    </div>
                </>
            ) : (
                <>
                    <h2 id={titleId}>Sigue tus líneas</h2>
                    <p>Con una cuenta eliges tus líneas, días y horas: las ves aquí primero y te avisamos por correo si les afecta una incidencia.</p>
                    <div className={styles.inviteActions}>
                        <ButtonLink variant="primary" to="/registro">Crear cuenta</ButtonLink>
                        <ButtonLink to="/acceso">Ya tengo cuenta</ButtonLink>
                    </div>
                </>
            )}
        </section>
    )
}

/** Lo que une los paneles con el mapa: las líneas que se miran y cómo se pide mirar otras. */
interface Focus {
    readonly selectedIds: readonly number[]
    readonly onSelect: (lineIds: readonly number[]) => void
}

interface PanelListProps extends Focus {
    readonly statuses: LineStatus[]
    readonly mineIds: ReadonlySet<number>
    readonly signedIn: boolean
}

/** El salto que lleva el teclado al mapa sin recorrer antes todos los avisos. */
function SkipToMap() {
    return (
        <a
            className={styles.skip}
            href="#mapa"
            onClick={event => {
                event.preventDefault()
                document.querySelector<HTMLElement>('[aria-label^="Mapa de "] canvas, canvas[aria-label^="Mapa interactivo"]')?.focus()
            }}
        >
            Saltar al mapa
        </a>
    )
}

/** Qué significa cada marca: solo las gravedades que hay ahora en este mapa, una línea. */
function Legend({ ready, statuses }: { readonly ready: boolean, readonly statuses: readonly LineStatus[] }) {
    const present = severityOrder.filter(severity => statuses.some(status => status.severity === severity))

    if (!ready || present.length === 0) return null

    return (
        <ul className={styles.legend} aria-label="Qué significa cada marca">
            {present.map(severity => (
                <li key={severity}>
                    <SeverityMark kind={severity} size={18} />
                    {severityLabels[severity]}
                </li>
            ))}
        </ul>
    )
}

/** Los saltos del teclado, antes que el resto de la cabecera. */
function SkipLinks({ ready, toMap, toQuiet }: { readonly ready: boolean, readonly toMap: boolean, readonly toQuiet: boolean }) {
    if (!ready) return null

    return (
        <>
            {toMap && <SkipToMap />}
            {toQuiet && <SkipToQuiet />}
        </>
    )
}

/** Saltar a las líneas tranquilas solo sirve con varios paneles por delante y líneas que van bien detrás. */
function hasQuietToSkipTo(statuses: readonly LineStatus[], mineIds: ReadonlySet<number>): boolean {
    const others = statuses.filter(status => !mineIds.has(status.line.id))
    const panels = incidenceGroups(others).length + statuses.length - others.length

    return panels > 1 && others.some(status => !status.severity)
}

/** El salto que ahorra recorrer todos los avisos con el teclado para llegar a las líneas que van bien. */
function SkipToQuiet() {
    return (
        <a
            className={styles.skip}
            href="#lineas-tranquilas"
            onClick={event => {
                event.preventDefault()
                document.querySelector<HTMLElement>('#lineas-tranquilas > summary')?.focus()
            }}
        >
            Saltar a las líneas sin incidencias
        </a>
    )
}

/** Cuántas líneas tranquilas se ven antes de pedir «Ver todas»: con cientos, la lista taparía lo importante. */
const QUIET_LIMIT = 30

interface QuietLinesProps extends Focus {
    readonly quiet: LineStatus[]
}

/** Las líneas que van bien, una fila cada una; con muchas, un buscador por código y un tope. */
function QuietLines({ quiet, selectedIds, onSelect }: QuietLinesProps) {
    const [query, setQuery] = useState('')
    const [all, setAll] = useState(false)
    const needle = query.trim().toLowerCase()
    const matching = needle ? quiet.filter(status => status.line.shortName.toLowerCase().includes(needle)) : quiet
    // La línea elegida en el mapa se ve siempre, aunque caiga fuera del tope.
    const shown = all || needle ? matching : quiet.filter((status, index) => index < QUIET_LIMIT || selectedIds.includes(status.line.id))

    return (
        <>
            {quiet.length > QUIET_LIMIT && (
                <label className={styles.search}>
                    <span>Buscar una línea por su código</span>
                    <input type="search" value={query} onChange={event => setQuery(event.target.value)} autoComplete="off" />
                </label>
            )}

            <div className={styles.list}>
                {shown.map(status => (
                    <LinePanel key={status.line.id} status={status} compact selected={selectedIds.includes(status.line.id)} onLocate={onSelect} />
                ))}
            </div>

            {needle && matching.length === 0 && <output className={styles.none}>Ninguna línea con ese código.</output>}
            {!all && !needle && quiet.length > shown.length && (
                <button type="button" className={styles.more} onClick={() => setAll(true)}>
                    Ver las {quiet.length} líneas
                </button>
            )}
        </>
    )
}

/** Los paneles, ya conocido el estado: las líneas del viajero una a una y el resto agrupado por incidencia. */
function PanelList({ statuses, mineIds, signedIn, selectedIds, onSelect }: PanelListProps) {
    const mine = bySeverity(statuses.filter(status => mineIds.has(status.line.id)))
    const others = bySeverity(statuses.filter(status => !mineIds.has(status.line.id)))
    const groups = incidenceGroups(others)
    const sections = severitySections(groups)
    const quiet = others.filter(status => !status.severity)
    const panel = (status: LineStatus, compact: boolean) => (
        <LinePanel
            key={status.line.id}
            status={status}
            compact={compact}
            selected={selectedIds.includes(status.line.id)}
            onLocate={onSelect}
        />
    )

    return (
        <>
            {mine.length > 0 && (
                <>
                    <h2>Mis líneas</h2>
                    <div className={styles.list}>
                        {mine.map(status => panel(status, !status.severity))}
                    </div>
                </>
            )}

            {groups.length > 0 && (
                <>
                    <h2>{mine.length > 0 ? 'Otras incidencias' : 'Incidencias vigentes'} ({groups.length})</h2>
                    {sections.map((section, index) => (
                        // La más grave va abierta y el resto plegado; si una línea elegida en el mapa está dentro, se abre.
                        <details
                            key={section.severity}
                            className={styles.section}
                            open={index === 0 || section.groups.some(group => group.lines.some(line => selectedIds.includes(line.id))) || undefined}
                        >
                            <summary className={shared.disclosure}>
                                {severityLabels[section.severity]} ({section.groups.length})
                            </summary>
                            <div className={styles.list}>
                                {section.groups.map(group => (
                                    <IncidencePanel
                                        key={group.incidence.id}
                                        group={group}
                                        selected={group.lines.every(line => selectedIds.includes(line.id))}
                                        onLocate={onSelect}
                                    />
                                ))}
                            </div>
                        </details>
                    ))}
                </>
            )}

            {(!signedIn || mine.length === 0) && <Invite signedIn={signedIn} />}

            {quiet.length > 0 && (
                // Si una línea elegida en el mapa va bien, su panel está aquí dentro: se abre para que se vea.
                <details id="lineas-tranquilas" className={styles.quiet} open={quiet.some(status => selectedIds.includes(status.line.id)) || undefined}>
                    <summary className={shared.disclosure}>
                        {quiet.length === 1 ? '1 línea sin incidencias' : `${quiet.length} líneas sin incidencias`}
                    </summary>
                    <QuietLines quiet={quiet} selectedIds={selectedIds} onSelect={onSelect} />
                </details>
            )}
        </>
    )
}

interface LinesViewProps extends Focus {
    /** El mapa plegado del móvil está desplegado. */
    readonly mapOpen: boolean
    readonly onMapToggle: (open: boolean) => void
    readonly catalog: Zone<TransportMapSummary[]>
    readonly detail: Zone<TransportMap>
    readonly incidences: Zone<Incidence[]>
    readonly statuses: LineStatus[]
    readonly mineIds: ReadonlySet<number>
    readonly signedIn: boolean
}


/** Las filas de paneles de las líneas: esqueleto, error o paneles según lo que ya haya llegado. */
function Rail({ detail, incidences, statuses, mineIds, signedIn, selectedIds, onSelect }: Omit<LinesViewProps, 'catalog' | 'mapOpen' | 'onMapToggle'>) {
    const map = detail.data
    const pending = !map || (!incidences.data && !incidences.error)

    return (
        <section id={RAIL_ID} className={styles.rail} aria-label="Estado de las líneas">
            {pending && (
                <Loading label={map ? 'Cargando el estado de las líneas…' : 'Cargando las líneas…'}>
                    <LinePanelsSkeleton />
                </Loading>
            )}
            {!pending && incidences.error && <Retry error={incidences.error} retry={incidences.reload} />}
            {!pending && !incidences.error && (
                <PanelList statuses={statuses} mineIds={mineIds} signedIn={signedIn} selectedIds={selectedIds} onSelect={onSelect} />
            )}
        </section>
    )
}

function affectedLabel(count: number): string {
    return count === 1 ? '1 línea con incidencia' : `${count} líneas con incidencia`
}

/**
 * El mapa de la red (o el esquema, si no tiene trazados). En pantalla ancha con trazados es el fondo y ocupa
 * toda la zona; en el móvil va plegado y no se descarga hasta que se despliega; sin trazados es el esquema de siempre.
 */
function Stage({ detail, incidences, statuses, mineIds, selectedIds, onSelect, mapOpen, onMapToggle }: Omit<LinesViewProps, 'catalog' | 'signedIn'>) {
    const wide = useMediaQuery(WIDE)
    const folded = !mapOpen
    const map = detail.data
    const drawable = Boolean(map?.lines.some(line => line.hasGeometry))
    const floating = wide && drawable
    const inset = useRightInset(RAIL_ID, floating)
    const affected = statuses.filter(status => status.severity).length
    const content = map ? (
        <NetworkStage
            map={map}
            statuses={statuses}
            mine={mineIds}
            neutral={!incidences.data}
            selectedIds={selectedIds}
            onSelect={onSelect}
            active={wide || !folded}
            inset={inset}
            coveredBy={floating ? [HEAD_ID] : undefined}
        />
    ) : (
        <Loading label="Cargando el mapa…">
            <DiagramSkeleton />
        </Loading>
    )

    if (drawable && !wide) {
        return (
            <details id="mapa-red" className={styles.fold} open={mapOpen || undefined} onToggle={event => onMapToggle(event.currentTarget.open)}>
                <summary className={classNames(shared.disclosure, styles.foldSummary)}>
                    <span>Mapa de la red{affected > 0 && ` · ${affectedLabel(affected)}`}</span>
                </summary>
                <div className={styles.foldBody}>{!folded && content}</div>
            </details>
        )
    }

    return (
        <section className={floating ? styles.stage : styles.diagram} aria-label={drawable ? 'Mapa de la red' : 'Esquema de la red'}>
            {content}
        </section>
    )
}

/**
 * Paneles a un lado y el mapa al otro. Cada zona se pinta en cuanto tiene sus datos: los paneles esperan al mapa
 * y a las incidencias; el dibujo, solo al mapa (en gris hasta conocer el estado). Los esqueletos viven siempre en
 * el mismo sitio del árbol: al llegar el mapa no se reinician ni se mueve nada.
 */
function LinesView({ catalog, ...rest }: LinesViewProps) {
    const failure = [catalog, rest.detail].find(zone => zone.error)

    if (failure) return <div className={styles.status}><Retry error={failure.error} retry={failure.reload} /></div>

    return (
        <>
            <Rail {...rest} />
            <Stage {...rest} />
        </>
    )
}


/** De cuándo es lo que se ve (con su aviso si una actualización falló) y el botón para actualizar. */
function RefreshBar({ incidences, onRefresh }: { readonly incidences: Zone<Incidence[]>, readonly onRefresh: () => void }) {
    const { updatedAt, refreshing = false, refreshError = '' } = incidences

    return (
        <div className={styles.meta}>
            {updatedAt && <Freshness updatedAt={updatedAt} refreshing={refreshing} failed={refreshError} retry={onRefresh} />}
            <button type="button" className={styles.refresh} onClick={onRefresh}>Actualizar</button>
        </div>
    )
}

function NetworkView({ maps, catalog, currentId, detail, incidences, subscriptions, now, onChoose, onRefresh }: NetworkViewProps) {
    const signedIn = subscriptions !== undefined
    const map = detail.data
    const [selectedIds, setSelectedIds] = useState<readonly number[]>([])
    const mineIds = useMemo(() => subscribedLineIds(subscriptions ?? []), [subscriptions])
    // Hasta que llegan las incidencias no se afirma nada del estado: los estados salen todos sin incidencia
    // pero el dibujo se pinta en gris y los paneles son un esqueleto. Se calcula una vez por dato nuevo: el
    // mapa vuelve a pintar todos los trazados cada vez que esto cambia.
    const statuses = useMemo(() => (map ? lineStatuses(map, incidences.data ?? [], now) : []), [map, incidences.data, now])
    const mine = statuses.filter(status => mineIds.has(status.line.id))
    const failed = catalog.error || detail.error
    const floating = Boolean(map?.lines.some(line => line.hasGeometry))
    const wide = useMediaQuery(WIDE)
    const [mapOpen, setMapOpen] = useState(false)
    const skipQuiet = hasQuietToSkipTo(statuses, mineIds)

    function select(lineIds: readonly number[]) {
        setSelectedIds(lineIds)

        if (floating && !wide) {
            // En el móvil el mapa está plegado: se despliega y se baja hasta él, para que se vea lo elegido.
            setMapOpen(true)
            requestAnimationFrame(() => document.getElementById('mapa-red')?.scrollIntoView({ block: 'start' }))

            return
        }

        // El panel que contiene la primera línea se trae a la vista (los paneles pueden estar fuera de la pantalla).
        requestAnimationFrame(() => document.querySelector(`[data-lines~="${lineIds[0]}"]`)?.scrollIntoView({ block: 'nearest' }))
    }

    return (
        <div className={classNames(styles.page, floating && styles.floating)} data-stage={floating ? 'map' : undefined}>
            <header id={HEAD_ID} className={styles.head}>
                {/* Los saltos van primero: el teclado no debe pasar por el botón y el selector antes de poder usarlos. */}
                <SkipLinks ready={Boolean(map && incidences.data)} toMap={floating && wide} toQuiet={skipQuiet} />
                <h1>{titleOf(mine, signedIn)}</h1>
                {/* El resumen reserva su sitio desde el principio: al llegar el texto, nada se desplaza. */}
                {!failed && (
                    <p className={styles.summary}>
                        {map && incidences.data
                            ? summaryOf(mine, statuses, signedIn)
                            : <PendingText>Comprobando el estado de las líneas…</PendingText>}
                    </p>
                )}
                <RefreshBar incidences={incidences} onRefresh={onRefresh} />

                <Legend ready={Boolean(map && incidences.data)} statuses={statuses} />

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
                selectedIds={selectedIds}
                onSelect={select}
                mapOpen={mapOpen}
                onMapToggle={setMapOpen}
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
    const incidences = useResource('incidences', loadIncidences, { keepPrevious: true })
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
