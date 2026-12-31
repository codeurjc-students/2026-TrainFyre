/**
 * The style of the map. The base map comes from PMTiles files that the server itself serves (`/basemap`), so the
 * browser requests nothing from third parties. It has no text labels: it needs no fonts or icons and leaves the
 * leading role to the line codes. It is a list of data for MapLibre, without screen logic.
 */
import { SEVERITY_HALO } from './mapView'

import type { ExpressionSpecification, FilterSpecification, LayerSpecification, StyleSpecification } from 'maplibre-gl'

export const WORLD_SOURCE = 'world'
export const SPAIN_SOURCE = 'spain'
export const LINES_SOURCE = 'lines'
export const STOPS_SOURCE = 'stops'

export const LINE_LAYERS = {
    halo: 'lines-halo',
    casing: 'lines-casing',
    line: 'lines-line',
    hoverCasing: 'lines-hover-casing',
    hover: 'lines-hover',
    selected: 'lines-selected',
    selectedLine: 'lines-selected-line',
    hit: 'lines-hit',
} as const

export const STOP_LAYERS = { dot: 'stops-dot', hit: 'stops-hit' } as const

export const ATTRIBUTION = '© <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> · <a href="https://protomaps.com">Protomaps</a>'

/** The world is only useful as context: closer it looks blurry, so it recedes on zooming in. */
const WORLD_MAX_ZOOM = 8

interface Palette {
    readonly land: string
    readonly water: string
    readonly green: string
    readonly building: string
    readonly road: string
    readonly roadCasing: string
    readonly rail: string
    readonly boundary: string
    /** The outline of the lines: ink on the light map, light ink on the dark one. */
    readonly outline: string
    /** The inside of a stop, against its outline. */
    readonly stop: string
}

/** The colors of the base map and of the outline of the lines, in the light and the dark theme. */
const PALETTES: Readonly<Record<'light' | 'dark', Palette>> = {
    light: {
        land: '#eef1f4',
        water: '#b7cde0',
        green: '#d8e6d9',
        building: '#e3e8ed',
        road: '#ffffff',
        roadCasing: '#d5dce4',
        rail: '#b9c4cf',
        boundary: '#b3bfcb',
        outline: '#12263a',
        stop: '#ffffff',
    },
    dark: {
        land: '#0f1c27',
        water: '#0d3a59',
        green: '#143024',
        building: '#16293a',
        road: '#21394e',
        roadCasing: '#0a141d',
        rail: '#35495c',
        boundary: '#3b566e',
        outline: '#e8eef4',
        stop: '#0f1c27',
    },
}

const GREEN_KINDS = [
    'park', 'nature_reserve', 'forest', 'wood', 'grassland', 'grass', 'garden', 'golf_course', 'scrub', 'meadow', 'cemetery',
    'recreation_ground', 'village_green',
]
/** The Protomaps layers mix geometries: a river is a line and, if it is filled, it is closed and becomes a blot. */
const POLYGONS: FilterSpecification = ['==', ['geometry-type'], 'Polygon']
const LINES: FilterSpecification = ['==', ['geometry-type'], 'LineString']
const ROAD_KINDS = ['minor_road', 'medium_road', 'major_road', 'highway'] as const

function zoomWidth(...stops: [number, unknown][]): ExpressionSpecification {
    return ['interpolate', ['exponential', 1.5], ['zoom'], ...stops.flat()] as ExpressionSpecification
}

function layerOf(source: string, id: string, rest: Record<string, unknown>): LayerSpecification {
    return { id: `${source}-${id}`, source, 'source-layer': rest['source-layer'], ...rest } as LayerSpecification
}

