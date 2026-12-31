import { describe, expect, it } from 'vitest'

import { namedStops, placeLabels, stopPoints } from '../../src/model'

import type { LineStop } from '../../src/model'

const stop = (id: string, x = 0, y = 0): LineStop => ({ position: 0, id, name: id, place: [x, y], transfers: [] })
const ids = (stops: readonly LineStop[]) => stops.map(({ id }) => id)

describe('the points of the stops', () => {
    it('are one per stop, with the chosen one marked, although a ring passes twice by its start', () => {
        const { features } = stopPoints([stop('a', 1, 2), stop('b'), stop('a', 1, 2)], 'b')

        expect(features.map(({ properties }) => properties)).toEqual([{ stopId: 'a', chosen: false }, { stopId: 'b', chosen: true }])
        expect(features[0].geometry).toEqual({ type: 'Point', coordinates: [1, 2] })
    })
})

describe('the stops with their name on the map', () => {
    it.each([
        ['the two ends', undefined, ['a', 'c']],
        ['the chosen one before them', 'b', ['b', 'a', 'c']],
        ['the chosen one once, if it is an end', 'c', ['c', 'a']],
        ['the chosen one of the stops apart', 'z', ['z', 'a', 'c']],
    ])('are %s', (_name, chosen, expected) => {
        expect(ids(namedStops([stop('a'), stop('b'), stop('c')], [stop('z')], chosen))).toEqual(expected)
    })

    it('are none without a route', () => {
        expect(namedStops([], [])).toEqual([])
    })
})

describe('the place of each name', () => {
    const area = { left: 0, top: 0, right: 1000, bottom: 600 }
    const at = ([x, y]: readonly [number, number]) => ({ x, y })
    const sides = (stops: LineStop[], avoid = [] as typeof area[]) => placeLabels(stops, stops, at, { area, avoid }).map(({ stop: { id }, side }) => [id, side])

    it('is the right of its stop', () => {
        expect(sides([stop('Sol', 500, 300)])).toEqual([['Sol', 'right']])
    })

    it('is the left at the right edge, below at the corner of the top and above at the one of the bottom', () => {
        expect(sides([stop('Sol', 990, 300)])).toEqual([['Sol', 'left']])

        const panels = [{ left: 0, top: 0, right: 480, bottom: 600 }, { left: 520, top: 0, right: 1000, bottom: 600 }]

        expect(sides([stop('S', 500, 5)], panels)).toEqual([['S', 'bottom']])
        expect(sides([stop('S', 500, 595)], panels)).toEqual([['S', 'top']])
    })

    it('is another one if a name that goes first already takes it', () => {
        expect(sides([stop('Sol', 500, 300), stop('Ópera', 505, 305)])).toEqual([['Sol', 'right'], ['Ópera', 'left']])
    })

    it('does not exist if everything around is covered, or if the stop is out of view', () => {
        expect(sides([stop('Sol', 500, 300)], [area])).toEqual([])
        expect(sides([stop('Sol', 1200, 300)])).toEqual([])
    })

    it('is the one that covers no other stop of the line, if there is one', () => {
        const line = [stop('Sol', 500, 300), stop('next', 540, 300)]

        expect(placeLabels(line.slice(0, 1), line, at, { area, avoid: [] })[0].side).toBe('left')

        const around = [...line, stop('left', 460, 300), stop('top', 500, 270), stop('bottom', 500, 330)]

        expect(placeLabels(line.slice(0, 1), around, at, { area, avoid: [] })[0].side).toBe('right')
    })

    it('takes what its letters need, the capitals more, and never more than most of the map', () => {
        const width = (name: string) => placeLabels([stop(name, 500, 300)], [], at, { area, avoid: [] })[0].width

        expect(width('Sol')).toBeLessThan(60)
        expect(width('SOL')).toBeGreaterThan(width('Sol'))
        expect(placeLabels([stop('x'.repeat(80), 500, 100)], [], at, { area, avoid: [] })[0].width).toBe(600)
    })
})
