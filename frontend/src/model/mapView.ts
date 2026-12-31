/**
 * What the map draws and how it stands out. It is pure logic: the map library only receives the result. The lines of
 * the rider and the affected ones look thick and the rest recede; if nothing stands out, all of them look the same,
 * because making them all recede would say nothing.
 */
import { plateColors } from './color'
import { severityRank } from './network'

import type { PlateColors } from './color'
import type { GeoPath, LineFeature, LineFeatureCollection, LineFeatureProperties, MapBounds, Severity } from './types'
import type { LineStatus } from './network'

/** With fewer distinct colors than these, and lines that share them, the color of the lines is no use to tell them apart. */
export const MIN_DISTINCT_COLORS = 4

/** With more affected lines than these and none of the rider, the strong emphasis of all of them no longer tells any apart. */
export const CROWD_THRESHOLD = 12

/** How a line stands out on the map. «crowd»: affected, but among many, so it is drawn thinner. */
export type Emphasis = 'mine' | 'affected' | 'crowd' | 'quiet' | 'neutral'

export interface DecoratedProperties extends LineFeatureProperties {
    emphasis: Emphasis
    /** The severity of its current incidence, or empty if it runs well (or is not known yet). */
    severity: Severity | ''
    /** It is drawn in a muted tone: it does not stand out and the color of its map does not tell some lines from others. */
    muted: boolean
}

export interface DecoratedFeature extends Omit<LineFeature, 'properties'> {
    properties: DecoratedProperties
}

export interface DecoratedCollection {
    type: 'FeatureCollection'
    features: DecoratedFeature[]
}

/** The severity colors of `tokens.css`: the halo of an affected line. Never orange. */
export const SEVERITY_HALO: Readonly<Record<Severity, string>> = {
    INFORMATIONAL: '#004b8d',
    LOW: '#fff4b8',
    MODERATE: '#ffd400',
    HIGH: '#c8102e',
    CRITICAL: '#7a0a1e',
}

/** Southwest and northeast as `[west, south]`, `[east, north]`: the order that the map library uses. */
export type Extent = readonly [readonly [number, number], readonly [number, number]]

export interface Plate {
    readonly lineId: number
    readonly shortName: string
    /** `[longitude, latitude]` of the point where the plate is placed. */
    readonly anchor: readonly [number, number]
    readonly colors: PlateColors
    readonly severity: Severity | ''
    /** It is a line of the rider. */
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
    // Many affected and none of the rider: the strong emphasis of all of them would form a grid that tells none apart.
    const affected = standing.filter(feature => feature.properties.emphasis === 'affected').length
    const crowded = affected > CROWD_THRESHOLD && !standing.some(feature => feature.properties.emphasis === 'mine')
    const final = crowded
        ? standing.map(feature => (feature.properties.emphasis === 'affected'
            ? { ...feature, properties: { ...feature.properties, emphasis: 'crowd' as const } }
            : feature))
        : standing
    // If almost every line shares a color, the color does not tell one from another: the ones that do not stand out are
    // drawn in a single muted tone and the color only appears where there is something to say. In a small network each
    // line may have its own color, and then it does tell them apart.
    const distinctColors = new Set(collection.features.map(feature => feature.properties.color)).size
    const colorless = distinctColors < Math.min(MIN_DISTINCT_COLORS, collection.features.length)

    return {
        type: 'FeatureCollection',
        features: final.map(feature => ({
            ...feature,
            properties: { ...feature.properties, muted: colorless && ['quiet', 'neutral'].includes(feature.properties.emphasis) },
        })),
    }
}

