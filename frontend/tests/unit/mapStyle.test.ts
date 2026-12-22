import { describe, expect, it } from 'vitest'

import { ATTRIBUTION, hoverFilter, LINE_LAYERS, LINES_SOURCE, lineLayers, mapStyle, MADRID_SOURCE, MUTED_COLOR, selectedFilter, WORLD_SOURCE } from '../../src/model/mapStyle'

const style = mapStyle('https://localhost')

describe('style of the map', () => {
    it('the base map comes from the files of the server itself and from nobody else', () => {
        const urls = Object.values(style.sources).flatMap(source => ('url' in source && source.url ? [source.url] : []))

        expect(style.sprite).toBeUndefined()
        expect(urls).toEqual(['pmtiles://https://localhost/basemap/world.pmtiles', 'pmtiles://https://localhost/basemap/madrid.pmtiles'])
    })

    it('has no text labels, so it needs no fonts', () => {
        expect(style.layers.filter(layer => layer.type === 'symbol')).toEqual([])
        expect(style.glyphs).toBeUndefined()
    })

    it('every layer points to a source that exists and its identifiers are not repeated', () => {
        const ids = style.layers.map(layer => layer.id)
        const sources = style.layers.flatMap(layer => ('source' in layer ? [layer.source] : []))

        expect(new Set(ids).size).toBe(ids.length)
        expect(sources.every(source => source in style.sources)).toBe(true)
    })

    it('draws the world under Madrid and the lines on top of everything, with the touch band at the end', () => {
        const ids = style.layers.map(layer => layer.id)

        expect(ids[0]).toBe('background')
        expect(ids.findIndex(id => id.startsWith(`${WORLD_SOURCE}-`))).toBeLessThan(ids.findIndex(id => id.startsWith(`${MADRID_SOURCE}-`)))
        expect(ids.slice(-Object.keys(LINE_LAYERS).length)).toEqual(Object.values(LINE_LAYERS))
        expect(ids.at(-1)).toBe(LINE_LAYERS.hit)
    })

    it('removes the world on zooming in and does not limit the detail of Madrid', () => {
        const world = style.layers.filter(layer => 'source' in layer && layer.source === WORLD_SOURCE)
        const madrid = style.layers.filter(layer => 'source' in layer && layer.source === MADRID_SOURCE)

        expect(world.every(layer => layer.maxzoom === 8 || layer.id.endsWith('boundaries'))).toBe(true)
        expect(madrid.some(layer => layer.maxzoom === 8)).toBe(false)
    })

    it('only fills polygons: a river is a line and, when filled, becomes a blue blot', () => {
        const fills = style.layers.filter(layer => layer.type === 'fill')

        expect(fills.length).toBeGreaterThan(0)
        for (const layer of fills) {
            expect(JSON.stringify((layer as { filter?: unknown }).filter)).toContain(JSON.stringify(['==', ['geometry-type'], 'Polygon']))
        }
    })

    it('draws the rivers as lines of the color of the water, under the streets', () => {
        const ids = style.layers.map(layer => layer.id)
        const rivers = style.layers.find(layer => layer.id === `${MADRID_SOURCE}-waterways`)

        expect(rivers).toMatchObject({ type: 'line', 'source-layer': 'water', filter: ['==', ['geometry-type'], 'LineString'], paint: { 'line-color': '#b7cde0' } })
        expect(ids.indexOf(`${MADRID_SOURCE}-waterways`)).toBeLessThan(ids.indexOf(`${MADRID_SOURCE}-minor_road-casing`))
    })

    it('draws the railways, which help to find the way in a transport application', () => {
        expect(style.layers.find(layer => layer.id === `${MADRID_SOURCE}-rail`))
            .toMatchObject({ type: 'line', 'source-layer': 'roads', filter: ['==', ['get', 'kind'], 'rail'] })
    })

    it('has the attribution to OpenStreetMap and Protomaps, which the map control shows at any zoom', () => {
        expect(ATTRIBUTION).toContain('OpenStreetMap')
        expect(ATTRIBUTION).toContain('Protomaps')
    })

    it('the source of the lines starts empty', () => {
        expect(style.sources[LINES_SOURCE]).toMatchObject({ type: 'geojson', data: { type: 'FeatureCollection', features: [] } })
    })
})

