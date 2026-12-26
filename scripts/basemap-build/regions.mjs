// Says which part of Spain the detailed map covers at each zoom, from the paths of the lines of Renfe (shapes.txt of its
// GTFS zip). The closer the zoom, the more a tile weighs and the less a rider looks far from the lines:
//   spain.json      all Spain, for the general view
//   networks.json   the rectangle of each network with a margin
//   lines.json      what is near the lines, and the region of Madrid, which also has EMT and Metro
//
//   node regions.mjs <shapes.txt> <output folder>
import { readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { pathToFileURL } from 'node:url'

/** frontend/src/model/mapView.ts (SPAIN_COVERAGE) keeps the map inside this rectangle: change both together. */
const SPAIN = [-9.6, 35.8, 7.7, 44]
const MADRID = [-4.6, 39.8, -3, 41]
/** In degrees: about 30 km, what a wide screen shows around a line at the first of the zooms that use it. */
const NETWORK_MARGIN = 0.3
const LINE_MARGIN_KM = 10
/** The lines are followed in squares of this side, in degrees. */
const CELL = 0.05
const KM_PER_DEGREE = 111

function rectangle([west, south, east, north]) {
    return [[[west, south], [east, south], [east, north], [west, north], [west, south]]]
}

function widened([west, south, east, north], margin) {
    return [west - margin, south - margin, east + margin, north + margin]
}

function nearCell(cell) {
    const [west, south] = cell.split(',').map(index => index * CELL)
    const latitudeMargin = LINE_MARGIN_KM / KM_PER_DEGREE
    const longitudeMargin = latitudeMargin / Math.cos(south * Math.PI / 180)

    return [west - longitudeMargin, south - latitudeMargin, west + CELL + longitudeMargin, south + CELL + latitudeMargin]
}

/** The rectangles ([west, south, east, north]) of each region, from the content of shapes.txt. */
export function regionsOf(shapes) {
    const cells = new Set()
    const networks = new Map()

    for (const row of shapes.split('\n').slice(1)) {
        const [shape, latitude, longitude] = row.split(',')
        if (!longitude) continue

        // The id of a shape starts with its network: 10_C5
        const network = shape.trim().split('_')[0]
        const [lon, lat] = [Number(longitude), Number(latitude)]
        const [west, south, east, north] = networks.get(network) ?? [lon, lat, lon, lat]

        networks.set(network, [Math.min(west, lon), Math.min(south, lat), Math.max(east, lon), Math.max(north, lat)])
        cells.add(`${Math.floor(lon / CELL)},${Math.floor(lat / CELL)}`)
    }

    if (networks.size === 0) throw new Error('there are no lines in the shapes')

    return {
        spain: [SPAIN],
        networks: [...networks.values()].map(network => widened(network, NETWORK_MARGIN)),
        lines: [...[...cells].map(nearCell), MADRID],
    }
}

/** Writes each region as the GeoJSON that `pmtiles extract --region` reads. */
export function writeRegions(shapesFile, output) {
    for (const [name, rectangles] of Object.entries(regionsOf(readFileSync(shapesFile, 'utf8')))) {
        writeFileSync(join(output, `${name}.json`), JSON.stringify({ type: 'MultiPolygon', coordinates: rectangles.map(rectangle) }))
        console.log(`Base map: ${rectangles.length} rectangles in ${name}`)
    }
}

if (import.meta.url === pathToFileURL(process.argv[1] ?? '').href) writeRegions(process.argv[2], process.argv[3])
