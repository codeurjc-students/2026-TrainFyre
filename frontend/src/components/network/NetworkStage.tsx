import { lazy, Suspense } from 'react'

import { useGeometry } from '../../hooks/useMapCatalog'
import { bySeverity } from '../../model'
import { Retry } from '../Retry'
import { DiagramSkeleton, Loading } from '../ui/Skeleton'
import { NetworkDiagram } from './NetworkDiagram'

import type { LineStatus, TransportMap } from '../../model'

// MapLibre weighs about 250 KB: it is only downloaded when there is a map to draw.
const NetworkMap = lazy(() => import('./NetworkMap'))

interface NetworkStageProps {
    readonly map: TransportMap
    readonly statuses: LineStatus[]
    /** Lines of the user. */
    readonly mine: ReadonlySet<number>
    /** The status of the lines is not known yet. */
    readonly neutral: boolean
    readonly selectedIds: readonly number[]
    readonly onSelect: (lineIds: readonly number[]) => void
    /** Whether the geometry must be requested now: on phones, only when the map is unfolded. */
    readonly active: boolean
    /** The elements (by their id) that float over the map: the plates are not placed under them. */
    readonly coveredBy?: readonly string[]
    /** Space covered by the floating panels, to frame the map without ending up under them. */
    readonly inset?: { readonly top: number; readonly right: number; readonly bottom: number; readonly left: number }
}

/**
 * What takes the center of the screen: the real map if some line has geometry and, if not (or if it fails), the
 * generated diagram. This way a map without geometry looks as always and nothing is made up.
 */
export function NetworkStage({ map, statuses, mine, neutral, selectedIds, onSelect, active, inset, coveredBy }: NetworkStageProps) {
    const drawable = map.lines.some(line => line.hasGeometry)
    const geometry = useGeometry(map.id, active && drawable)
    const diagram = <NetworkDiagram name={map.name} statuses={bySeverity(statuses)} mine={mine} neutral={neutral} />
    const waiting = (
        <Loading label="Cargando el mapa…">
            <DiagramSkeleton />
        </Loading>
    )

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
        <Suspense fallback={waiting}>
            <NetworkMap
                name={map.name}
                geometry={geometry.data}
                bounds={map.bounds}
                statuses={statuses}
                mine={mine}
                neutral={neutral}
                selectedIds={selectedIds}
                onSelect={onSelect}
                inset={inset}
                coveredBy={coveredBy}
            />
        </Suspense>
    )
}
