/**
 * Line diagram generated on the client. The API has no stops or geometry for it, so each line is a track: the tracks
 * never cross (no transfers are suggested) and bend at 45° in blocks, like a bundle of lines of a metro diagram. Each
 * track has its plate with the code at both ends, so that it does not have to be followed.
 */
export interface Point {
    x: number
    y: number
}

export interface Lane {
    /** Points of the stroke, from left to right. */
    points: Point[]
    /** Center of the last section, where an incidence is marked. */
    mark: Point
    /** Center of the plate of the left end. */
    plate: Point
    /** Center of the plate of the right end. */
    endPlate: Point
}

export interface DiagramLayout {
    width: number
    height: number
    lanes: Lane[]
}

export const DIAGRAM_WIDTH = 600
export const PLATE_WIDTH = 72
export const PLATE_HEIGHT = 44
const LEFT = 84
const BEND_X = 210
const RIGHT = 516
const GAP = 52
const MARGIN = 36
const BEND = 56
const BLOCKS = 3

/** Vertical offset of the block that the track `index` belongs to. */
function shiftOf(index: number, count: number): number {
    const block = Math.ceil(count / BLOCKS)

    if (index < block) return -BEND
    if (index >= count - block) return BEND

    return 0
}

export function layoutLanes(count: number): DiagramLayout {
    const height = 2 * MARGIN + 2 * BEND + Math.max(count - 1, 0) * GAP

    const lanes = Array.from({ length: count }, (_, index): Lane => {
        const y = MARGIN + BEND + index * GAP
        const shift = shiftOf(index, count)
        const end = y + shift
        const bendEnd = BEND_X + Math.abs(shift)
        const points: Point[] = shift === 0
            ? [{ x: LEFT, y }, { x: RIGHT, y }]
            : [{ x: LEFT, y }, { x: BEND_X, y }, { x: bendEnd, y: end }, { x: RIGHT, y: end }]

        return {
            points,
            mark: { x: (bendEnd + RIGHT) / 2, y: end },
            plate: { x: LEFT - PLATE_WIDTH / 2, y },
            endPlate: { x: RIGHT + PLATE_WIDTH / 2, y: end },
        }
    })

    return { width: DIAGRAM_WIDTH, height, lanes }
}
