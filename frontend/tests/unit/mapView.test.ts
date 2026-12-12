import { describe, expect, it } from 'vitest'

import { anchorOf, CROWD_THRESHOLD, declutter, decorate, isCovered, lineExtent, linesExtent, MADRID_COVERAGE, mapExtent, MIN_DISTINCT_COLORS, platesOf, SEVERITY_HALO } from '../../src/model/mapView'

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

describe('decorate', () => {
    it('destaca las líneas del viajero y las afectadas y retira el resto', () => {
        const result = decorate(collection(1, 2, 3), [status(1), status(2, 'HIGH'), status(3)], new Set([1]), false)

        expect(result.features.map(item => item.properties.emphasis)).toEqual(['mine', 'affected', 'quiet'])
        expect(result.features.map(item => item.properties.severity)).toEqual(['', 'HIGH', ''])
    })

    it('una línea del viajero con incidencia conserva su gravedad', () => {
        const result = decorate(collection(1), [status(1, 'MODERATE')], new Set([1]), false)

        expect(result.features[0].properties).toMatchObject({ emphasis: 'mine', severity: 'MODERATE' })
    })

    it('si nada destaca, todas se ven igual y no se retira ninguna', () => {
        const result = decorate(collection(1, 2), [status(1), status(2)], new Set(), false)

        expect(result.features.map(item => item.properties.emphasis)).toEqual(['neutral', 'neutral'])
    })

    it('mientras no se conoce el estado, no se afirma nada: todas neutras y sin gravedad', () => {
        const result = decorate(collection(1, 2), [status(1, 'HIGH')], new Set([1]), true)

        expect(result.features.map(item => item.properties.emphasis)).toEqual(['neutral', 'neutral'])
        expect(result.features.map(item => item.properties.severity)).toEqual(['', ''])
    })

    it('una línea sin estado conocido se trata como una línea sin incidencias', () => {
        const result = decorate(collection(1, 9), [status(1, 'LOW')], new Set(), false)

        expect(result.features.map(item => item.properties.emphasis)).toEqual(['affected', 'quiet'])
    })

    it('no modifica la colección de entrada', () => {
        const input = collection(1)

        decorate(input, [status(1, 'HIGH')], new Set(), false)

        expect(input.features[0].properties).not.toHaveProperty('emphasis')
    })
})

describe('anchorOf', () => {
    it('es el punto medio del trazado más largo', () => {
        const short: [number, number][] = [[0, 0], [1, 1]]
        const long: [number, number][] = [[0, 0], [1, 1], [2, 2], [3, 3], [4, 4]]

        expect(anchorOf([short, long])).toEqual([2, 2])
    })

    it('no hay punto sin trazados', () => {
        expect(anchorOf([])).toBeUndefined()
    })
})

describe('platesOf', () => {
    it('solo lleva placa lo que destaca, con sus colores legibles y su gravedad', () => {
        const input = decorate(collection(1, 2, 3), [status(1), status(2, 'HIGH'), status(3)], new Set([1]), false)

        const plates = platesOf(input)

        expect(plates.map(plate => plate.lineId)).toEqual([1, 2])
        expect(plates[1]).toMatchObject({ shortName: 'L2', severity: 'HIGH', anchor: [-3.65, 40.45], mine: false })
        expect(plates[0].mine).toBe(true)
        expect(plates[0].colors).toEqual({ background: '#FFFFFF', color: '#12263A', border: '#2DBEF0' })
    })

    it('omite la línea cuyo trazado no tiene puntos', () => {
        const empty: LineFeatureCollection = { type: 'FeatureCollection', features: [feature(1, [])] }

        expect(platesOf(decorate(empty, [status(1)], new Set([1]), false))).toEqual([])
    })
})

describe('encuadres', () => {
    it('el mapa se encuadra por sus límites si los tiene', () => {
        expect(mapExtent({ south: 40, west: -4, north: 41, east: -3 }, collection(1))).toEqual([[-4, 40], [-3, 41]])
    })

    it('sin límites, por lo que ocupan sus trazados; sin trazados, no hay encuadre', () => {
        expect(mapExtent(null, collection(1))).toEqual([[-3.7, 40.4], [-3.6, 40.5]])
        expect(mapExtent(undefined, collection())).toBeUndefined()
    })

    it('una línea se encuadra por sus puntos', () => {
        expect(lineExtent(feature(1, [[[0, 1], [2, 3]], [[-1, 5]]]))).toEqual([[-1, 1], [2, 5]])
    })
})

describe('halo de gravedad', () => {
    it('tiene un color para cada gravedad y ninguno es naranja', () => {
        expect(Object.keys(SEVERITY_HALO)).toHaveLength(5)
        expect(Object.values(SEVERITY_HALO)).not.toContain('#f26b21')
    })
})

const NONE: ReadonlySet<number> = new Set()

