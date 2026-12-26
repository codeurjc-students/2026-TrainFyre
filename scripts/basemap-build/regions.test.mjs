import assert from 'node:assert/strict'
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { describe, it } from 'node:test'

import { regionsOf, writeRegions } from './regions.mjs'

const HEADER = 'shape_id,shape_pt_lat,shape_pt_lon,shape_pt_sequence'
const ZARAGOZA = ['70_C1,41.70,-1.00,1', '70_C1,41.60,-0.80,2']
const BILBAO = ['60_C1,43.26,-2.93,1', '60_C2,43.35,-3.03,1']
const shapes = (...rows) => [HEADER, ...rows, ''].join('\n')
const contains = ([west, south, east, north], [lon, lat]) => west <= lon && lon <= east && south <= lat && lat <= north
const rounded = rectangle => rectangle.map(value => Number(value.toFixed(2)))

describe('regions of the base map', () => {
    it('each network is one rectangle around all its lines, with a margin of 0.3 degrees', () => {
        const { networks } = regionsOf(shapes(...ZARAGOZA, ...BILBAO))

        assert.deepEqual(networks.map(rounded), [[-1.3, 41.3, -0.5, 42], [-3.33, 42.96, -2.63, 43.65]])
    })

    it('every point of a line has streets around it, up to 10 km, and what is far from the lines has not', () => {
        const { lines } = regionsOf(shapes(...ZARAGOZA))
        const covered = point => lines.some(rectangle => contains(rectangle, point))

        assert.ok(covered([-1, 41.7]))
        assert.ok(covered([-1, 41.78]))
        assert.ok(covered([-0.8, 41.52]))
        assert.ok(!covered([-1, 42]))
    })

    it('the region of Madrid always has streets, because of EMT and Metro', () => {
        const { lines } = regionsOf(shapes(...BILBAO))

        assert.ok(lines.some(rectangle => contains(rectangle, [-3.7, 40.42])))
    })

    it('the general view is the rectangle that the web does not let leave', () => {
        const source = readFileSync(new URL('../../frontend/src/model/mapView.ts', import.meta.url), 'utf8')
        const [, west, south, east, north] = /SPAIN_COVERAGE: Extent = \[\[(.+?), (.+?)\], \[(.+?), (.+?)\]\]/.exec(source)

        assert.deepEqual(regionsOf(shapes(...BILBAO)).spain, [[west, south, east, north].map(Number)])
    })

    it('a file without lines is an error and not an empty map', () => {
        assert.throws(() => regionsOf(shapes()), /no lines/)
    })

    it('each region is written as a closed GeoJSON polygon', context => {
        const folder = mkdtempSync(join(tmpdir(), 'regions-'))
        context.after(() => rmSync(folder, { recursive: true }))
        writeFileSync(join(folder, 'shapes.txt'), shapes(...BILBAO))

        writeRegions(join(folder, 'shapes.txt'), folder)

        for (const name of ['spain', 'networks', 'lines']) {
            const { type, coordinates } = JSON.parse(readFileSync(join(folder, `${name}.json`), 'utf8'))
            assert.equal(type, 'MultiPolygon')
            for (const [ring] of coordinates) {
                assert.equal(ring.length, 5)
                assert.deepEqual(ring[0], ring[4])
            }
        }
    })
})
