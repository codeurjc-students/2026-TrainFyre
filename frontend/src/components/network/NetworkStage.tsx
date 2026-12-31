import { lazy, Suspense } from 'react'

import { useGeometry } from '../../hooks/useMapCatalog'
import { useMediaQuery } from '../../hooks/useMediaQuery'
import { bySeverity } from '../../model'
import { ErrorBoundary } from '../ErrorBoundary'
import { Notice } from '../Notice'
import { Retry } from '../Retry'
import { Button } from '../ui/Button'
import { Card } from '../ui/Card'
import { DiagramSkeleton, Loading } from '../ui/Skeleton'
import { NetworkDiagram } from './NetworkDiagram'
import shared from '../../styles/shared.module.css'

import type { LineView } from '../../hooks/useLineView'
import type { LineStatus, TransportMap } from '../../model'

// MapLibre weighs about 250 KB: it is only downloaded when there is a map to draw.
const NetworkMap = lazy(() => import('./NetworkMap'))

/** Why there is no map: the browser cannot draw it, or it could not be loaded, for example because there is a new version. */
export type MapFailure = 'unsupported' | 'unavailable'

/** The map library gives this name to its error when the browser has no WebGL. */
function failureOf(error: Error): MapFailure {
    return error.name === 'GPUInitializationError' ? 'unsupported' : 'unavailable'
}

/** Says why the diagram is in the place of the map; reloading is only offered if it can bring it. */
function MapFailureNotice({ failure }: { readonly failure: MapFailure }) {
    if (failure === 'unsupported') {
        return <Card><Notice>Este navegador no puede mostrar el mapa, así que te enseñamos el esquema de la red.</Notice></Card>
    }

    return (
        <Card>
            <Notice>No se ha podido cargar el mapa. Recarga la página para verlo; mientras tanto, aquí tienes el esquema de la red.</Notice>
            <Button onClick={() => globalThis.location.reload()}>Recargar página</Button>
        </Card>
    )
}

interface NetworkStageProps {
    readonly map: TransportMap
    readonly statuses: LineStatus[]
    /** Lines of the user. */
    readonly mine: ReadonlySet<number>
    /** The status of the lines is not known yet. */
    readonly neutral: boolean
    readonly selectedIds: readonly number[]
    /** The line that is open, whose stops are drawn. */
    readonly openLine?: LineView
    readonly onOpen: (lineId: number) => void
    /** Why the map failed, if it did: the diagram takes its place. */
    readonly failure?: MapFailure
    readonly onFailure: (failure: MapFailure) => void
    /** The map is one more part of a page that scrolls, and not its background. */
    readonly sharesScroll: boolean
    /** Whether the geometry must be requested now: on phones, only when the map is unfolded. */
    readonly active: boolean
    /** The cards (by their id) that float over the left of the map: neither the framing nor the plates end up under them. */
    readonly coveredBy?: readonly string[]
    /** Space covered by the floating panels, to frame the map without ending up under them. */
    readonly inset?: { readonly top: number; readonly right: number; readonly bottom: number; readonly left: number }
}

/**
 * What takes the center of the screen: the real map if some line has geometry and, if not (or if it fails), the
 * generated diagram. This way a map without geometry looks as always and nothing is made up.
 */
export function NetworkStage({ map, statuses, mine, neutral, selectedIds, openLine, onOpen, failure, onFailure, sharesScroll, active, inset, coveredBy }: NetworkStageProps) {
    const drawable = !failure && map.lines.some(line => line.hasGeometry)
    const geometry = useGeometry(map.id, active && drawable)
    const dark = useMediaQuery('(prefers-color-scheme: dark)')
    const diagram = <NetworkDiagram name={map.name} statuses={bySeverity(statuses)} mine={mine} neutral={neutral} />
    const waiting = (
        <Loading label="Cargando el mapa…">
            <DiagramSkeleton />
        </Loading>
    )

    if (failure) return <div className={shared.stack}><MapFailureNotice failure={failure} />{diagram}</div>
    if (!drawable) return diagram

    if (geometry.error) {
        return (
            <>
                <Retry error={geometry.error} retry={geometry.reload} />
                {diagram}
            </>
        )
    }

    if (!geometry.data) return waiting

    return (
        <ErrorBoundary fallback={diagram} onError={error => onFailure(failureOf(error))}>
            <Suspense fallback={waiting}>
                {/* The colors of the map are drawn when it is created: with another theme, it is another map. */}
                <NetworkMap
                    key={dark ? 'dark' : 'light'}
                    name={map.name}
                    geometry={geometry.data}
                    bounds={map.bounds}
                    statuses={statuses}
                    mine={mine}
                    neutral={neutral}
                    selectedIds={selectedIds}
                    openLine={openLine}
                    onOpen={onOpen}
                    inset={inset}
                    coveredBy={coveredBy}
                    sharesScroll={sharesScroll}
                />
            </Suspense>
        </ErrorBoundary>
    )
}