/** With a line open, only that line stands out: the others stay, dimmed and without severity, to go from one to another. */
export function decorateOpen(collection: LineFeatureCollection, statuses: readonly LineStatus[], lineId: number): DecoratedCollection {
    const severity = statuses.find(status => status.line.id === lineId)?.severity ?? ''

    return {
        type: 'FeatureCollection',
        features: collection.features.map((feature): DecoratedFeature => ({
            ...feature,
            properties: {
                ...feature.properties,
                ...(feature.properties.lineId === lineId
                    ? { emphasis: 'mine', severity, muted: false }
                    : { emphasis: 'quiet', severity: '', muted: true }),
            },
        })),
    }
}

/** The middle point of the longest path of the line: its plate goes there. */
export function anchorOf(paths: readonly GeoPath[]): [number, number] | undefined {
    const longest = paths.reduce<GeoPath | undefined>(
        (best, path) => (!best || path.length > best.length ? path : best),
        undefined,
    )

    return longest?.[Math.floor(longest.length / 2)]
}

/**
 * The plates of the map: the ones of the lines that stand out and, if the color of their map tells them apart, also
 * the ones of the quiet lines, because a line is identified by its code and never only by its color. The dimmed lines
 * (all of the same tone) have no plate: nothing tells them apart and their panels name them.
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

/** The framing of a map: its bounds if the provider gave them; if not, what its paths take. */
export function mapExtent(bounds: MapBounds | null | undefined, collection: LineFeatureCollection): Extent | undefined {
    if (bounds) return [[bounds.west, bounds.south], [bounds.east, bounds.north]]

    return extentOf(collection.features.flatMap(feature => feature.geometry.coordinates.flat()))
}

/** The framing of a single line. */
export function lineExtent(feature: Pick<LineFeature, 'geometry'>): Extent | undefined {
    return extentOf(feature.geometry.coordinates.flat())
}

export interface ScreenPoint {
    readonly x: number
    readonly y: number
}

/** What a plate takes on screen, in pixels: it is used so as not to pile them up. */
export const PLATE_BOX = { width: 76, height: 48 } as const

function overlaps(a: ScreenPoint, b: ScreenPoint, box: { width: number, height: number }): boolean {
    return Math.abs(a.x - b.x) < box.width && Math.abs(a.y - b.y) < box.height
}

/** A screen rectangle, in pixels. */
export interface Rect {
    readonly left: number
    readonly top: number
    readonly right: number
    readonly bottom: number
}

export interface DeclutterOptions {
    /** What each plate takes; {@link PLATE_BOX} by default. */
    readonly box?: { readonly width: number, readonly height: number }
    /** The part of the screen that is seen (without the panels on top): a plate that falls outside, or is cut by the edge, is left out. */
    readonly area?: Rect
    /** Screen areas covered by something that floats on top (a card): a plate that touches them is left out. */
    readonly avoid?: readonly Rect[]
}

/**
 * The plates that fit without covering each other. The room is shared by priority: first the chosen lines, then the
 * ones of the rider and then the most serious ones; one that collides with another already placed, or falls under a
 * panel, is left out (its line is still highlighted on the map and has its panel). More fit on zooming in.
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
 * What the base map of Spain covers (the same rectangle as `scripts/basemap-build/regions.mjs`: west, south, east, north).
 * Outside it there is only a low-resolution world, which next to the detail looks like a cut. To the east it goes beyond
 * Spain, so the network of Catalonia can be framed beside the panel that covers the right of the map.
 */
export const SPAIN_COVERAGE: Extent = [[-9.6, 35.8], [7.7, 44]]

/** Whether the whole framing fits inside what the base map covers. */
export function isCovered(extent: Extent | undefined, coverage: Extent = SPAIN_COVERAGE): boolean {
    return extent !== undefined
        && extent[0][0] >= coverage[0][0] && extent[0][1] >= coverage[0][1]
        && extent[1][0] <= coverage[1][0] && extent[1][1] <= coverage[1][1]
}

/** The framing of several lines at once (what they take all together). */
export function linesExtent(features: readonly Pick<LineFeature, 'geometry'>[]): Extent | undefined {
    return extentOf(features.flatMap(feature => feature.geometry.coordinates.flat()))
}
