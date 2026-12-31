import { Link } from 'react-router'

import { routeName } from '../../model'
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
import type { LineRoute, LineStatus, TransportMap } from '../../model'

/** The title of the line, which takes the focus when it is opened. */
export const LINE_TITLE_ID = 'linea-abierta'

interface LineHeadProps {
    readonly view: LineView
    /** Its state, once it is known. */
    readonly status?: LineStatus
    /** The incidences could not be loaded. */
    readonly error: string
    readonly reload: () => void
    readonly onClose: () => void
}

/** Which line it is and how it runs, with the way back to the whole network. */
export function LineHead({ view: { line }, status, error, reload, onClose }: LineHeadProps) {
    return (
        <div className={styles.head}>
            <Link to="/" className={styles.back} onClick={onClose}>
                <svg viewBox="0 0 20 20" width="20" height="20" aria-hidden="true" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round"><path d="M12.5 4.5 7 10l5.5 5.5" /></svg>
                Estado de la red
            </Link>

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

const ROWS = ['70%', '45%', '60%', '80%', '50%', '65%', '55%', '75%']

interface LineStopsProps {
    readonly map: TransportMap
    readonly view: LineView
}

/** Where the line goes: the stops of a route, one by one, and apart the ones where only some trips stop. */
export function LineStops({ map, view }: LineStopsProps) {
    const { line, itinerary, error, reload, routeIndex, route, onRoute, stopId, onStop } = view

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
                        <StopList map={map} line={line} stops={route.stops} label={`Paradas. ${route.title}`} stopId={stopId} onStop={onStop} />
                    </>
                )
                : <p className={shared.muted}>No tenemos el recorrido de esta línea.</p>}

            {apart.length > 0 && (
                // A stop that is chosen on the map may be in here: it opens so that it is seen.
                <details className={styles.apart} open={apart.some(stop => stop.id === stopId) || undefined}>
                    <summary className={classNames(shared.disclosure, styles.apartTitle)}>
                        {apart.length === 1 ? 'Algunos servicios paran en 1 parada más' : `Algunos servicios paran en ${apart.length} paradas más`}
                    </summary>
                    <StopList map={map} line={line} stops={apart} label="Paradas de solo algunos servicios" loose stopId={stopId} onStop={onStop} />
                </details>
            )}
        </div>
    )
}
