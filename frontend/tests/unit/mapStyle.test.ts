import { describe, expect, it } from 'vitest'

import { ATTRIBUTION, hoverFilter, LINE_LAYERS, LINES_SOURCE, lineLayers, mapStyle, MADRID_SOURCE, MUTED_COLOR, selectedFilter, WORLD_SOURCE } from '../../src/model/mapStyle'

const style = mapStyle('https://localhost')

describe('estilo del mapa', () => {
    it('el mapa base sale de los ficheros del propio servidor y de nadie más', () => {
        const urls = Object.values(style.sources).flatMap(source => ('url' in source && source.url ? [source.url] : []))

        expect(style.sprite).toBeUndefined()
        expect(urls).toEqual(['pmtiles://https://localhost/basemap/world.pmtiles', 'pmtiles://https://localhost/basemap/madrid.pmtiles'])
    })

    it('no lleva etiquetas de texto, así que no necesita fuentes', () => {
        expect(style.layers.filter(layer => layer.type === 'symbol')).toEqual([])
        expect(style.glyphs).toBeUndefined()
    })

    it('todas las capas apuntan a una fuente que existe y sus identificadores no se repiten', () => {
        const ids = style.layers.map(layer => layer.id)
        const sources = style.layers.flatMap(layer => ('source' in layer ? [layer.source] : []))

        expect(new Set(ids).size).toBe(ids.length)
        expect(sources.every(source => source in style.sources)).toBe(true)
    })

    it('dibuja el mundo debajo de Madrid y las líneas encima de todo, con la banda de pulsación al final', () => {
        const ids = style.layers.map(layer => layer.id)

        expect(ids[0]).toBe('background')
        expect(ids.findIndex(id => id.startsWith(`${WORLD_SOURCE}-`))).toBeLessThan(ids.findIndex(id => id.startsWith(`${MADRID_SOURCE}-`)))
        expect(ids.slice(-Object.keys(LINE_LAYERS).length)).toEqual(Object.values(LINE_LAYERS))
        expect(ids.at(-1)).toBe(LINE_LAYERS.hit)
    })

    it('retira el mundo al acercarse y no limita el detalle de Madrid', () => {
        const world = style.layers.filter(layer => 'source' in layer && layer.source === WORLD_SOURCE)
        const madrid = style.layers.filter(layer => 'source' in layer && layer.source === MADRID_SOURCE)

        expect(world.every(layer => layer.maxzoom === 8 || layer.id.endsWith('boundaries'))).toBe(true)
        expect(madrid.some(layer => layer.maxzoom === 8)).toBe(false)
    })

    it('solo rellena polígonos: un río es una línea y, rellenado, sale como una mancha azul', () => {
        const fills = style.layers.filter(layer => layer.type === 'fill')

        expect(fills.length).toBeGreaterThan(0)
        for (const layer of fills) {
            expect(JSON.stringify((layer as { filter?: unknown }).filter)).toContain(JSON.stringify(['==', ['geometry-type'], 'Polygon']))
        }
    })

    it('dibuja los ríos como líneas del color del agua, debajo de las calles', () => {
        const ids = style.layers.map(layer => layer.id)
        const rivers = style.layers.find(layer => layer.id === `${MADRID_SOURCE}-waterways`)

        expect(rivers).toMatchObject({ type: 'line', 'source-layer': 'water', filter: ['==', ['geometry-type'], 'LineString'], paint: { 'line-color': '#b7cde0' } })
        expect(ids.indexOf(`${MADRID_SOURCE}-waterways`)).toBeLessThan(ids.indexOf(`${MADRID_SOURCE}-minor_road-casing`))
    })

    it('dibuja las vías del tren, que ayudan a situarse en una aplicación de transporte', () => {
        expect(style.layers.find(layer => layer.id === `${MADRID_SOURCE}-rail`))
            .toMatchObject({ type: 'line', 'source-layer': 'roads', filter: ['==', ['get', 'kind'], 'rail'] })
    })

    it('lleva la atribución a OpenStreetMap y Protomaps, que el control del mapa muestra con cualquier zoom', () => {
        expect(ATTRIBUTION).toContain('OpenStreetMap')
        expect(ATTRIBUTION).toContain('Protomaps')
    })

    it('la fuente de las líneas empieza vacía', () => {
        expect(style.sources[LINES_SOURCE]).toMatchObject({ type: 'geojson', data: { type: 'FeatureCollection', features: [] } })
    })
})