describe('declutter', () => {
    const plate = (lineId: number, extra: Partial<Plate> = {}): Plate => ({
        lineId, shortName: `L${lineId}`, anchor: [lineId, 0], colors: { background: '#fff', color: '#000' }, severity: '', mine: false, ...extra,
    })
    // Cada placa ocupa 76×48: las que distan menos en alguno de los dos ejes se tapan.
    const project = (anchor: readonly [number, number]) => ({ x: anchor[0] * 10, y: 0 })

    it('deja pasar todas las que caben', () => {
        const spaced = (anchor: readonly [number, number]) => ({ x: anchor[0] * 100, y: 0 })

        expect(declutter([plate(1), plate(2), plate(3)], spaced, NONE).map(item => item.lineId)).toEqual([1, 2, 3])
    })

    it('omite la que se tapa con otra ya colocada, dando el sitio a la más grave', () => {
        const result = declutter([plate(1, { severity: 'LOW' }), plate(2, { severity: 'CRITICAL' }), plate(3, { severity: 'MODERATE' })], project, NONE)

        expect(result.map(item => item.lineId)).toEqual([2])
    })

    it('las líneas del viajero pasan antes que las más graves y la elegida antes que todas', () => {
        const plates = [plate(1, { severity: 'CRITICAL' }), plate(2, { mine: true }), plate(3)]

        expect(declutter(plates, project, NONE).map(item => item.lineId)).toEqual([2])
        expect(declutter(plates, project, new Set([3])).map(item => item.lineId)).toEqual([3])
    })

    it('a igual prioridad manda el identificador, y una placa sin gravedad cede ante una con ella', () => {
        expect(declutter([plate(5), plate(4)], project, NONE).map(item => item.lineId)).toEqual([4])
        expect(declutter([plate(1), plate(2, { severity: 'INFORMATIONAL' })], project, NONE).map(item => item.lineId)).toEqual([2])
    })

    it('respeta el tamaño de placa que se le da y no modifica la lista de entrada', () => {
        const input = [plate(2), plate(1)]

        expect(declutter(input, project, NONE, { box: { width: 5, height: 5 } }).map(item => item.lineId)).toEqual([1, 2])
        expect(input.map(item => item.lineId)).toEqual([2, 1])
    })

    it('en vertical también se tapan', () => {
        const stacked = (anchor: readonly [number, number]) => ({ x: 0, y: anchor[0] * 10 })

        expect(declutter([plate(1), plate(2)], stacked, NONE).map(item => item.lineId)).toEqual([1])
    })
})

describe('cobertura del mapa base', () => {
    it('un encuadre dentro de Madrid está cubierto, también si toca el borde', () => {
        expect(isCovered([[-4, 40], [-3.5, 40.5]])).toBe(true)
        expect(isCovered(MADRID_COVERAGE)).toBe(true)
    })

    it.each([
        ['sale por el oeste', [[-5, 40], [-3.5, 40.5]]],
        ['sale por el sur', [[-4, 39], [-3.5, 40.5]]],
        ['sale por el este', [[-4, 40], [-2, 40.5]]],
        ['sale por el norte', [[-4, 40], [-3.5, 42]]],
    ] as const)('un encuadre que %s no lo está', (_name, extent) => {
        expect(isCovered(extent)).toBe(false)
    })

    it('sin encuadre no hay nada cubierto y se puede dar otra cobertura', () => {
        expect(isCovered(undefined)).toBe(false)
        expect(isCovered([[0, 0], [1, 1]], [[-1, -1], [2, 2]])).toBe(true)
    })
})

describe('líneas apagadas', () => {
    const manyColors = (count: number): LineFeatureCollection => ({
        type: 'FeatureCollection',
        features: Array.from({ length: count }, (_, index) => {
            const base = feature(index + 1)

            return { ...base, properties: { ...base.properties, color: index.toString(16).padStart(6, '0').toUpperCase() } }
        }),
    })

    it('si casi todas comparten color, las que no destacan se apagan y las que destacan no', () => {
        const result = decorate(collection(1, 2, 3), [status(1), status(2, 'HIGH'), status(3)], new Set([1]), false)

        expect(result.features.map(item => item.properties.muted)).toEqual([false, false, true])
    })

    it('mientras no se conoce el estado, todas las que comparten color van apagadas', () => {
        const result = decorate(collection(1, 2), [], new Set(), true)

        expect(result.features.map(item => item.properties.muted)).toEqual([true, true])
    })

    it('con colores distintos para distinguirlas no se apaga ninguna', () => {
        const result = decorate(manyColors(MIN_DISTINCT_COLORS), [], new Set(), true)

        expect(result.features.some(item => item.properties.muted)).toBe(false)
    })

    it('con un color menos que el mínimo sí se apagan', () => {
        const result = decorate(manyColors(MIN_DISTINCT_COLORS - 1), [], new Set(), true)

        expect(result.features.every(item => item.properties.muted)).toBe(true)
    })
})

