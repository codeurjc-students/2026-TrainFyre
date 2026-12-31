import { describe, expect, it } from 'vitest'

import { anchorOf, CROWD_THRESHOLD, declutter, decorate, decorateOpen, isCovered, lineExtent, linesExtent, mapExtent, MIN_DISTINCT_COLORS, platesOf, SEVERITY_HALO, SPAIN_COVERAGE } from '../../src/model/mapView'

import type { Plate } from '../../src/model/mapView'
import type { LineStatus } from '../../src/model/network'
import type { LineFeature, LineFeatureCollection, NetworkLine, Severity, TransportMap } from '../../src/model'

function networkLine(id: number): NetworkLine {
    return { id, externalId: `L${id}`, shortName: `L${id}`, longName: 'A - B', type: 'METRO', color: '2DBEF0', textColor: 'FFFFFF' }
}

function feature(id: number, coordinates: [number, number][][] = [[[-3.7, 40.4], [-3.65, 40.45], [-3.6, 40.5]]]): LineFeature {
    return {
        type: 'Feature',
        id,
        properties: { lineId: id, externalId: `L${id}`, shortName: `L${id}`, longName: 'A - B', type: 'METRO', color: '2DBEF0', textColor: 'FFFFFF' },
        geometry: { type: 'MultiLineString', coordinates },
    }
}

const collection = (...ids: number[]): LineFeatureCollection => ({ type: 'FeatureCollection', features: ids.map(id => feature(id)) })
const map = { id: 'm' } as TransportMap
const status = (id: number, severity?: Severity): LineStatus => ({ line: networkLine(id), map, severity })

describe('decorateOpen', () => {
    it('makes the line that is open stand out with its severity and dims the others, also the affected ones', () => {
        const result = decorateOpen(collection(1, 2), [status(1, 'LOW'), status(2, 'HIGH')], 1)

        expect(result.features.map(({ properties: { emphasis, severity, muted } }) => [emphasis, severity, muted])).toEqual([['mine', 'LOW', false], ['quiet', '', true]])
        expect(decorateOpen(collection(1), [status(1)], 1).features[0].properties.severity).toBe('')
    })
})

describe('decorate', () => {
    it('makes the lines of the rider and the affected ones stand out and the rest recede', () => {
        const result = decorate(collection(1, 2, 3), [status(1), status(2, 'HIGH'), status(3)], new Set([1]), false)

        expect(result.features.map(item => item.properties.emphasis)).toEqual(['mine', 'affected', 'quiet'])
        expect(result.features.map(item => item.properties.severity)).toEqual(['', 'HIGH', ''])
    })

    it('a line of the rider with an incidence keeps its severity', () => {
        const result = decorate(collection(1), [status(1, 'MODERATE')], new Set([1]), false)

        expect(result.features[0].properties).toMatchObject({ emphasis: 'mine', severity: 'MODERATE' })
    })

    it('if nothing stands out, all of them look the same and none recedes', () => {
        const result = decorate(collection(1, 2), [status(1), status(2)], new Set(), false)

        expect(result.features.map(item => item.properties.emphasis)).toEqual(['neutral', 'neutral'])
    })

    it('while the status is not known, nothing is claimed: all of them neutral and without severity', () => {
        const result = decorate(collection(1, 2), [status(1, 'HIGH')], new Set([1]), true)

        expect(result.features.map(item => item.properties.emphasis)).toEqual(['neutral', 'neutral'])
        expect(result.features.map(item => item.properties.severity)).toEqual(['', ''])
    })

    it('a line without a known status is treated as a line without incidences', () => {
        const result = decorate(collection(1, 9), [status(1, 'LOW')], new Set(), false)

        expect(result.features.map(item => item.properties.emphasis)).toEqual(['affected', 'quiet'])
    })

    it('does not modify the input collection', () => {
        const input = collection(1)

        decorate(input, [status(1, 'HIGH')], new Set(), false)

        expect(input.features[0].properties).not.toHaveProperty('emphasis')
    })
})

describe('anchorOf', () => {
    it('is the middle point of the longest path', () => {
        const short: [number, number][] = [[0, 0], [1, 1]]
        const long: [number, number][] = [[0, 0], [1, 1], [2, 2], [3, 3], [4, 4]]

        expect(anchorOf([short, long])).toEqual([2, 2])
    })

    it('there is no point without paths', () => {
        expect(anchorOf([])).toBeUndefined()
    })
})