describe('tema oscuro del mapa', () => {
    const dark = mapStyle('https://localhost', true)
    const background = (spec: typeof style) => (spec.layers[0] as { paint: Record<string, string> }).paint['background-color']
    const outlines = (spec: typeof style) => spec.layers
        .filter(layer => [LINE_LAYERS.casing, LINE_LAYERS.hoverCasing, LINE_LAYERS.selected].includes(layer.id as never))
        .map(layer => (layer as { paint: Record<string, string> }).paint['line-color'])

    it('usa un fondo oscuro y claro según el tema', () => {
        expect(background(style)).toBe('#eef1f4')
        expect(background(dark)).toBe('#0f1c27')
    })

    it('contornea las líneas con tinta oscura sobre el mapa claro y con tinta clara sobre el oscuro', () => {
        expect(outlines(style)).toEqual(['#12263a', '#12263a', '#12263a'])
        expect(outlines(dark)).toEqual(['#e8eef4', '#e8eef4', '#e8eef4'])
    })

    it('conserva las mismas capas en los dos temas', () => {
        expect(dark.layers.map(layer => layer.id)).toEqual(style.layers.map(layer => layer.id))
    })
})

describe('capas de las líneas', () => {
    const layers = lineLayers()

    it('el halo solo se pinta para las líneas con gravedad', () => {
        expect(layers[0]).toMatchObject({ id: LINE_LAYERS.halo, filter: ['!=', ['get', 'severity'], ''] })
    })

    it('el color de la línea es el que manda la API salvo en las apagadas, que llevan un solo tono sin contorno', () => {
        const line = layers.find(layer => layer.id === LINE_LAYERS.line)

        expect(line).toMatchObject({ paint: { 'line-color': ['case', ['get', 'muted'], MUTED_COLOR, ['concat', '#', ['get', 'color']]] } })
        expect(layers.find(layer => layer.id === LINE_LAYERS.casing)).toMatchObject({ paint: { 'line-opacity': ['case', ['get', 'muted'], 0, expect.anything()] } })
    })

    it('la banda de pulsación es invisible y más ancha que cualquier línea', () => {
        expect(layers.at(-1)).toMatchObject({ id: LINE_LAYERS.hit, paint: { 'line-opacity': 0, 'line-width': 18 } })
    })

    it('el filtro de la línea elegida no deja pasar ninguna si no hay selección', () => {
        expect(selectedFilter([7, 9])).toEqual(['in', ['get', 'lineId'], ['literal', [7, 9]]])
        expect(selectedFilter([])).toEqual(['in', ['get', 'lineId'], ['literal', []]])
        expect(hoverFilter(undefined)).toEqual(['==', ['get', 'lineId'], -1])
        expect(hoverFilter(4)).toEqual(['==', ['get', 'lineId'], 4])
    })
})

describe('resaltado al pasar el puntero', () => {
    it('hay dos capas, contorno y color, que no dejan pasar ninguna línea hasta que se les da una', () => {
        const hover = lineLayers().filter(layer => [LINE_LAYERS.hoverCasing, LINE_LAYERS.hover].includes(layer.id as never))

        expect(hover.map(layer => layer.id)).toEqual([LINE_LAYERS.hoverCasing, LINE_LAYERS.hover])
        expect(hover.every(layer => JSON.stringify((layer as { filter: unknown }).filter) === JSON.stringify(hoverFilter(undefined)))).toBe(true)
    })

    it('van encima del dibujo normal y debajo de la línea elegida', () => {
        const ids = lineLayers().map(layer => layer.id)

        expect(ids.indexOf(LINE_LAYERS.hover)).toBeGreaterThan(ids.indexOf(LINE_LAYERS.line))
        expect(ids.indexOf(LINE_LAYERS.hover)).toBeLessThan(ids.indexOf(LINE_LAYERS.selected))
    })
})

describe('línea elegida', () => {
    it('tiene un contorno de tinta y, encima, su color, para no perder cuál es', () => {
        const ids = lineLayers().map(layer => layer.id)
        const color = lineLayers().find(layer => layer.id === LINE_LAYERS.selectedLine)

        expect(ids.indexOf(LINE_LAYERS.selectedLine)).toBe(ids.indexOf(LINE_LAYERS.selected) + 1)
        expect(color).toMatchObject({ paint: { 'line-color': ['concat', '#', ['get', 'color']] } })
    })
})
