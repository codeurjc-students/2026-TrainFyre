/** What the map draws of the stops of the line that is open. Pure logic: the map library only receives the result. */
import type { LineStop } from './lineStops'
import type { Rect, ScreenPoint } from './mapView'

export interface StopPoints {
    type: 'FeatureCollection'
    features: {
        type: 'Feature'
        properties: { stopId: string, chosen: boolean }
        geometry: { type: 'Point', coordinates: [number, number] }
    }[]
}

/** A point for each stop; a ring starts and ends in the same one, which is drawn once. */
export function stopPoints(stops: readonly LineStop[], chosenId?: string): StopPoints {
    return {
        type: 'FeatureCollection',
        features: [...new Map(stops.map(stop => [stop.id, stop])).values()].map(({ id, place }) => ({
            type: 'Feature',
            properties: { stopId: id, chosen: id === chosenId },
            geometry: { type: 'Point', coordinates: [...place] },
        })),
    }
}

/** The stops with their name on the map: the chosen one first, and the two ends of the route. */
export function namedStops(route: readonly LineStop[], apart: readonly LineStop[], chosenId?: string): LineStop[] {
    const chosen = [...route, ...apart].filter(stop => stop.id === chosenId)

    return [...new Map([...chosen, ...route.slice(0, 1), ...route.slice(-1)].map(stop => [stop.id, stop])).values()]
}

/** Where a name goes with respect to its stop. */
export type Side = 'right' | 'left' | 'top' | 'bottom'

export interface StopLabel {
    readonly stop: LineStop
    readonly side: Side
    /** The most it can take, in pixels: a longer name is cut. */
    readonly width: number
}

/** What a name takes on screen, in pixels: it is calculated because it is placed before it is drawn. */
export const LABEL = { height: 34, gap: 16, padding: 20, letter: 8.4, capital: 10.6 } as const

/** The most of the width of the map that a name takes: on phones the long ones are cut. */
const MOST_OF_THE_MAP = 0.6

function labelWidth(name: string, area: Rect): number {
    const letters = [...name].reduce<number>((width, letter) => width + (letter === letter.toLowerCase() ? LABEL.letter : LABEL.capital), LABEL.padding)

    return Math.ceil(Math.min(letters, (area.right - area.left) * MOST_OF_THE_MAP))
}

/** What the dot of a stop takes, to each side. */
const DOT = 6

function dotAt({ x, y }: ScreenPoint): Rect {
    return { left: x - DOT, right: x + DOT, top: y - DOT, bottom: y + DOT }
}

/** The places for a name around its stop, from the best to the worst. */
function placesAround({ x, y }: ScreenPoint, width: number): readonly (readonly [Side, Rect])[] {
    const { height, gap } = LABEL
    const beside = { top: y - height / 2, bottom: y + height / 2 }
    const centered = { left: x - width / 2, right: x + width / 2 }

    return [
        ['right', { ...beside, left: x + gap, right: x + gap + width }],
        ['left', { ...beside, left: x - gap - width, right: x - gap }],
        ['top', { ...centered, top: y - gap - height, bottom: y - gap }],
        ['bottom', { ...centered, top: y + gap, bottom: y + gap + height }],
    ]
}

const inside = (inner: Rect, outer: Rect) => inner.left >= outer.left && inner.right <= outer.right && inner.top >= outer.top && inner.bottom <= outer.bottom
const touches = (a: Rect, b: Rect) => a.left < b.right && a.right > b.left && a.top < b.bottom && a.bottom > b.top

/**
 * The names that fit without covering each other, in the first place that is free around their stop: inside `area` (what
 * is seen of the map) and outside `avoid` (what floats over it). Better if it does not cover any of `all`, the stops of the line and its vehicles.
 * One without room is left out: the list has it.
 */
export function placeLabels(
    stops: readonly LineStop[],
    all: readonly Pick<LineStop, 'place'>[],
    project: (place: readonly [number, number]) => ScreenPoint,
    { area, avoid }: { readonly area: Rect, readonly avoid: readonly Rect[] },
): StopLabel[] {
    const taken = [...avoid]
    const dots = all.map(stop => dotAt(project(stop.place)))

    return stops.flatMap(stop => {
        const width = labelWidth(stop.name, area)
        const places = placesAround(project(stop.place), width).filter(([, rect]) => inside(rect, area) && !taken.some(other => touches(rect, other)))
        const free = places.find(([, rect]) => !dots.some(dot => touches(rect, dot))) ?? places[0]

        if (!free) return []

        taken.push(free[1])

        return [{ stop, side: free[0], width }]
    })
}
