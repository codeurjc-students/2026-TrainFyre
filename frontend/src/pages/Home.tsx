import { useEffect, useEffectEvent, useId, useMemo, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router'

import { clearMapCache } from '../api'
import { Freshness } from '../components/Freshness'
import { MapSearch } from '../components/MapSearch'
import { IncidencePanel } from '../components/network/IncidencePanel'
import { LINE_TITLE_ID, LineHead, LineStops } from '../components/network/LineDetail'
import { LinePanel } from '../components/network/LinePanel'
import { NetworkStage } from '../components/network/NetworkStage'
import { SeverityMark } from '../components/network/SeverityMark'
import { DiagramSkeleton, FieldSkeleton, LinePanelsSkeleton, Loading, PendingText } from '../components/ui/Skeleton'
import { Card } from '../components/ui/Card'
import { ButtonLink } from '../components/ui/Button'
import { Retry } from '../components/Retry'
import { useAuth } from '../hooks/useAuth'
import { useAutoRefresh } from '../hooks/useAutoRefresh'
import { useMapIncidences } from '../hooks/useIncidences'
import { lineOf, useChosenMap } from '../hooks/useChosenMap'
import { useLineArrival } from '../hooks/useLineArrival'
import { useLineView } from '../hooks/useLineView'
import { useMap } from '../hooks/useMapCatalog'
import { useMediaQuery } from '../hooks/useMediaQuery'
import { useRightInset } from '../hooks/useRightInset'
import { useSteady } from '../hooks/useSteady'
import { rememberMap, rememberedMap } from '../lib/browser'
import { bySeverity, incidenceGroups, isActive, lineAddress, lineStatuses, noticeCount, readLineAddress, severityLabels, severityOrder, severitySections, subscribedLineIds } from '../model'
import { classNames } from '../styles/classNames'
import shared from '../styles/shared.module.css'
import styles from './Home.module.css'

import type { ReactNode } from 'react'
import type { MapFailure } from '../components/network/NetworkStage'
import type { LineView } from '../hooks/useLineView'
import type { Incidence, LineAddress, LineStatus, NetworkLine, Subscription, TransportMap, TransportMapSummary } from '../model'

/** The state of a load that arrives on its own. */
interface Zone<T> {
    readonly data?: T
    readonly loading: boolean
    readonly error: string
    readonly reload: () => void
    /** If the previous data is kept on reload: when it arrived, whether it is being refreshed and why it failed. */
    readonly updatedAt?: Date
    readonly refreshing?: boolean
    readonly refreshError?: string
}

/** The width from which the map is the background and the panels float; below it, everything goes in a column. */
const WIDE = '(min-width: 1200px)'

/** The panel of lines: the map measures how much it covers to frame itself and to place the plates in what is left free. */
const RAIL_ID = 'estado-lineas'

/** The card of the title, the summary and the map selector: it floats over the map and the plates are not placed under it. */
const HEAD_ID = 'cabecera-mapa'

/** The title of the page, which can take the focus. */
const TITLE_ID = 'titulo-red'

const NO_STATUSES: readonly LineStatus[] = []

/** What is on screen when a line is opened or closed. */
const PLACES = { lineTitle: LINE_TITLE_ID, pageTitle: TITLE_ID, panel: RAIL_ID }

/** Always the same list: with a new one, the map would place its plates again each time the page is painted. */
const COVERED_BY = [HEAD_ID]

/** Where the map is, or what takes its place. */
const STAGE_ID = 'mapa-red'

/** Brings a stop into view, once it is marked. */
function scrollToStop(stopId: string, block: ScrollLogicalPosition) {
    requestAnimationFrame(() => [...document.querySelectorAll<HTMLElement>('[data-stop]')].find(row => row.dataset.stop === stopId)?.scrollIntoView({ block }))
}

/** Takes the rider to the map, once what has just changed is painted. */
function scrollToStage() {
    requestAnimationFrame(() => document.getElementById(STAGE_ID)?.scrollIntoView({ block: 'start' }))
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
    /** The line that the address asks for, and once its map arrives, the line. */
    readonly address: LineAddress | undefined
    readonly line: NetworkLine | undefined
    readonly onClose: () => void
}

/** The title says the same as the summary: «tus líneas» only if you follow some line of this map. */
function titleOf(mine: LineStatus[], signedIn: boolean): string {
    return signedIn && mine.length > 0 ? 'Tus líneas hoy' : 'Estado de la red'
}

/** The first answer of the screen: are my lines running well? */
function summaryOf(mine: LineStatus[], all: LineStatus[], signedIn: boolean): string {
    const scope = signedIn && mine.length ? mine : all
    const affected = scope.filter(status => status.severity)
    const subject = signedIn && mine.length ? 'tus líneas' : 'la red'

    if (affected.length === 0) return `Ninguna incidencia vigente en ${subject}.`

    // An incidence that touches many lines is a single notice: the notices are counted and, then, the lines.
    const incidences = noticeCount(incidenceGroups(affected))

    if (affected.length === 1) {
        const count = incidences === 1 ? 'una incidencia vigente' : `${incidences} incidencias vigentes`

        return `1 línea de ${subject} tiene ${count}.`
    }

    if (incidences === affected.length && affected.every(status => !status.others.length)) return `${affected.length} líneas de ${subject} tienen una incidencia vigente.`

    return incidences === 1
        ? `1 incidencia afecta a ${affected.length} líneas de ${subject}.`
        : `${incidences} incidencias afectan a ${affected.length} líneas de ${subject}.`
}

/**
 * The invitation to follow lines: a title that says what is gained, a sentence and a clear main action. Looking at the
 * status of the network never requires an account; the invitation goes after the incidences, not before.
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

interface PanelListProps {
    /** The lines being looked at on the map, and how to look at the ones of an incidence, if there is a map. */
    readonly selectedIds: readonly number[]
    readonly onLocate?: (lineIds: readonly number[]) => void
    readonly statuses: LineStatus[]
    readonly mineIds: ReadonlySet<number>
    readonly signedIn: boolean
}