describe('declutter con área visible', () => {
    const plate = (lineId: number): Plate => ({
        lineId, shortName: `L${lineId}`, anchor: [lineId, 0], colors: { background: '#fff', color: '#000' }, severity: '', mine: false,
    })
    const spaced = (anchor: readonly [number, number]) => ({ x: anchor[0] * 100, y: 100 })
    const area = { left: 0, top: 0, right: 350, bottom: 200 }

    it('omite las placas que caen bajo un panel o cortadas por el borde de lo visible', () => {
        const result = declutter([plate(1), plate(2), plate(3), plate(4)], spaced, NONE, { area })

        // 100, 200 y 300 caben (la placa mide 76 de ancho); 400 queda fuera; y 300 + 38 = 338 ≤ 350.
        expect(result.map(item => item.lineId)).toEqual([1, 2, 3])
    })

    it('una placa pegada al borde izquierdo o arriba también se omite', () => {
        const edge = (anchor: readonly [number, number]) => ({ x: anchor[0] === 1 ? 10 : 100, y: anchor[0] === 2 ? 10 : 100 })

        expect(declutter([plate(1), plate(2), plate(3)], edge, NONE, { area }).map(item => item.lineId)).toEqual([3])
    })

    it('una placa pegada al borde inferior se omite', () => {
        expect(declutter([plate(1)], () => ({ x: 100, y: 190 }), NONE, { area })).toEqual([])
    })
})

describe('énfasis en multitud', () => {
    const manyAffected = (count: number) => Array.from({ length: count }, (_, index) => status(index + 1, 'MODERATE'))

    it('con más afectadas que el umbral y ninguna del viajero, se dibujan más finas pero siguen afectadas', () => {
        const total = CROWD_THRESHOLD + 1
        const result = decorate(collection(...Array.from({ length: total }, (_, index) => index + 1)), manyAffected(total), new Set(), false)

        expect(result.features.every(item => item.properties.emphasis === 'crowd' && item.properties.severity === 'MODERATE')).toBe(true)
    })

    it('con el umbral justo siguen afectadas con el énfasis de siempre', () => {
        const result = decorate(collection(...Array.from({ length: CROWD_THRESHOLD }, (_, index) => index + 1)), manyAffected(CROWD_THRESHOLD), new Set(), false)

        expect(result.features.every(item => item.properties.emphasis === 'affected')).toBe(true)
    })

    it('si el viajero sigue alguna línea, las afectadas conservan el énfasis fuerte aunque sean muchas', () => {
        const total = CROWD_THRESHOLD + 1
        const result = decorate(collection(...Array.from({ length: total }, (_, index) => index + 1)), manyAffected(total), new Set([1]), false)

        expect(result.features[0].properties.emphasis).toBe('mine')
        expect(result.features[1].properties.emphasis).toBe('affected')
    })
})

describe('placas de líneas tranquilas', () => {
    const distinct = (count: number): LineFeatureCollection => ({
        type: 'FeatureCollection',
        features: Array.from({ length: count }, (_, index) => {
            const base = feature(index + 1)

            return { ...base, properties: { ...base.properties, color: (index + 1).toString(16).padStart(6, '0').toUpperCase() } }
        }),
    })

    it('si el color distingue las líneas, las tranquilas también llevan placa, sin marca de gravedad', () => {
        const plates = platesOf(decorate(distinct(4), [status(1), status(2), status(3), status(4)], new Set([1]), false))

        expect(plates.map(item => item.lineId)).toEqual([1, 2, 3, 4])
        expect(plates.slice(1).every(item => item.severity === '' && !item.mine)).toBe(true)
    })

    it('si todas comparten color, las apagadas no llevan placa', () => {
        const plates = platesOf(decorate(collection(1, 2, 3), [status(1), status(2, 'HIGH'), status(3)], new Set([1]), false))

        expect(plates.map(item => item.lineId)).toEqual([1, 2])
    })
})

describe('linesExtent', () => {
    it('es lo que ocupan varias líneas juntas y no hay nada sin líneas', () => {
        expect(linesExtent([feature(1, [[[0, 0], [1, 1]]]), feature(2, [[[5, -2]]])])).toEqual([[0, -2], [5, 1]])
        expect(linesExtent([])).toBeUndefined()
    })
})

describe('declutter evitando zonas tapadas', () => {
    const plate = (lineId: number): Plate => ({
        lineId, shortName: `L${lineId}`, anchor: [lineId, 0], colors: { background: '#fff', color: '#000' }, severity: '', mine: false,
    })
    const spaced = (anchor: readonly [number, number]) => ({ x: anchor[0] * 100, y: 100 })

    it('omite la placa que toca una zona tapada y deja las que no', () => {
        const card = { left: 150, top: 0, right: 260, bottom: 200 }

        expect(declutter([plate(1), plate(2), plate(3)], spaced, NONE, { avoid: [card] }).map(item => item.lineId)).toEqual([1, 3])
    })

    it('una placa pegada a la zona pero sin tocarla se queda', () => {
        const card = { left: 140, top: 0, right: 150, bottom: 50 }

        expect(declutter([plate(1)], spaced, NONE, { avoid: [card] }).map(item => item.lineId)).toEqual([1])
    })
})