describe('platesOf', () => {
    it('only what stands out has a plate, with its readable colors and its severity', () => {
        const input = decorate(collection(1, 2, 3), [status(1), status(2, 'HIGH'), status(3)], new Set([1]), false)

        const plates = platesOf(input)

        expect(plates.map(plate => plate.lineId)).toEqual([1, 2])
        expect(plates[1]).toMatchObject({ shortName: 'L2', severity: 'HIGH', anchor: [-3.65, 40.45], mine: false })
        expect(plates[0].mine).toBe(true)
        expect(plates[0].colors).toEqual({ background: '#FFFFFF', color: '#12263A', border: '#2DBEF0' })
    })

    it('leaves out the line whose path has no points', () => {
        const empty: LineFeatureCollection = { type: 'FeatureCollection', features: [feature(1, [])] }

        expect(platesOf(decorate(empty, [status(1)], new Set([1]), false))).toEqual([])
    })
})

describe('framings', () => {
    it('the map is framed by its bounds if it has them', () => {
        expect(mapExtent({ south: 40, west: -4, north: 41, east: -3 }, collection(1))).toEqual([[-4, 40], [-3, 41]])
    })

    it('without bounds, by what its paths take; without paths, there is no framing', () => {
        expect(mapExtent(null, collection(1))).toEqual([[-3.7, 40.4], [-3.6, 40.5]])
        expect(mapExtent(undefined, collection())).toBeUndefined()
    })

    it('a line is framed by its points', () => {
        expect(lineExtent(feature(1, [[[0, 1], [2, 3]], [[-1, 5]]]))).toEqual([[-1, 1], [2, 5]])
    })
})

describe('severity halo', () => {
    it('has a color for each severity and none is orange', () => {
        expect(Object.keys(SEVERITY_HALO)).toHaveLength(5)
        expect(Object.values(SEVERITY_HALO)).not.toContain('#f26b21')
    })
})

const NONE: ReadonlySet<number> = new Set()

describe('declutter', () => {
    const plate = (lineId: number, extra: Partial<Plate> = {}): Plate => ({
        lineId, shortName: `L${lineId}`, anchor: [lineId, 0], colors: { background: '#fff', color: '#000' }, severity: '', mine: false, ...extra,
    })
    // Each plate takes 76×48: the ones closer than that on either axis cover each other.
    const project = (anchor: readonly [number, number]) => ({ x: anchor[0] * 10, y: 0 })

    it('lets through all the ones that fit', () => {
        const spaced = (anchor: readonly [number, number]) => ({ x: anchor[0] * 100, y: 0 })

        expect(declutter([plate(1), plate(2), plate(3)], spaced, NONE).map(item => item.lineId)).toEqual([1, 2, 3])
    })

    it('leaves out the one covered by another already placed, giving the spot to the most serious one', () => {
        const result = declutter([plate(1, { severity: 'LOW' }), plate(2, { severity: 'CRITICAL' }), plate(3, { severity: 'MODERATE' })], project, NONE)

        expect(result.map(item => item.lineId)).toEqual([2])
    })

    it('the lines of the rider go before the most serious ones and the chosen one before all of them', () => {
        const plates = [plate(1, { severity: 'CRITICAL' }), plate(2, { mine: true }), plate(3)]

        expect(declutter(plates, project, NONE).map(item => item.lineId)).toEqual([2])
        expect(declutter(plates, project, new Set([3])).map(item => item.lineId)).toEqual([3])
    })

    it('with the same priority the identifier rules, and a plate without severity gives way to one with it', () => {
        expect(declutter([plate(5), plate(4)], project, NONE).map(item => item.lineId)).toEqual([4])
        expect(declutter([plate(1), plate(2, { severity: 'INFORMATIONAL' })], project, NONE).map(item => item.lineId)).toEqual([2])
    })

    it('respects the plate size it is given and does not modify the input list', () => {
        const input = [plate(2), plate(1)]

        expect(declutter(input, project, NONE, { box: { width: 5, height: 5 } }).map(item => item.lineId)).toEqual([1, 2])
        expect(input.map(item => item.lineId)).toEqual([2, 1])
    })

    it('vertically they also cover each other', () => {
        const stacked = (anchor: readonly [number, number]) => ({ x: 0, y: anchor[0] * 10 })

        expect(declutter([plate(1), plate(2)], stacked, NONE).map(item => item.lineId)).toEqual([1])
    })
})

