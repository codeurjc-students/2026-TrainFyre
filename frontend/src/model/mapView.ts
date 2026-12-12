/**
 * Lo que el mapa dibuja y cómo se destaca. Es lógica pura: la biblioteca de mapas solo recibe el resultado.
 * Las líneas del viajero y las afectadas se ven gruesas y el resto se retira; si nada destaca, todas se ven
 * igual, porque retirarlas todas no diría nada.
 */
import { plateColors } from './color'
import { severityRank } from './network'

import type { PlateColors } from './color'
import type { GeoPath, LineFeature, LineFeatureCollection, LineFeatureProperties, MapBounds, Severity } from './types'
import type { LineStatus } from './network'

/** Con menos colores distintos que estos, el color de las líneas no sirve para distinguirlas. */
export const MIN_DISTINCT_COLORS = 4

/** Con más líneas afectadas que estas y ninguna del viajero, el énfasis fuerte de todas ya no distingue ninguna. */
export const CROWD_THRESHOLD = 12

/** Cómo se destaca una línea en el mapa. «crowd»: afectada, pero entre muchas, así que se dibuja más fina. */
export type Emphasis = 'mine' | 'affected' | 'crowd' | 'quiet' | 'neutral'

export interface DecoratedProperties extends LineFeatureProperties {
    emphasis: Emphasis
    /** La gravedad de su incidencia vigente, o vacío si va bien (o aún no se sabe). */
    severity: Severity | ''
    /** Se dibuja en un tono apagado: no destaca y el color de su mapa no distingue unas líneas de otras. */
    muted: boolean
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
    /** Es una línea del viajero. */
    readonly mine: boolean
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