describe('dark theme of the map', () => {
    const dark = mapStyle('https://localhost', true)
    const background = (spec: typeof style) => (spec.layers[0] as { paint: Record<string, string> }).paint['background-color']
    const outlines = (spec: typeof style) => spec.layers
        .filter(layer => [LINE_LAYERS.casing, LINE_LAYERS.hoverCasing, LINE_LAYERS.selected].includes(layer.id as never))
        .map(layer => (layer as { paint: Record<string, string> }).paint['line-color'])

    it('uses a dark and a light background depending on the theme', () => {
        expect(background(style)).toBe('#eef1f4')
        expect(background(dark)).toBe('#0f1c27')
    })

    it('outlines the lines with dark ink on the light map and with light ink on the dark one', () => {
        expect(outlines(style)).toEqual(['#12263a', '#12263a', '#12263a'])
        expect(outlines(dark)).toEqual(['#e8eef4', '#e8eef4', '#e8eef4'])
    })

    it('keeps the same layers in both themes', () => {
        expect(dark.layers.map(layer => layer.id)).toEqual(style.layers.map(layer => layer.id))
    })
})

describe('layers of the lines', () => {
    const layers = lineLayers()

    it('the halo is only painted for the lines with a severity', () => {
        expect(layers[0]).toMatchObject({ id: LINE_LAYERS.halo, filter: ['!=', ['get', 'severity'], ''] })
    })

    it('the color of the line is the one the API sends except in the dimmed ones, which have a single tone without an outline', () => {
        const line = layers.find(layer => layer.id === LINE_LAYERS.line)

        expect(line).toMatchObject({ paint: { 'line-color': ['case', ['get', 'muted'], MUTED_COLOR, ['concat', '#', ['get', 'color']]] } })
        expect(layers.find(layer => layer.id === LINE_LAYERS.casing)).toMatchObject({ paint: { 'line-opacity': ['case', ['get', 'muted'], 0, expect.anything()] } })
    })

    it('the touch band is invisible and wider than any line', () => {
        expect(layers.at(-1)).toMatchObject({ id: LINE_LAYERS.hit, paint: { 'line-opacity': 0, 'line-width': 18 } })
    })

    it('the filter of the chosen line lets none through if there is no selection', () => {
        expect(selectedFilter([7, 9])).toEqual(['in', ['get', 'lineId'], ['literal', [7, 9]]])
        expect(selectedFilter([])).toEqual(['in', ['get', 'lineId'], ['literal', []]])
        expect(hoverFilter(undefined)).toEqual(['==', ['get', 'lineId'], -1])
        expect(hoverFilter(4)).toEqual(['==', ['get', 'lineId'], 4])
    })
})

describe('highlight on hover', () => {
    it('there are two layers, outline and color, which let no line through until they are given one', () => {
        const hover = lineLayers().filter(layer => [LINE_LAYERS.hoverCasing, LINE_LAYERS.hover].includes(layer.id as never))

        expect(hover.map(layer => layer.id)).toEqual([LINE_LAYERS.hoverCasing, LINE_LAYERS.hover])
        expect(hover.every(layer => JSON.stringify((layer as { filter: unknown }).filter) === JSON.stringify(hoverFilter(undefined)))).toBe(true)
    })

    it('are above the normal drawing and below the chosen line', () => {
        const ids = lineLayers().map(layer => layer.id)

        expect(ids.indexOf(LINE_LAYERS.hover)).toBeGreaterThan(ids.indexOf(LINE_LAYERS.line))
        expect(ids.indexOf(LINE_LAYERS.hover)).toBeLessThan(ids.indexOf(LINE_LAYERS.selected))
    })
})

describe('chosen line', () => {
    it('has an ink outline and, on top, its color, so as not to lose which one it is', () => {
        const ids = lineLayers().map(layer => layer.id)
        const color = lineLayers().find(layer => layer.id === LINE_LAYERS.selectedLine)

        expect(ids.indexOf(LINE_LAYERS.selectedLine)).toBe(ids.indexOf(LINE_LAYERS.selected) + 1)
        expect(color).toMatchObject({ paint: { 'line-color': ['concat', '#', ['get', 'color']] } })
    })
})
