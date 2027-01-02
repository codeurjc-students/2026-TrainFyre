import { Link } from 'react-router'

import { useNow } from '../../hooks/useNow'
import { addressParams, routeName, updatedLabel, vehicleCount } from '../../model'
import shared from '../../styles/shared.module.css'
import { classNames } from '../../styles/classNames'
import { Field } from '../Field'
import { LinePlate } from '../LineChoice'
import { Retry } from '../Retry'
import { Button } from '../ui/Button'
import { Bar, Loading } from '../ui/Skeleton'
import { LinePanel } from './LinePanel'
import { StopList } from './StopList'
import styles from './LineDetail.module.css'

import type { LineView } from '../../hooks/useLineView'
import type { LineRoute, LineStatus, NetworkLine, Train, TransportMap } from '../../model'

/** The title of the line, which takes the focus when it is opened. */
export const LINE_TITLE_ID = 'linea-abierta'

interface LineHeadProps {
    readonly map: TransportMap
    readonly view: LineView
    /** Its state, once it is known. */
    readonly status?: LineStatus
    /** The incidences could not be loaded. */
    readonly error: string
    readonly reload: () => void
    readonly onClose: () => void
}

/** Which line it is and how it runs, with the way back to the whole network. */
export function LineHead({ map, view: { line }, status, error, reload, onClose }: LineHeadProps) {
    return (
        <div className={styles.head}>
            <div className={styles.ways}>
                <Link to="/" className={styles.back} onClick={onClose}>
                    <svg viewBox="0 0 20 20" width="20" height="20" aria-hidden="true" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round"><path d="M12.5 4.5 7 10l5.5 5.5" /></svg>
                    Estado de la red
                </Link>
                <Link to={`/insertar?${addressParams(map, line)}`} className={styles.back}>Insertar en tu web</Link>
            </div>

            <div className={styles.title}>
                <LinePlate line={line} />
                <h2 id={LINE_TITLE_ID} tabIndex={-1}><span className="sr-only">Línea {line.shortName}:</span>{' '}{routeName(line.longName)}</h2>
            </div>

            {error && <Retry error={error} retry={reload} />}
            {!error && (status
                ? <LinePanel status={status} compact={!status.incidence} bare />
                : <Loading label="Cargando el estado de la línea…"><Bar height="3.5rem" radius="var(--radius-panel)" /></Loading>)}
        </div>
    )
}

interface RouteChoiceProps {
    readonly routes: readonly LineRoute[]
    readonly index: number
    readonly onChoose: (index: number) => void
}

/** Two routes are the two directions of the line; with more (it has sections), one is chosen by its name. */
function RouteChoice({ routes, index, onChoose }: RouteChoiceProps) {
    if (routes.length > 2) {
        return (
            <Field label="Recorrido">
                <select value={index} onChange={event => onChoose(Number(event.target.value))}>
                    {routes.map(({ title }, position) => <option key={title} value={position}>{title}</option>)}
                </select>
            </Field>
        )
    }

    return (
        <div className={styles.direction}>
            <h3 aria-live="polite">{routes[index].title}</h3>
            {routes.length === 2 && <Button compact onClick={() => onChoose(1 - index)}>Cambiar sentido</Button>}
        </div>
    )
}

interface TrainCountProps {
    readonly line: NetworkLine
    readonly trains: readonly Train[]
    /** The line has another direction, whose vehicles are not here. */
    readonly oneWay: boolean
    readonly now: number
}

/** How many vehicles are on their way; if none is known, nothing is said, because there may be some. */
function TrainCount({ line, trains, oneWay, now }: TrainCountProps) {
    if (trains.length === 0) return null

    return <p className={styles.count}><b>{vehicleCount(trains.length, line.type)} en marcha</b>{oneWay && ' en este sentido'}. {updatedLabel(trains, now)}.</p>
}

/** The title of the stops of only some trips, with the vehicles that are in them, which are not seen while it is folded. */
function apartTitle(count: number, line: NetworkLine, trains: number): string {
    const stops = count === 1 ? '1 parada' : `${count} paradas`
    const running = trains === 0 ? '' : ` · ${vehicleCount(trains, line.type)}`

    return `Algunos servicios paran en ${stops} más${running}`
}

/** How often the age of what is known of the vehicles is looked at. */
const AGE_MS = 20_000

const ROWS = ['70%', '45%', '60%', '80%', '50%', '65%', '55%', '75%']

interface LineStopsProps {
    readonly map: TransportMap
    readonly view: LineView
}

/** Where the line goes: the stops of a route, one by one, and apart the ones where only some trips stop. */
export function LineStops({ map, view }: LineStopsProps) {
    const { line, itinerary, error, reload, routeIndex, route, onRoute, trains, departures, stopId, onStop } = view
    const now = useNow(AGE_MS)

    if (error) return <Retry error={error} retry={reload} />

    if (!itinerary) {
        return (
            <Loading label="Cargando las paradas de la línea…">
                <div className={styles.skeleton}>{ROWS.map(width => <Bar key={width} width={width} height="1.25rem" />)}</div>
            </Loading>
        )
    }

    const { routes, apart } = itinerary

    return (
        <div className={styles.stops}>
            {route
                ? (
                    <>
                        <RouteChoice routes={routes} index={routeIndex} onChoose={onRoute} />
                        <TrainCount line={line} trains={trains} oneWay={routes.length > 1} now={now} />
                        <StopList map={map} line={line} stops={route.stops} trains={trains} departures={departures} now={now} label={`Paradas. ${route.title}`} stopId={stopId} onStop={onStop} />
                    </>
                )
                : <p className={shared.muted}>No tenemos el recorrido de esta línea.</p>}

            {apart.length > 0 && (
                // A stop that is chosen on the map may be in here: it opens so that it is seen.
                <details className={styles.apart} open={apart.some(stop => stop.id === stopId) || undefined}>
                    <summary className={classNames(shared.disclosure, styles.apartTitle)}>
                        {apartTitle(apart.length, line, trains.filter(({ stop }) => stop && apart.includes(stop)).length)}
                    </summary>
                    <StopList map={map} line={line} stops={apart} trains={trains} departures={departures} now={now} label="Paradas de solo algunos servicios" loose stopId={stopId} onStop={onStop} />
                </details>
            )}
        </div>
    )
}
