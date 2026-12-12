/**
 * El estilo del mapa. El mapa base viene de ficheros PMTiles que sirve el propio servidor (`/basemap`), así que el
 * navegador no pide nada a terceros. No lleva etiquetas de texto: no necesita fuentes ni iconos y deja el
 * protagonismo a los códigos de línea. Es una lista de datos para MapLibre, sin lógica de pantalla.
 */
import { SEVERITY_HALO } from './mapView'

import type { ExpressionSpecification, FilterSpecification, LayerSpecification, StyleSpecification } from 'maplibre-gl'

export const WORLD_SOURCE = 'world'
export const MADRID_SOURCE = 'madrid'
export const LINES_SOURCE = 'lines'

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

export const ATTRIBUTION = '© <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> · <a href="https://protomaps.com">Protomaps</a>'

/** El mundo solo vale de contexto: más cerca se ve borroso, así que se retira al acercarse. */
const WORLD_MAX_ZOOM = 8

const COLORS = {
    land: '#eef1f4',
    water: '#cfdbe6',
    green: '#e2e9e3',
    building: '#e3e8ed',
    road: '#ffffff',
    roadCasing: '#d5dce4',
    boundary: '#b3bfcb',
} as const

const GREEN_KINDS = ['park', 'nature_reserve', 'forest', 'wood', 'grassland', 'grass', 'garden', 'golf_course']
const ROAD_KINDS = ['minor_road', 'medium_road', 'major_road', 'highway'] as const

function zoomWidth(...stops: [number, unknown][]): ExpressionSpecification {
    return ['interpolate', ['exponential', 1.5], ['zoom'], ...stops.flat()] as ExpressionSpecification
}

function layerOf(source: string, id: string, rest: Record<string, unknown>): LayerSpecification {
    return { id: `${source}-${id}`, source, 'source-layer': rest['source-layer'], ...rest } as LayerSpecification
}

/** Las capas del mapa base de un fichero de teselas, de abajo arriba. */
function basemapLayers(source: string, maxzoom?: number): LayerSpecification[] {
    const limit = maxzoom === undefined ? {} : { maxzoom }
    const roads = ROAD_KINDS.flatMap((kind, index) => {
        const width = [0.6 + index * 0.4, 1.4 + index * 1.2, 4 + index * 3]
        const base = { 'source-layer': 'roads', filter: ['==', ['get', 'kind'], kind] as FilterSpecification, ...limit }

        return [
            layerOf(source, `${kind}-casing`, {
                ...base, type: 'line', minzoom: kind === 'minor_road' ? 13 : 8,
                paint: { 'line-color': COLORS.roadCasing, 'line-width': zoomWidth([8, width[0] + 0.6], [14, width[1] + 1.2], [18, width[2] + 2]) },
            }),
            layerOf(source, kind, {
                ...base, type: 'line', minzoom: kind === 'minor_road' ? 13 : 8,
                paint: { 'line-color': COLORS.road, 'line-width': zoomWidth([8, width[0]], [14, width[1]], [18, width[2]]) },
            }),
        ]
    })

    return [
        layerOf(source, 'earth', { 'source-layer': 'earth', type: 'fill', paint: { 'fill-color': COLORS.land }, ...limit }),
        layerOf(source, 'green', {
            'source-layer': 'landuse', type: 'fill', filter: ['in', ['get', 'kind'], ['literal', GREEN_KINDS]],
            paint: { 'fill-color': COLORS.green }, ...limit,
        }),
        layerOf(source, 'water', { 'source-layer': 'water', type: 'fill', paint: { 'fill-color': COLORS.water }, ...limit }),
        ...roads,
        layerOf(source, 'buildings', {
            'source-layer': 'buildings', type: 'fill', minzoom: 14, paint: { 'fill-color': COLORS.building }, ...limit,
        }),
        layerOf(source, 'boundaries', {
            'source-layer': 'boundaries', type: 'line', maxzoom: 12,
            paint: { 'line-color': COLORS.boundary, 'line-width': 1, 'line-dasharray': [3, 2] },
        }),
    ]
}

/** Un solo tono apagado para las líneas de contexto cuando el color de la API no distingue unas de otras. */
export const MUTED_COLOR = '#6f869d'

