/**
 * Lo que el mapa dibuja y cómo se destaca. Es lógica pura: la biblioteca de mapas solo recibe el resultado.
 * Las líneas del viajero y las afectadas se ven gruesas y el resto se retira; si nada destaca, todas se ven
 * igual, porque retirarlas todas no diría nada.
 */
import { plateColors } from './color'

import type { PlateColors } from './color'
import type { GeoPath, LineFeature, LineFeatureCollection, LineFeatureProperties, MapBounds, Severity } from './types'
import type { LineStatus } from './network'

/** Cómo se destaca una línea en el mapa. */
export type Emphasis = 'mine' | 'affected' | 'quiet' | 'neutral'

export interface DecoratedProperties extends LineFeatureProperties {
    emphasis: Emphasis
    /** La gravedad de su incidencia vigente, o vacío si va bien (o aún no se sabe). */
    severity: Severity | ''
}

export interface DecoratedFeature extends Omit<LineFeature, 'properties'> {
    properties: DecoratedProperties
}

export interface DecoratedCollection {
    type: 'FeatureCollection'
    features: DecoratedFeature[]
}

/** Los colores de gravedad de `tokens.css`: el halo de una línea afectada. Nunca naranja. */
export const SEVERITY_HALO: Readonly<Record<Severity, string>> = {
    INFORMATIONAL: '#004b8d',
    LOW: '#fff4b8',
    MODERATE: '#ffd400',
    HIGH: '#c8102e',
    CRITICAL: '#7a0a1e',
}

/** Southwest y northeast como `[oeste, sur]`, `[este, norte]`: el orden que usa la biblioteca de mapas. */
export type Extent = readonly [readonly [number, number], readonly [number, number]]

export interface Plate {
    readonly lineId: number
    readonly shortName: string
    /** `[longitud, latitud]` del punto donde se coloca la placa. */
    readonly anchor: readonly [number, number]
    readonly colors: PlateColors
    readonly severity: Severity | ''
}

function emphasisOf(status: LineStatus | undefined, mine: boolean): Emphasis {
    if (mine) return 'mine'

    return status?.severity ? 'affected' : 'quiet'
}

export function decorate(
    collection: LineFeatureCollection,
    statuses: readonly LineStatus[],
    mineIds: ReadonlySet<number>,
    neutral: boolean,
): DecoratedCollection {
    const byLine = new Map(statuses.map(status => [status.line.id, status]))
    const features = collection.features.map((feature): DecoratedFeature => {
        const status = byLine.get(feature.properties.lineId)
        const emphasis = neutral ? 'neutral' : emphasisOf(status, mineIds.has(feature.properties.lineId))

        return { ...feature, properties: { ...feature.properties, emphasis, severity: neutral ? '' : (status?.severity ?? '') } }
    })
    const anyStands = features.some(feature => feature.properties.emphasis !== 'quiet')

    return {
        type: 'FeatureCollection',
        features: anyStands
            ? features
            : features.map(feature => ({ ...feature, properties: { ...feature.properties, emphasis: 'neutral' as const } })),
    }
}

/** El punto medio del trazado más largo de la línea: ahí se pone su placa. */
export function anchorOf(paths: readonly GeoPath[]): [number, number] | undefined {
    const longest = paths.reduce<GeoPath | undefined>(
        (best, path) => (!best || path.length > best.length ? path : best),
        undefined,
    )

    return longest?.[Math.floor(longest.length / 2)]
}

/** Las placas de las líneas que destacan (las del viajero y las afectadas): las demás no llevan placa. */
export function platesOf(collection: DecoratedCollection): Plate[] {
    return collection.features
        .filter(feature => feature.properties.emphasis === 'mine' || feature.properties.emphasis === 'affected')
        .flatMap(feature => {
            const anchor = anchorOf(feature.geometry.coordinates)
            const { lineId, shortName, color, textColor, severity } = feature.properties

            return anchor ? [{ lineId, shortName, anchor, colors: plateColors(color, textColor), severity }] : []
        })
}

function extentOf(points: readonly (readonly [number, number])[]): Extent | undefined {
    if (points.length === 0) return undefined

    const longitudes = points.map(point => point[0])
    const latitudes = points.map(point => point[1])

    return [[Math.min(...longitudes), Math.min(...latitudes)], [Math.max(...longitudes), Math.max(...latitudes)]]
}

/** El encuadre de un mapa: sus límites si el proveedor los dio; si no, lo que ocupan sus trazados. */
export function mapExtent(bounds: MapBounds | null | undefined, collection: LineFeatureCollection): Extent | undefined {
    if (bounds) return [[bounds.west, bounds.south], [bounds.east, bounds.north]]

    return extentOf(collection.features.flatMap(feature => feature.geometry.coordinates.flat()))
}

/** El encuadre de una sola línea. */
export function lineExtent(feature: Pick<LineFeature, 'geometry'>): Extent | undefined {
    return extentOf(feature.geometry.coordinates.flat())
}