        return { ...feature, properties: { ...feature.properties, emphasis, severity: neutral ? '' : (status?.severity ?? ''), muted: false } }
    })
    const anyStands = features.some(feature => feature.properties.emphasis !== 'quiet')
    const standing = anyStands
        ? features
        : features.map(feature => ({ ...feature, properties: { ...feature.properties, emphasis: 'neutral' as const } }))
    // Muchas afectadas y ninguna del viajero: el énfasis fuerte de todas formaría una reja que no distingue ninguna.
    const affected = standing.filter(feature => feature.properties.emphasis === 'affected').length
    const crowded = affected > CROWD_THRESHOLD && !standing.some(feature => feature.properties.emphasis === 'mine')
    const final = crowded
        ? standing.map(feature => (feature.properties.emphasis === 'affected'
            ? { ...feature, properties: { ...feature.properties, emphasis: 'crowd' as const } }
            : feature))
        : standing
    // Si casi todas las líneas comparten color, el color no distingue una de otra: las que no destacan se
    // dibujan en un solo tono apagado y el color solo sale donde hay algo que decir.
    const colorless = new Set(collection.features.map(feature => feature.properties.color)).size < MIN_DISTINCT_COLORS

    return {
        type: 'FeatureCollection',
        features: final.map(feature => ({
            ...feature,
            properties: { ...feature.properties, muted: colorless && ['quiet', 'neutral'].includes(feature.properties.emphasis) },
        })),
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

/**
 * Las placas del mapa: las de las líneas que destacan y, si el color de su mapa las distingue, también las de las
 * tranquilas, porque una línea se identifica por su código y nunca solo por su color. Las líneas apagadas (todas del
 * mismo tono) no llevan placa: nada las distingue y sus paneles las nombran.
 */
export function platesOf(collection: DecoratedCollection): Plate[] {
    return collection.features
        .filter(feature => !feature.properties.muted)
        .flatMap(feature => {
            const anchor = anchorOf(feature.geometry.coordinates)
            const { lineId, shortName, color, textColor, severity } = feature.properties

            return anchor ? [{ lineId, shortName, anchor, colors: plateColors(color, textColor), severity, mine: feature.properties.emphasis === 'mine' }] : []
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

export interface ScreenPoint {
    readonly x: number
    readonly y: number
}

/** Lo que ocupa una placa en pantalla, en píxeles: se usa para no amontonarlas. */
export const PLATE_BOX = { width: 76, height: 48 } as const

function overlaps(a: ScreenPoint, b: ScreenPoint, box: { width: number, height: number }): boolean {
    return Math.abs(a.x - b.x) < box.width && Math.abs(a.y - b.y) < box.height
}

/** Un rectángulo de pantalla, en píxeles. */
export interface Rect {
    readonly left: number
    readonly top: number
    readonly right: number
    readonly bottom: number
}

export interface DeclutterOptions {
    /** Lo que ocupa cada placa; por defecto {@link PLATE_BOX}. */
    readonly box?: { readonly width: number, readonly height: number }
    /** La parte de la pantalla que se ve (sin los paneles encima): una placa que cae fuera, o cortada por el borde, se omite. */
    readonly area?: Rect
    /** Zonas de pantalla tapadas por algo que flota encima (una tarjeta): una placa que las toca se omite. */
    readonly avoid?: readonly Rect[]
}

/**
 * Las placas que caben sin taparse. Se reparte el sitio por prioridad: primero las líneas elegidas, luego las del
 * viajero y después las más graves; la que choca con una ya colocada, o cae bajo un panel, se omite (su línea
 * sigue resaltada en el mapa y tiene su panel). Al acercar el mapa caben más.
 */
export function declutter(
    plates: readonly Plate[],
    project: (anchor: readonly [number, number]) => ScreenPoint,
    selected: ReadonlySet<number>,
    { box = PLATE_BOX, area, avoid = [] }: DeclutterOptions = {},
): Plate[] {
    const rank = (plate: Plate) => (selected.has(plate.lineId) ? 2 : 0) + (plate.mine ? 1 : 0)
    const ordered = [...plates].sort((a, b) => {
        const byRank = rank(b) - rank(a)

        if (byRank !== 0) return byRank

        return (b.severity ? severityRank(b.severity) : -1) - (a.severity ? severityRank(a.severity) : -1) || a.lineId - b.lineId
    })
    const touches = (at: ScreenPoint, zone: Rect) => (
        at.x + box.width / 2 > zone.left && at.x - box.width / 2 < zone.right
        && at.y + box.height / 2 > zone.top && at.y - box.height / 2 < zone.bottom
    )
    const fits = (at: ScreenPoint) => (!area || (
        at.x - box.width / 2 >= area.left && at.x + box.width / 2 <= area.right
        && at.y - box.height / 2 >= area.top && at.y + box.height / 2 <= area.bottom
    )) && !avoid.some(zone => touches(at, zone))
    const placed: { plate: Plate, at: ScreenPoint }[] = []

    for (const plate of ordered) {
        const at = project(plate.anchor)

        if (fits(at) && !placed.some(other => overlaps(at, other.at, box))) placed.push({ plate, at })
    }

    return placed.map(entry => entry.plate)
}

/**
 * Lo que cubre el mapa base de Madrid (el mismo rectángulo que `scripts/basemap.sh`: oeste, sur, este, norte).
 * Fuera de él solo hay un mundo de baja resolución, que junto al detalle se ve como un corte.
 */
export const MADRID_COVERAGE: Extent = [[-4.6, 39.8], [-3, 41]]

/** Si el encuadre cabe entero dentro de lo que cubre el mapa base. */
export function isCovered(extent: Extent | undefined, coverage: Extent = MADRID_COVERAGE): boolean {
    return extent !== undefined
        && extent[0][0] >= coverage[0][0] && extent[0][1] >= coverage[0][1]
        && extent[1][0] <= coverage[1][0] && extent[1][1] <= coverage[1][1]
}

/** El encuadre de varias líneas a la vez (lo que ocupan todas juntas). */
export function linesExtent(features: readonly Pick<LineFeature, 'geometry'>[]): Extent | undefined {
    return extentOf(features.flatMap(feature => feature.geometry.coordinates.flat()))
}
