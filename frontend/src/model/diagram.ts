/**
 * Esquema de líneas generado en el cliente. Todavía no hay paradas ni geometría en la API,
 * así que cada línea es un carril: los carriles nunca se cruzan (no se insinúan transbordos)
 * y se doblan a 45° en bloques, como un haz de líneas de un diagrama de metro.
 */
export interface Point {
    x: number
    y: number
}

export interface Lane {
    /** Puntos del trazo, de izquierda a derecha. */
    points: Point[]
    /** Centro del tramo final, donde se marca una incidencia. */
    mark: Point
    /** Posición de la placa con el código de la línea. */
    plate: Point
    /** Inicio del rótulo de destino. */
    label: Point
}

export interface DiagramLayout {
    width: number
    height: number
    lanes: Lane[]
}

export const DIAGRAM_WIDTH = 1000
const LEFT = 56
const BEND_X = 330
const RIGHT = 700
const GAP = 46
const MARGIN = 40
const BEND = 56
const BLOCKS = 3

/** Desplazamiento vertical del bloque al que pertenece el carril `index`. */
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
            plate: { x: LEFT, y },
            label: { x: RIGHT + 14, y: end },
        }
    })

    return { width: DIAGRAM_WIDTH, height, lanes }
}