/** The skip link that takes the keyboard to the map without going through every notice first. */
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

/** What each mark means: only the severities that there are now in this map, one line. */
function Legend({ statuses }: { readonly statuses: readonly LineStatus[] }) {
    const present = severityOrder.filter(severity => statuses.some(status => status.severity === severity))

    if (present.length === 0) return null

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

/** The keyboard skip links, before the rest of the header. */
function SkipLinks({ ready, toMap, toQuiet }: { readonly ready: boolean, readonly toMap: boolean, readonly toQuiet: boolean }) {
    if (!ready) return null

    return (
        <>
            {toMap && <SkipToMap />}
            {toQuiet && <SkipToQuiet />}
        </>
    )
}

/** Skipping to the quiet lines is only useful with several panels ahead and lines that run well behind. */
function hasQuietToSkipTo(statuses: readonly LineStatus[], mineIds: ReadonlySet<number>): boolean {
    const others = statuses.filter(status => !mineIds.has(status.line.id))
    const panels = incidenceGroups(others).length + statuses.length - others.length

    return panels > 1 && others.some(status => !status.severity)
}

/** The skip link that avoids going through every notice with the keyboard to reach the lines that run well. */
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

/** How many quiet lines are seen before asking for «Ver todas»: with hundreds, the list would hide what matters. */
const QUIET_LIMIT = 30

/** The lines that run well, one row each; with many, a search by code and a limit. */
function QuietLines({ quiet }: { readonly quiet: LineStatus[] }) {
    const [query, setQuery] = useState('')
    const [all, setAll] = useState(false)
    const needle = query.trim().toLowerCase()
    const matching = needle ? quiet.filter(status => status.line.shortName.toLowerCase().includes(needle)) : quiet
    const shown = all || needle ? matching : quiet.slice(0, QUIET_LIMIT)

    return (
        <>
            {quiet.length > QUIET_LIMIT && (
                <label className={styles.search}>
                    <span>Buscar una línea por su código</span>
                    <input type="search" value={query} onChange={event => setQuery(event.target.value)} autoComplete="off" />
                </label>
            )}

            <div className={styles.list}>
                {shown.map(status => <LinePanel key={status.line.id} status={status} compact />)}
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

/** The panels, once the status is known: the lines of the rider one by one and the rest grouped by incidence. */
function PanelList({ statuses, mineIds, signedIn, selectedIds, onLocate }: PanelListProps) {
    const mine = bySeverity(statuses.filter(status => mineIds.has(status.line.id)))
    const others = bySeverity(statuses.filter(status => !mineIds.has(status.line.id)))
    const groups = incidenceGroups(others)
    const sections = severitySections(groups)
    const quiet = others.filter(status => !status.severity)

    return (
        <>
            {mine.length > 0 && (
                <>
                    <h2>Mis líneas</h2>
                    <div className={styles.list}>
                        {mine.map(status => <LinePanel key={status.line.id} status={status} compact={!status.severity} />)}
                    </div>
                </>
            )}

            {groups.length > 0 && (
                <>
                    <h2>{mine.length > 0 ? 'Otras incidencias' : 'Incidencias vigentes'} ({noticeCount(groups)})</h2>
                    {sections.map((section, index) => (
                        // The most serious one is open and the rest folded.
                        <details key={section.severity} className={styles.section} open={index === 0 || undefined}>
                            <summary className={shared.disclosure}>
                                {severityLabels[section.severity]} ({section.groups.length})
                            </summary>
                            <div className={styles.list}>
                                {section.groups.map(group => (
                                    <IncidencePanel
                                        key={group.incidence.id}
                                        group={group}
                                        selected={group.lines.every(line => selectedIds.includes(line.id))}
                                        onLocate={onLocate}
                                    />
                                ))}
                            </div>
                        </details>
                    ))}
                </>
            )}

            {(!signedIn || mine.length === 0) && <Invite signedIn={signedIn} />}

            {quiet.length > 0 && (
                <details id="lineas-tranquilas" className={styles.quiet}>
                    <summary className={shared.disclosure}>
                        {quiet.length === 1 ? '1 línea sin incidencias' : `${quiet.length} líneas sin incidencias`}
                    </summary>
                    <QuietLines quiet={quiet} />
                </details>
            )}
        </>
    )
}

interface LinesViewProps {
    readonly selectedIds: readonly number[]
    readonly onLocate: (lineIds: readonly number[]) => void
    /** The line that is open, in the place of the list. */
    readonly openLine?: LineView
    readonly onOpen: (lineId: number) => void
    readonly onClose: () => void
    /** Why the map failed, if it did: the network is then shown like the ones without paths. */
    readonly mapFailure?: MapFailure
    readonly onMapFailure: (failure: MapFailure) => void
    /** The folded map of phones is unfolded. */
    readonly mapOpen: boolean
    readonly onMapToggle: (open: boolean) => void
    readonly catalog: Zone<TransportMapSummary[]>
    readonly detail: Zone<TransportMap>
    readonly incidences: Zone<Incidence[]>
    readonly statuses: LineStatus[]
    readonly mineIds: ReadonlySet<number>
    readonly signedIn: boolean
}


/**
 * The rows of line panels: skeleton, error or panels depending on what has arrived. With a line open, that line; the
 * list stays hidden, so that on coming back it is as it was.
 */
function Rail({ detail, incidences, statuses, mineIds, signedIn, selectedIds, onLocate, openLine, onClose, mapFailure }: Omit<LinesViewProps, 'catalog' | 'mapOpen' | 'onMapToggle' | 'onMapFailure' | 'onOpen'>) {
    const map = detail.data
    const pending = !map || (!incidences.data && !incidences.error)

    return (
        <section id={RAIL_ID} className={styles.rail} aria-label={openLine ? `Línea ${openLine.line.shortName}` : 'Estado de las líneas'}>
            {map && openLine && (
                <>
                    <LineHead
                        map={map}
                        view={openLine}
                        status={incidences.data && statuses.find(status => status.line.id === openLine.line.id)}
                        error={incidences.error}
                        reload={incidences.reload}
                        onClose={onClose}
                    />
                    <LineStops map={map} view={openLine} />
                </>
            )}
            <div className={styles.panels} hidden={Boolean(openLine)}>
                {pending && (
                    <Loading label={map ? 'Cargando el estado de las líneas…' : 'Cargando las líneas…'}>
                        <LinePanelsSkeleton />
                    </Loading>
                )}
                {!pending && incidences.error && <Retry error={incidences.error} retry={incidences.reload} />}
                {!pending && !incidences.error && (
                    <PanelList statuses={statuses} mineIds={mineIds} signedIn={signedIn} selectedIds={selectedIds} onLocate={mapFailure ? undefined : onLocate} />
                )}
            </div>
        </section>
    )
}

function affectedLabel(count: number): string {
    return count === 1 ? '1 línea con incidencia' : `${count} líneas con incidencia`
}

/** The title of the folded map; the one of the network also says how many lines have incidences. */
function FoldTitle({ line, affected }: { readonly line: boolean, readonly affected: number }) {
    if (line) return <span>Mapa de la línea</span>

    return <span>Mapa de la red{affected > 0 && <span className={styles.foldCount}>{` · ${affectedLabel(affected)}`}</span>}</span>
}

/**
 * The map of the network (or the diagram, if it has no paths). On a wide screen with paths it is the background and
 * takes the whole area; on phones it is folded and is not downloaded until it is unfolded; without paths it is the
 * usual diagram.
 */
function Stage({ detail, incidences, statuses, mineIds, selectedIds, openLine, onOpen, mapOpen, onMapToggle, mapFailure, onMapFailure }: Omit<LinesViewProps, 'catalog' | 'signedIn' | 'onLocate' | 'onClose'>) {
    const wide = useMediaQuery(WIDE)
    const folded = !mapOpen
    const map = detail.data
    const drawable = !mapFailure && Boolean(map?.lines.some(line => line.hasGeometry))
    const floating = wide && drawable
    const inset = useRightInset(RAIL_ID, floating)
    const affected = statuses.filter(status => status.severity).length

    /** Beside the map, the panel shows the stop too; on phones the page would move away from the map. */
    function pickStop(stopId: string) {
        openLine?.onStop(stopId)
        if (wide) scrollToStop(stopId, 'nearest')
    }

    const content = map ? (
        <NetworkStage
            map={map}
            statuses={statuses}
            mine={mineIds}
            neutral={!incidences.data}
            selectedIds={selectedIds}
            openLine={openLine && { ...openLine, onStop: pickStop }}
            onOpen={onOpen}
            failure={mapFailure}
            onFailure={onMapFailure}
            sharesScroll={!wide}
            active={wide || !folded}
            inset={inset}
            coveredBy={floating ? COVERED_BY : undefined}
        />
    ) : (
        <Loading label="Cargando el mapa…">
            <DiagramSkeleton />
        </Loading>
    )

    if (drawable && !wide) {
        return (
            <details id={STAGE_ID} className={styles.fold} open={mapOpen || undefined} onToggle={event => onMapToggle(event.currentTarget.open)}>
                <summary className={classNames(shared.disclosure, styles.foldSummary)}>
                    <FoldTitle line={openLine?.line.hasGeometry === true} affected={affected} />
                </summary>
                <div className={styles.foldBody}>{!folded && content}</div>
            </details>
        )
    }

    return (
        <section id={STAGE_ID} className={floating ? styles.stage : styles.diagram} aria-label={drawable ? 'Mapa de la red' : 'Esquema de la red'}>
            {content}
        </section>
    )
}

/**
 * Panels on one side and the map on the other. Each area is painted as soon as it has its data: the panels wait for
 * the map and the incidences; the drawing, only for the map (in gray until the status is known). The skeletons always
 * live in the same place of the tree: when the map arrives nothing restarts or moves.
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


/** How old what is seen is (with its notice if a refresh failed) and the button to refresh. */
function RefreshBar({ incidences, onRefresh }: { readonly incidences: Zone<Incidence[]>, readonly onRefresh: () => void }) {
    const { updatedAt, refreshing = false, refreshError = '' } = incidences

    return (
        <div className={styles.meta}>
            {updatedAt && <Freshness updatedAt={updatedAt} refreshing={refreshing} failed={refreshError} retry={onRefresh} />}
            <button type="button" className={styles.refresh} onClick={onRefresh}>Actualizar</button>
        </div>
    )
}

/**
 * The status of each line. Until the incidences arrive nothing is claimed: every status comes out without incidences
 * but the drawing is painted in gray and the panels are a skeleton. It is calculated only when what is current changes:
 * the map paints every path again each time.
 */
function useLineStatuses(map: TransportMap | undefined, incidences: Incidence[] | undefined, now: Date): LineStatus[] {
    const known = useSteady({ incidences: incidences ?? [], now }, JSON.stringify(incidences?.filter(item => isActive(item, now))))

    return useMemo(() => (map ? lineStatuses(map, known.incidences, known.now) : []), [map, known])
}

interface HeadProps extends Pick<NetworkViewProps, 'maps' | 'catalog' | 'currentId' | 'incidences' | 'onChoose' | 'onRefresh'> {
    readonly title: string
    /** Until it is known, its place is reserved. */
    readonly summary?: string
    readonly statuses: readonly LineStatus[]
    readonly skipLinks: ReactNode
    /** There is no network to sum up. */
    readonly failed: boolean
}

/** The card of the network: its state in one sentence, how old it is and which map it is. */
function Head({ title, summary, statuses, skipLinks, failed, maps, catalog, currentId, incidences, onChoose, onRefresh }: HeadProps) {
    return (
        <header id={HEAD_ID} className={styles.head}>
            {/* The skip links go first: the keyboard must not go through the button and the selector before being able to use them. */}
            {skipLinks}
            <h1 id={TITLE_ID} tabIndex={-1}>{title}</h1>
            {/* The summary reserves its place from the start: when the text arrives, nothing shifts. */}
            {!failed && (
                <p className={styles.summary}>
                    {summary ?? <PendingText>Comprobando el estado de las líneas…</PendingText>}
                </p>
            )}
            <RefreshBar incidences={incidences} onRefresh={onRefresh} />

            <Legend statuses={statuses} />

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
    )
}

function NetworkView({ maps, catalog, currentId, detail, incidences, subscriptions, now, onChoose, onRefresh, address, line, onClose }: NetworkViewProps) {
    const signedIn = subscriptions !== undefined
    const map = detail.data
    const navigate = useNavigate()
    /** The lines of the incidence that was asked to be seen on the map. */
    const [locatedIds, setLocatedIds] = useState<readonly number[]>([])
    const selectedIds = useMemo(() => (line ? [line.id] : locatedIds), [line, locatedIds])
    const view = useLineView(map, line)
    const mineIds = useMemo(() => subscribedLineIds(subscriptions ?? []), [subscriptions])
    const statuses = useLineStatuses(map, incidences.data, now)
    const mine = statuses.filter(status => mineIds.has(status.line.id))
    const [mapFailure, setMapFailure] = useState<MapFailure>()
    const floating = !mapFailure && Boolean(map?.lines.some(line => line.hasGeometry))
    const wide = useMediaQuery(WIDE)
    const [mapOpen, setMapOpen] = useState(false)
    /** What there is to say of the lines is known. */
    const ready = Boolean(map && incidences.data)

    useLineArrival(address?.lineExternalId, line, PLACES)

    // Whoever changes lines in a stop is still in it: the line opens there and not at its top.
    const arriveAtStop = useEffectEvent(() => {
        if (view?.stopId) scrollToStop(view.stopId, 'center')
    })

    useEffect(() => arriveAtStop(), [line?.id])

    function failMap(failure: MapFailure) {
        setMapFailure(failure)
        setLocatedIds([])
        // On phones the map is only loaded when the rider asks for it.
        if (!wide) scrollToStage()
    }

    function locate(lineIds: readonly number[]) {
        setLocatedIds(lineIds)

        if (wide) return

        // On phones the map is folded: it is unfolded and scrolled to, so that what was chosen is seen.
        setMapOpen(true)
        scrollToStage()
    }

    function open(lineId: number) {
        const chosen = map?.lines.find(candidate => candidate.id === lineId)

        if (map && chosen) navigate(lineAddress(map, chosen))
    }

    return (
        <div className={classNames(styles.page, floating && styles.floating, view && styles.withLine)} data-stage={floating ? 'map' : undefined}>
            <Head
                title={titleOf(mine, signedIn)}
                summary={ready ? summaryOf(mine, statuses, signedIn) : undefined}
                statuses={ready ? statuses : NO_STATUSES}
                skipLinks={<SkipLinks ready={ready} toMap={floating && wide} toQuiet={!line && hasQuietToSkipTo(statuses, mineIds)} />}
                failed={Boolean(catalog.error || detail.error)}
                maps={maps}
                catalog={catalog}
                currentId={currentId}
                incidences={incidences}
                onChoose={onChoose}
                onRefresh={onRefresh}
            />

            <LinesView
                catalog={catalog}
                detail={detail}
                incidences={incidences}
                statuses={statuses}
                mineIds={mineIds}
                signedIn={signedIn}
                selectedIds={selectedIds}
                onLocate={locate}
                openLine={view}
                onOpen={open}
                onClose={onClose}
                mapOpen={mapOpen}
                onMapToggle={setMapOpen}
                mapFailure={mapFailure}
                onMapFailure={failMap}
            />
        </div>
    )
}

export function Home() {
    const { session } = useAuth()
    const [opened] = useState(() => new Date())
    const navigate = useNavigate()
    const [params] = useSearchParams()
    const address = readLineAddress(params)
    // With a line in the address, its map is the one that counts.
    const [chosenId, setChosenId] = useState(() => (address ? undefined : rememberedMap()))
    const { catalog, maps, current } = useChosenMap(chosenId, address)
    const detail = useMap(current?.id)
    const incidences = useMapIncidences(current)

    // Only the incidences: the maps hardly change.
    useAutoRefresh(incidences.updatedAt, incidences.reload)

    function refresh() {
        clearMapCache()
        catalog.reload()
        detail.reload()
        incidences.reload()
    }

    function choose(id: string) {
        setChosenId(id)
        rememberMap(id)
        // The line that was open is of another map.
        if (address) navigate('/')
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
            // What is current is decided with the time of the data, which is the one that is told.
            now={incidences.updatedAt ?? opened}
            onChoose={choose}
            onRefresh={refresh}
            address={address}
            line={lineOf(detail.data, address)}
            // The network that is left on screen is the one of the line, also if it came in a shared link.
            onClose={() => setChosenId(current?.id)}
        />
    )
}