describe('coverage of the base map', () => {
    it.each([
        ['Madrid', [[-4.27, 40.03], [-3.18, 40.82]]],
        ['Rodalies', [[0.45, 40.6], [3.16, 42.46]]],
        ['Ferrol', [[-8.23, 43.49], [-7.85, 43.69]]],
        ['all Spain, which touches the edge', SPAIN_COVERAGE],
        ['Catalonia in the narrowest screen with panels, which take what is to the east of it', [[-7.3, 39.6], [7.6, 43.6]]],
    ] as const)('the framing of %s is covered', (_name, extent) => {
        expect(isCovered(extent)).toBe(true)
    })

    it.each([
        ['goes out to the west', [[-10, 40], [-3.5, 40.5]]],
        ['goes out to the south', [[-4, 35], [-3.5, 40.5]]],
        ['goes out to the east', [[-4, 40], [8, 40.5]]],
        ['goes out to the north', [[-4, 40], [-3.5, 45]]],
    ] as const)('a framing that %s is not', (_name, extent) => {
        expect(isCovered(extent)).toBe(false)
    })

    it('without a framing nothing is covered and another coverage can be given', () => {
        expect(isCovered(undefined)).toBe(false)
        expect(isCovered([[0, 0], [1, 1]], [[-1, -1], [2, 2]])).toBe(true)
    })
})

describe('dimmed lines', () => {
    const manyColors = (count: number): LineFeatureCollection => ({
        type: 'FeatureCollection',
        features: Array.from({ length: count }, (_, index) => {
            const base = feature(index + 1)

            return { ...base, properties: { ...base.properties, color: index.toString(16).padStart(6, '0').toUpperCase() } }
        }),
    })

    it('if almost all share a color, the ones that do not stand out are dimmed and the ones that do are not', () => {
        const result = decorate(collection(1, 2, 3), [status(1), status(2, 'HIGH'), status(3)], new Set([1]), false)

        expect(result.features.map(item => item.properties.muted)).toEqual([false, false, true])
    })

    it('while the status is not known, all the ones that share a color are dimmed', () => {
        const result = decorate(collection(1, 2), [], new Set(), true)

        expect(result.features.map(item => item.properties.muted)).toEqual([true, true])
    })

    it('with distinct colors to tell them apart none is dimmed', () => {
        const result = decorate(manyColors(MIN_DISTINCT_COLORS), [], new Set(), true)

        expect(result.features.some(item => item.properties.muted)).toBe(false)
    })

    it('with one color fewer than the minimum they are dimmed if some lines share it', () => {
        const colors = manyColors(MIN_DISTINCT_COLORS - 1)
        const result = decorate({ ...colors, features: [...colors.features, ...colors.features] }, [], new Set(), true)

        expect(result.features.every(item => item.properties.muted)).toBe(true)
    })

    it.each([1, 2, 3])('a small network of %i lines, each one with its own color, is not dimmed', count => {
        const result = decorate(manyColors(count), [], new Set(), true)

        expect(result.features.some(item => item.properties.muted)).toBe(false)
        expect(platesOf(result)).toHaveLength(count)
    })
})

describe('declutter with a visible area', () => {
    const plate = (lineId: number): Plate => ({
        lineId, shortName: `L${lineId}`, anchor: [lineId, 0], colors: { background: '#fff', color: '#000' }, severity: '', mine: false,
    })
    const spaced = (anchor: readonly [number, number]) => ({ x: anchor[0] * 100, y: 100 })
    const area = { left: 0, top: 0, right: 350, bottom: 200 }

    it('leaves out the plates that fall under a panel or are cut by the edge of what is visible', () => {
        const result = declutter([plate(1), plate(2), plate(3), plate(4)], spaced, NONE, { area })

        // 100, 200 and 300 fit (the plate is 76 wide); 400 is left out; and 300 + 38 = 338 ≤ 350.
        expect(result.map(item => item.lineId)).toEqual([1, 2, 3])
    })

    it('a plate next to the left or top edge is also left out', () => {
        const edge = (anchor: readonly [number, number]) => ({ x: anchor[0] === 1 ? 10 : 100, y: anchor[0] === 2 ? 10 : 100 })

        expect(declutter([plate(1), plate(2), plate(3)], edge, NONE, { area }).map(item => item.lineId)).toEqual([3])
    })

    it('a plate next to the bottom edge is left out', () => {
        expect(declutter([plate(1)], () => ({ x: 100, y: 190 }), NONE, { area })).toEqual([])
    })
})