/** The base map layers of a tile file, from bottom to top. */
function basemapLayers(source: string, colors: Palette, maxzoom?: number): LayerSpecification[] {
    const limit = maxzoom === undefined ? {} : { maxzoom }
    const roads = ROAD_KINDS.flatMap((kind, index) => {
        const width = [0.6 + index * 0.4, 1.4 + index * 1.2, 4 + index * 3]
        const base = { 'source-layer': 'roads', filter: ['==', ['get', 'kind'], kind] as FilterSpecification, ...limit }

        return [
            layerOf(source, `${kind}-casing`, {
                ...base, type: 'line', minzoom: kind === 'minor_road' ? 13 : 8,
                paint: { 'line-color': colors.roadCasing, 'line-width': zoomWidth([8, width[0] + 0.6], [14, width[1] + 1.2], [18, width[2] + 2]) },
            }),
            layerOf(source, kind, {
                ...base, type: 'line', minzoom: kind === 'minor_road' ? 13 : 8,
                paint: { 'line-color': colors.road, 'line-width': zoomWidth([8, width[0]], [14, width[1]], [18, width[2]]) },
            }),
        ]
    })

    return [
        layerOf(source, 'earth', { 'source-layer': 'earth', type: 'fill', filter: POLYGONS, paint: { 'fill-color': colors.land }, ...limit }),
        layerOf(source, 'green', {
            'source-layer': 'landuse', type: 'fill', filter: ['all', POLYGONS, ['in', ['get', 'kind'], ['literal', GREEN_KINDS]]],
            paint: { 'fill-color': colors.green }, ...limit,
        }),
        layerOf(source, 'water', { 'source-layer': 'water', type: 'fill', filter: POLYGONS, paint: { 'fill-color': colors.water }, ...limit }),
        layerOf(source, 'waterways', {
            'source-layer': 'water', type: 'line', filter: LINES, layout: { 'line-cap': 'round', 'line-join': 'round' },
            paint: { 'line-color': colors.water, 'line-width': zoomWidth([8, 1], [14, 3], [18, 10]) }, ...limit,
        }),
        layerOf(source, 'rail', {
            'source-layer': 'roads', type: 'line', minzoom: 10, filter: ['==', ['get', 'kind'], 'rail'],
            paint: { 'line-color': colors.rail, 'line-width': zoomWidth([10, 0.6], [14, 1.2], [18, 3]) }, ...limit,
        }),
        ...roads,
        layerOf(source, 'buildings', {
            'source-layer': 'buildings', type: 'fill', minzoom: 14, filter: POLYGONS, paint: { 'fill-color': colors.building }, ...limit,
        }),
        layerOf(source, 'boundaries', {
            'source-layer': 'boundaries', type: 'line', maxzoom: 12,
            paint: { 'line-color': colors.boundary, 'line-width': 1, 'line-dasharray': [3, 2] },
        }),
    ]
}

/** A single muted tone for the context lines when the color of the API does not tell them apart. */
export const MUTED_COLOR = '#6f869d'

/** Drawing of the lines: severity halo, ink outline, color of the line, hover highlight and the chosen one. */
export function lineLayers(outline: string = PALETTES.light.outline): LayerSpecification[] {
    const width = (quiet: number, base: number, strong: number): ExpressionSpecification => [
        'match', ['get', 'emphasis'], 'quiet', quiet, ['mine', 'affected'], strong, base,
    ]
    const mutedOr = (muted: number | string, other: ExpressionSpecification | number): ExpressionSpecification =>
        ['case', ['get', 'muted'], muted, other]
    const round = { 'line-cap': 'round', 'line-join': 'round' }

    return [
        {
            id: LINE_LAYERS.halo, source: LINES_SOURCE, type: 'line',
            filter: ['!=', ['get', 'severity'], ''],
            layout: round,
            paint: {
                'line-color': ['match', ['get', 'severity'], ...Object.entries(SEVERITY_HALO).flat(), SEVERITY_HALO.INFORMATIONAL],
                // Among many affected lines (without lines of the rider) the halo is thinner so as not to form a grid.
                'line-width': zoomWidth([8, ['match', ['get', 'emphasis'], 'crowd', 5, 8]], [14, ['match', ['get', 'emphasis'], 'crowd', 10, 16]]),
                'line-opacity': 0.9,
            },
        },
        {
            id: LINE_LAYERS.casing, source: LINES_SOURCE, type: 'line',
            layout: round,
            paint: {
                'line-color': outline,
                'line-width': zoomWidth([8, width(1.6, 3.4, 5.4)], [14, width(2.6, 5, 8)]),
                // The dimmed ones go without an outline: a thin stroke in one tone.
                'line-opacity': mutedOr(0, ['match', ['get', 'emphasis'], 'quiet', 0.35, 'neutral', 0.6, 1]),
            },
        },
        {
            id: LINE_LAYERS.line, source: LINES_SOURCE, type: 'line',
            layout: round,
            paint: {
                'line-color': mutedOr(MUTED_COLOR, ['concat', '#', ['get', 'color']]),
                'line-width': zoomWidth(
                    [8, mutedOr(0.8, width(0.8, 2, 3.4))],
                    [14, mutedOr(1.6, width(1.4, 3, 5.2))],
                ),
                'line-opacity': mutedOr(0.7, ['match', ['get', 'emphasis'], 'quiet', 0.55, 1]),
            },
        },
        {
            // The line under the pointer: ink outline and its full color, so that it stands out among hundreds.
            id: LINE_LAYERS.hoverCasing, source: LINES_SOURCE, type: 'line',
            filter: ['==', ['get', 'lineId'], -1],
            layout: round,
            paint: { 'line-color': outline, 'line-width': zoomWidth([8, 6], [14, 10]) },
        },
        {
            id: LINE_LAYERS.hover, source: LINES_SOURCE, type: 'line',
            filter: ['==', ['get', 'lineId'], -1],
            layout: round,
            paint: { 'line-color': ['concat', '#', ['get', 'color']], 'line-width': zoomWidth([8, 3.4], [14, 6]) },
        },
        {
            // The chosen line (or the ones of an incidence): ink outline with its color on top, so as not to lose which
            // one it is.
            id: LINE_LAYERS.selected, source: LINES_SOURCE, type: 'line',
            filter: selectedFilter([]),
            layout: round,
            paint: { 'line-color': outline, 'line-width': zoomWidth([8, 8], [14, 12]), 'line-opacity': 0.95 },
        },
        {
            id: LINE_LAYERS.selectedLine, source: LINES_SOURCE, type: 'line',
            filter: selectedFilter([]),
            layout: round,
            paint: { 'line-color': ['concat', '#', ['get', 'color']], 'line-width': zoomWidth([8, 4], [14, 7]) },
        },
        {
            // A wide and invisible band: with the finger there is no need to hit a line of two pixels.
            id: LINE_LAYERS.hit, source: LINES_SOURCE, type: 'line',
            paint: { 'line-color': '#000000', 'line-opacity': 0, 'line-width': 18 },
        },
    ] as LayerSpecification[]
}

