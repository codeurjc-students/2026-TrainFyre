import { lazy, Suspense } from 'react'

import { useGeometry } from '../../hooks/useMapCatalog'
import { bySeverity } from '../../model'
import { Retry } from '../Retry'
import { DiagramSkeleton, Loading } from '../ui/Skeleton'
import { NetworkDiagram } from './NetworkDiagram'

import type { LineStatus, TransportMap } from '../../model'

// MapLibre pesa unos 250 KB: solo se descarga cuando hay un mapa que dibujar.
const NetworkMap = lazy(() => import('./NetworkMap'))

interface NetworkStageProps {
    readonly map: TransportMap
    readonly statuses: LineStatus[]
    /** Líneas del usuario. */
    readonly mine: ReadonlySet<number>
    /** Aún no se conoce el estado de las líneas. */
    readonly neutral: boolean
    readonly selectedIds: readonly number[]
    readonly onSelect: (lineIds: readonly number[]) => void
    /** Si el trazado debe pedirse ya: en el móvil, solo cuando el mapa está desplegado. */
    readonly active: boolean
    /** Los elementos (por su id) que flotan sobre el mapa: las placas no se ponen debajo de ellos. */
    readonly coveredBy?: readonly string[]
    /** Espacio que tapan los paneles flotantes, para encuadrar sin quedar debajo. */
    readonly inset?: { readonly top: number; readonly right: number; readonly bottom: number; readonly left: number }
}

/**
 * Lo que ocupa el centro de la pantalla: el mapa real si alguna línea tiene trazado y, si no (o si falla), el
 * esquema generado. Así un mapa sin geometría se ve como siempre y no se inventa nada.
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