describe('emphasis in a crowd', () => {
    const manyAffected = (count: number) => Array.from({ length: count }, (_, index) => status(index + 1, 'MODERATE'))

    it('with more affected ones than the threshold and none of the rider, they are drawn thinner but are still affected', () => {
        const total = CROWD_THRESHOLD + 1
        const result = decorate(collection(...Array.from({ length: total }, (_, index) => index + 1)), manyAffected(total), new Set(), false)

        expect(result.features.every(item => item.properties.emphasis === 'crowd' && item.properties.severity === 'MODERATE')).toBe(true)
    })

    it('with exactly the threshold they are still affected with the usual emphasis', () => {
        const result = decorate(collection(...Array.from({ length: CROWD_THRESHOLD }, (_, index) => index + 1)), manyAffected(CROWD_THRESHOLD), new Set(), false)

        expect(result.features.every(item => item.properties.emphasis === 'affected')).toBe(true)
    })

    it('if the rider follows some line, the affected ones keep the strong emphasis even if they are many', () => {
        const total = CROWD_THRESHOLD + 1
        const result = decorate(collection(...Array.from({ length: total }, (_, index) => index + 1)), manyAffected(total), new Set([1]), false)

        expect(result.features[0].properties.emphasis).toBe('mine')
        expect(result.features[1].properties.emphasis).toBe('affected')
    })
})

describe('plates of quiet lines', () => {
    const distinct = (count: number): LineFeatureCollection => ({
        type: 'FeatureCollection',
        features: Array.from({ length: count }, (_, index) => {
            const base = feature(index + 1)

            return { ...base, properties: { ...base.properties, color: (index + 1).toString(16).padStart(6, '0').toUpperCase() } }
        }),
    })

    it('if the color tells the lines apart, the quiet ones also have a plate, without a severity mark', () => {
        const plates = platesOf(decorate(distinct(4), [status(1), status(2), status(3), status(4)], new Set([1]), false))

        expect(plates.map(item => item.lineId)).toEqual([1, 2, 3, 4])
        expect(plates.slice(1).every(item => item.severity === '' && !item.mine)).toBe(true)
    })

    it('if all share a color, the dimmed ones have no plate', () => {
        const plates = platesOf(decorate(collection(1, 2, 3), [status(1), status(2, 'HIGH'), status(3)], new Set([1]), false))

        expect(plates.map(item => item.lineId)).toEqual([1, 2])
    })
})

describe('linesExtent', () => {
    it('is what several lines take together and there is nothing without lines', () => {
        expect(linesExtent([feature(1, [[[0, 0], [1, 1]]]), feature(2, [[[5, -2]]])])).toEqual([[0, -2], [5, 1]])
        expect(linesExtent([])).toBeUndefined()
    })
})

describe('declutter avoiding covered areas', () => {
    const plate = (lineId: number): Plate => ({
        lineId, shortName: `L${lineId}`, anchor: [lineId, 0], colors: { background: '#fff', color: '#000' }, severity: '', mine: false,
    })
    const spaced = (anchor: readonly [number, number]) => ({ x: anchor[0] * 100, y: 100 })

    it('leaves out the plate that touches a covered area and keeps the ones that do not', () => {
        const card = { left: 150, top: 0, right: 260, bottom: 200 }

        expect(declutter([plate(1), plate(2), plate(3)], spaced, NONE, { avoid: [card] }).map(item => item.lineId)).toEqual([1, 3])
    })

    it('a plate next to the area but not touching it stays', () => {
        const card = { left: 140, top: 0, right: 150, bottom: 50 }

        expect(declutter([plate(1)], spaced, NONE, { avoid: [card] }).map(item => item.lineId)).toEqual([1])
    })
})