/** The stops of the line that is open: a dot with the outline of the line, larger the chosen one. */
function stopLayers({ outline, stop }: Palette): LayerSpecification[] {
    const bigger = (dot: number, chosen: number): ExpressionSpecification => ['case', ['get', 'chosen'], chosen, dot]

    return [
        {
            id: STOP_LAYERS.dot, source: STOPS_SOURCE, type: 'circle',
            // The chosen one goes over the ones around it.
            layout: { 'circle-sort-key': bigger(0, 1) },
            paint: {
                'circle-color': stop,
                'circle-radius': zoomWidth([9, bigger(2.5, 8)], [13, bigger(5, 10)]),
                'circle-stroke-color': outline,
                'circle-stroke-width': zoomWidth([9, bigger(1.5, 4)], [13, bigger(3, 5)]),
            },
        },
        {
            // As with the lines: the finger does not need to hit a dot.
            id: STOP_LAYERS.hit, source: STOPS_SOURCE, type: 'circle',
            paint: { 'circle-color': '#000000', 'circle-opacity': 0, 'circle-radius': 16 },
        },
    ]
}

/** The filter that lets only these lines through (the chosen one, or all the ones of an incidence). Without any, it lets nothing through. */
export function selectedFilter(lineIds: readonly number[]): FilterSpecification {
    return ['in', ['get', 'lineId'], ['literal', [...lineIds]]]
}

/** The filter of the line under the pointer (or none). */
export function hoverFilter(lineId: number | undefined): FilterSpecification {
    return ['==', ['get', 'lineId'], lineId ?? -1]
}

/**
 * The complete style: base map (world and Spain) and the empty source of the lines, which is filled when the geometry
 * arrives. `origin` is the one of the server that serves `/basemap`; `dark` chooses the dark palette.
 */
export function mapStyle(origin: string, dark = false): StyleSpecification {
    const colors = PALETTES[dark ? 'dark' : 'light']

    return {
        version: 8,
        sources: {
            [WORLD_SOURCE]: { type: 'vector', url: `pmtiles://${origin}/basemap/world.pmtiles` },
            [SPAIN_SOURCE]: { type: 'vector', url: `pmtiles://${origin}/basemap/spain.pmtiles` },
            [LINES_SOURCE]: { type: 'geojson', data: { type: 'FeatureCollection', features: [] } },
            [STOPS_SOURCE]: { type: 'geojson', data: { type: 'FeatureCollection', features: [] } },
        },
        layers: [
            { id: 'background', type: 'background', paint: { 'background-color': colors.land } },
            ...basemapLayers(WORLD_SOURCE, colors, WORLD_MAX_ZOOM),
            ...basemapLayers(SPAIN_SOURCE, colors),
            ...lineLayers(colors.outline),
            ...stopLayers(colors),
        ],
    }
}