/** Dibujo de las líneas: halo de gravedad, contorno de tinta, color de la línea, resaltado al pasar el ratón y la elegida. */
export function lineLayers(): LayerSpecification[] {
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
                // Entre muchas afectadas (sin líneas del viajero) el halo es más fino para no formar una reja.
                'line-width': zoomWidth([8, ['match', ['get', 'emphasis'], 'crowd', 5, 8]], [14, ['match', ['get', 'emphasis'], 'crowd', 10, 16]]),
                'line-opacity': 0.9,
            },
        },
        {
            id: LINE_LAYERS.casing, source: LINES_SOURCE, type: 'line',
            layout: round,
            paint: {
                'line-color': '#12263a',
                'line-width': zoomWidth([8, width(1.6, 3.4, 5.4)], [14, width(2.6, 5, 8)]),
                // Las apagadas van sin contorno: un trazo fino y de un tono.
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
            // La línea bajo el puntero: contorno de tinta y su color entero, para que destaque entre cientos.
            id: LINE_LAYERS.hoverCasing, source: LINES_SOURCE, type: 'line',
            filter: ['==', ['get', 'lineId'], -1],
            layout: round,
            paint: { 'line-color': '#12263a', 'line-width': zoomWidth([8, 6], [14, 10]) },
        },
        {
            id: LINE_LAYERS.hover, source: LINES_SOURCE, type: 'line',
            filter: ['==', ['get', 'lineId'], -1],
            layout: round,
            paint: { 'line-color': ['concat', '#', ['get', 'color']], 'line-width': zoomWidth([8, 3.4], [14, 6]) },
        },
        {
            // La línea elegida (o las de una incidencia): contorno de tinta con su color por encima, para no perder
            // cuál es.
            id: LINE_LAYERS.selected, source: LINES_SOURCE, type: 'line',
            filter: selectedFilter([]),
            layout: round,
            paint: { 'line-color': '#12263a', 'line-width': zoomWidth([8, 8], [14, 12]), 'line-opacity': 0.95 },
        },
        {
            id: LINE_LAYERS.selectedLine, source: LINES_SOURCE, type: 'line',
            filter: selectedFilter([]),
            layout: round,
            paint: { 'line-color': ['concat', '#', ['get', 'color']], 'line-width': zoomWidth([8, 4], [14, 7]) },
        },
        {
            // Una banda ancha e invisible: con el dedo no hay que acertar en una línea de dos píxeles.
            id: LINE_LAYERS.hit, source: LINES_SOURCE, type: 'line',
            paint: { 'line-color': '#000000', 'line-opacity': 0, 'line-width': 18 },
        },
    ] as LayerSpecification[]
}

/** El filtro que deja pasar solo estas líneas (la elegida, o todas las de una incidencia). Sin ninguna, no deja pasar nada. */
export function selectedFilter(lineIds: readonly number[]): FilterSpecification {
    return ['in', ['get', 'lineId'], ['literal', [...lineIds]]]
}

/** El filtro de la línea bajo el puntero (o ninguna). */
export function hoverFilter(lineId: number | undefined): FilterSpecification {
    return ['==', ['get', 'lineId'], lineId ?? -1]
}

/**
 * El estilo completo: mapa base (mundo y Madrid) y la fuente vacía de las líneas, que se rellena al llegar el trazado.
 * `origin` es el del servidor que sirve `/basemap`.
 */
export function mapStyle(origin: string): StyleSpecification {
    return {
        version: 8,
        sources: {
            [WORLD_SOURCE]: { type: 'vector', url: `pmtiles://${origin}/basemap/world.pmtiles`, attribution: ATTRIBUTION },
            [MADRID_SOURCE]: { type: 'vector', url: `pmtiles://${origin}/basemap/madrid.pmtiles` },
            [LINES_SOURCE]: { type: 'geojson', data: { type: 'FeatureCollection', features: [] } },
        },
        layers: [
            { id: 'background', type: 'background', paint: { 'background-color': COLORS.land } },
            ...basemapLayers(WORLD_SOURCE, WORLD_MAX_ZOOM),
            ...basemapLayers(MADRID_SOURCE),
            ...lineLayers(),
        ],
    }
}
