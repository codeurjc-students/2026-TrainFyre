import { describe, expect, it } from 'vitest'

import {
    INSTANT_WINDOW_HOURS,
    dayPhrase,
    displayDate,
    endLabel,
    byRecent,
    incidenceGroups,
    severitySections,
    bySeverity,
    bySeverityThenRecent,
    incidenceEnd,
    timingLabel,
    isActive,
    describeNetwork,
    displayName,
    withoutFinalStop,
    layoutLanes,
    routeName,
    lineStatuses,
    severityRank,
    subscribedLineIds,
    terminals,
    timeLabel,
} from '../../src/model'

import type { Incidence, NetworkLine, Severity, TransportMap } from '../../src/model'

const NOW = new Date('2026-12-01T10:00:00Z')

function line(id: number, externalId: string, shortName = `L${id}`): NetworkLine {
    return { id, externalId, shortName, longName: `Línea ${id}: Norte - Sur`, type: 'METRO', color: '004B8D', textColor: 'FFFFFF' }
}

const map: TransportMap = {
    id: '22222222-2222-4222-8222-222222222201',
    provider: 'seed',
    externalId: '1',
    name: 'Metro',
    timezone: 'Europe/Madrid',
    country: 'ES',
    website: null,
    lastUpdatedAt: '2026-10-02T00:00:00Z',
    lines: [line(1, '101'), line(2, '102'), line(3, '103')],
}

function incidence(overrides: {
    id?: string
    lines?: string[]
    start?: string
    duration?: string
    severity?: Severity
    provider?: string
    mapExternalId?: string
    name?: string
}): Incidence {
    return {
        id: overrides.id ?? '00000000-0000-4000-8000-000000000001',
        affectedNetwork: {
            provider: overrides.provider ?? 'seed',
            mapExternalId: overrides.mapExternalId ?? '1',
            lineExternalIds: overrides.lines ?? ['101'],
        },
        occurrence: { timestamp: overrides.start ?? '2026-12-01T09:30:00Z', duration: overrides.duration ?? 'PT2H' },
        description: { name: overrides.name ?? `Incidencia ${overrides.id ?? '1'}`, summary: 'Resumen' },
        classification: { severity: overrides.severity ?? 'MODERATE', cause: 'OTHER' },
    }
}

describe('vigencia de una incidencia', () => {
    it('termina al sumar su duración al inicio', () => {
        expect(incidenceEnd(incidence({ start: '2026-12-01T09:30:00Z', duration: 'PT2H' })).toISOString())
            .toBe('2026-12-01T11:30:00.000Z')
    })

    it('mantiene vigente un aviso instantáneo durante su ventana fija', () => {
        const instant = incidence({ start: '2026-12-01T09:00:00Z', duration: 'PT0S', severity: 'INFORMATIONAL' })

        expect(incidenceEnd(instant).toISOString())
            .toBe(new Date(Date.parse('2026-12-01T09:00:00Z') + INSTANT_WINDOW_HOURS * 3_600_000).toISOString())
    })

    it.each([
        ['antes de empezar', '2026-12-01T10:30:00Z', 'PT1H', false],
        ['justo al empezar', '2026-12-01T10:00:00Z', 'PT1H', true],
        ['en curso', '2026-12-01T09:00:00Z', 'PT2H', true],
        ['justo al terminar', '2026-12-01T09:00:00Z', 'PT1H', false],
        ['ya terminada', '2026-11-30T09:00:00Z', 'PT2H', false],
    ])('está vigente %s: %s', (_name, start, duration, expected) => {
        expect(isActive(incidence({ start, duration }), NOW)).toBe(expected)
    })
})

describe('estado de cada línea', () => {
    it('marca la línea afectada por una incidencia vigente y deja el resto sin incidencia', () => {
        const [first, second, third] = lineStatuses(map, [incidence({ lines: ['101'] })], NOW)

        expect(first.severity).toBe('MODERATE')
        expect(first.until?.toISOString()).toBe('2026-12-01T11:30:00.000Z')
        expect(second.severity).toBeUndefined()
        expect(third.incidence).toBeUndefined()
    })

    it.each([
        ['otro proveedor', { provider: 'otro' }],
        ['otro mapa', { mapExternalId: '2' }],
        ['otra línea', { lines: ['999'] }],
        ['ya terminada', { start: '2026-11-01T09:00:00Z' }],
    ])('ignora una incidencia de %s', (_name, overrides) => {
        expect(lineStatuses(map, [incidence(overrides)], NOW).every(status => !status.severity)).toBe(true)
    })

    it('elige la incidencia más grave y, a igual gravedad, la que termina más tarde', () => {
        const light = incidence({ id: '00000000-0000-4000-8000-0000000000a1', severity: 'LOW' })
        const heavy = incidence({ id: '00000000-0000-4000-8000-0000000000a2', severity: 'HIGH' })
        const early = incidence({ id: '00000000-0000-4000-8000-0000000000a3', severity: 'HIGH', duration: 'PT1H' })

        expect(lineStatuses(map, [light, heavy], NOW)[0].incidence?.id).toBe(heavy.id)
        expect(lineStatuses(map, [early, heavy], NOW)[0].incidence?.id).toBe(heavy.id)
        expect(lineStatuses(map, [heavy, early], NOW)[0].incidence?.id).toBe(heavy.id)
        expect(lineStatuses(map, [heavy, light], NOW)[0].incidence?.id).toBe(heavy.id)
    })

    it('ordena primero las líneas con incidencia, de más a menos graves, y conserva el orden del resto', () => {
        const statuses = lineStatuses(map, [
            incidence({ lines: ['103'], severity: 'CRITICAL' }),
            incidence({ id: '00000000-0000-4000-8000-000000000002', lines: ['102'], severity: 'LOW' }),
        ], NOW)

        expect(bySeverity(statuses).map(status => status.line.externalId)).toEqual(['103', '102', '101'])
    })

    it('ordena las gravedades de más a menos graves', () => {
        const order: Severity[] = ['INFORMATIONAL', 'LOW', 'MODERATE', 'HIGH', 'CRITICAL']

        expect(order.map(severity => severityRank(severity))).toEqual([1, 2, 3, 4, 5])
    })
})

describe('líneas del usuario y rótulos', () => {
    it('reúne los identificadores de línea de todas las suscripciones', () => {
        const base = { startTime: '', endTime: '', zone: '', daysOfTheWeek: [], expiration: '' }

        expect(subscribedLineIds([{ ...base, lines: [1, 2] }, { ...base, lines: [2, 9] }])).toEqual(new Set([1, 2, 9]))
        expect(subscribedLineIds([])).toEqual(new Set())
    })

    it.each([
        ['Línea 1: Norte - Sur', ['Norte', 'Sur']],
        ['Atocha - Chamartín', ['Atocha', 'Chamartín']],
        ['Línea 5: Circular centro', undefined],
        ['A - B - C', undefined],
        ['Línea 7: - Sur', undefined],
        ['', undefined],
    ])('extrae los extremos de "%s"', (name, expected) => {
        expect(terminals(name)).toEqual(expected)
    })

    it('muestra la hora local en formato de 24 horas', () => {
        expect(timeLabel(new Date(2026, 11, 1, 7, 5))).toBe('07:05')
        expect(timeLabel(new Date(2026, 11, 1, 23, 59))).toBe('23:59')
        expect(timeLabel(new Date(2026, 11, 1, 9, 30).toISOString())).toBe('09:30')
    })
})

describe('esquema de carriles', () => {
    /** Ordinate of a track at the abscissa `x`, interpolating between its points. */
    function yAt(points: { x: number, y: number }[], x: number): number {
        const index = points.findIndex((point, i) => i > 0 && x <= point.x)
        const [a, b] = [points[index - 1], points[index]]

        return a.y + ((b.y - a.y) * (x - a.x)) / (b.x - a.x)
    }

    it.each([0, 1, 2, 3, 7, 10, 26])('con %i líneas conserva su orden y nunca cruza dos carriles', count => {
        const { lanes, height } = layoutLanes(count)

        expect(lanes).toHaveLength(count)

        for (const x of [84, 150, 210, 260, 400, 516]) {
            const ys = lanes.map(lane => yAt(lane.points, x))

            expect([...ys].sort((a, b) => a - b)).toEqual(ys)
            expect(new Set(ys).size).toBe(ys.length)
            expect(ys.every(y => y > 0 && y < height)).toBe(true)
        }
    })

    it('coloca la marca de incidencia en el tramo final y una placa en cada extremo del carril', () => {
        const { lanes } = layoutLanes(4)

        for (const lane of lanes) {
            const first = lane.points[0]
            const last = lane.points.at(-1)!

            expect(lane.mark.y).toBe(last.y)
            expect(lane.mark.x).toBeLessThan(last.x)
            expect(lane.plate.y).toBe(first.y)
            expect(lane.plate.x).toBeLessThan(first.x)
            expect(lane.endPlate.y).toBe(last.y)
            expect(lane.endPlate.x).toBeGreaterThan(last.x)
        }
    })

    it('mantiene rectos los carriles centrales y dobla a 45° los de los bloques extremos', () => {
        const { lanes } = layoutLanes(9)

        expect(lanes[4].points).toHaveLength(2)

        for (const lane of [lanes[0], lanes[8]]) {
            const [, start, end] = lane.points

            expect(Math.abs(end.y - start.y)).toBe(end.x - start.x)
        }
    })
})

describe('nombre de la ruta', () => {
    it.each([
        ['Línea 1: Norte - Sur', 'Norte - Sur'],
        ['Atocha - Chamartín', 'Atocha - Chamartín'],
        ['Cercanías C4:   Alcobendas - Parla', 'Alcobendas - Parla'],
    ])('quita el prefijo con el código de "%s"', (name, expected) => {
        expect(routeName(name)).toBe(expected)
    })
})

describe('nombres de la red afectada', () => {
    it('traduce los identificadores externos con el catálogo', () => {
        const described = describeNetwork(
            { provider: 'seed', mapExternalId: '1', lineExternalIds: ['101', '103'] },
            [map],
        )

        expect(described.mapName).toBe('Metro')
        expect(described.lines.map(item => item.label)).toEqual(['L1', 'L3'])
        expect(described.lines[0].line?.id).toBe(1)
    })

    it.each([
        ['un mapa que el catálogo no conoce', { provider: 'seed', mapExternalId: '9', lineExternalIds: ['101'] }, 'Mapa 9', ['101']],
        ['otro proveedor', { provider: 'otro', mapExternalId: '1', lineExternalIds: ['101'] }, 'Mapa 1', ['101']],
        ['una línea desconocida', { provider: 'seed', mapExternalId: '1', lineExternalIds: ['999'] }, 'Metro', ['999']],
    ])('muestra los identificadores cuando hay %s', (_name, network, mapName, labels) => {
        const described = describeNetwork(network, [map])

        expect(described.mapName).toBe(mapName)
        expect(described.lines.map(item => item.label)).toEqual(labels)
        expect(described.lines.every(item => item.line === undefined) || mapName === 'Metro').toBe(true)
    })
})

describe('orden de las incidencias', () => {
    const older = incidence({ id: '00000000-0000-4000-8000-0000000000c1', start: '2026-12-01T08:00:00Z', severity: 'HIGH' })
    const newer = incidence({ id: '00000000-0000-4000-8000-0000000000c2', start: '2026-12-01T09:00:00Z', severity: 'HIGH' })
    const light = incidence({ id: '00000000-0000-4000-8000-0000000000c3', start: '2026-12-01T09:30:00Z', severity: 'LOW' })

    it('ordena primero la más reciente', () => {
        expect([older, light, newer].sort(byRecent).map(item => item.id)).toEqual([light.id, newer.id, older.id])
    })

    it('ordena primero la más grave y, a igual gravedad, la más reciente', () => {
        expect([light, older, newer].sort(bySeverityThenRecent).map(item => item.id)).toEqual([newer.id, older.id, light.id])
    })
})

describe('displayName', () => {
    it.each([
        ['Obras: Marianistas. Afectadas 3 líneas de EMT.', 'Obras: Marianistas'],
        ['Obras: Calle Ciclón. Afectada línea 105 de EMT.', 'Obras: Calle Ciclón'],
        ['Gran Vía. Afectadas 12 líneas de EMT', 'Gran Vía'],
    ])('quita el recuento que el proveedor pega al final de %s', (name, expected) => {
        expect(displayName(name)).toBe(expected)
    })

    it('deja el título como está si no lleva recuento o si solo era el recuento', () => {
        expect(displayName('Manifestación en Sol')).toBe('Manifestación en Sol')
        expect(displayName('Afectadas 3 líneas de EMT.')).toBe('Afectadas 3 líneas de EMT.')
    })
})

describe('withoutFinalStop', () => {
    it('quita los puntos y espacios del final y deja lo demás', () => {
        expect(withoutFinalStop('Obras en Sol. . ')).toBe('Obras en Sol')
        expect(withoutFinalStop('Sol. Centro')).toBe('Sol. Centro')
        expect(withoutFinalStop('...')).toBe('')
    })
})

describe('incidenceGroups', () => {
    const at = (overrides: Parameters<typeof incidence>[0]) => incidence({ start: '2026-12-01T09:00:00Z', duration: 'PT3H', ...overrides })
    const idOf = (n: number) => `00000000-0000-4000-8000-00000000000${n}`

    it('junta en una sola incidencia todas las líneas a las que afecta', () => {
        const statuses = lineStatuses(map, [at({ id: idOf(1), lines: ['101', '102'] })], NOW)

        const groups = incidenceGroups(statuses)

        expect(groups).toHaveLength(1)
        expect(groups[0].lines.map(item => item.shortName)).toEqual(['L1', 'L2'])
        expect(groups[0].incidence.id).toBe(idOf(1))
    })

    it('junta los avisos que llegan uno por línea con el mismo título, gravedad y fin', () => {
        const same = { name: 'Gran Vía', severity: 'MODERATE' as const }
        const statuses = lineStatuses(map, [
            at({ id: idOf(1), lines: ['101'], ...same }),
            at({ id: idOf(2), lines: ['102'], ...same }),
            at({ id: idOf(3), lines: ['103'], ...same, duration: 'PT5H' }),
        ], NOW)

        const groups = incidenceGroups(statuses)

        expect(groups.map(group => group.lines.map(item => item.shortName))).toContainEqual(['L1', 'L2'])
        expect(groups).toHaveLength(2)
    })

    it('junta los avisos aunque el recuento de su título difiera y pone antes el que toca a más líneas', () => {
        const statuses = lineStatuses(map, [
            at({ id: idOf(1), lines: ['101'], name: 'Obras. Afectadas 3 líneas de EMT.' }),
            at({ id: idOf(2), lines: ['102'], name: 'Obras. Afectadas 2 líneas de EMT.' }),
            at({ id: idOf(3), lines: ['103'], name: 'Corte' }),
        ], NOW)

        const groups = incidenceGroups(statuses)

        expect(groups.map(group => group.lines.length)).toEqual([2, 1])
    })

    it('no incluye las líneas sin incidencia vigente y devuelve vacío si no hay ninguna', () => {
        expect(incidenceGroups(lineStatuses(map, [], NOW))).toEqual([])
        expect(incidenceGroups(lineStatuses(map, [at({ id: idOf(1), lines: ['101'] })], NOW)).flatMap(group => group.lines)).toHaveLength(1)
    })

    it('ordena de más a menos grave y, a igual gravedad, la que termina más tarde primero', () => {
        const incidences = [
            at({ id: idOf(1), lines: ['101'], severity: 'LOW', duration: 'PT2H' }),
            at({ id: idOf(2), lines: ['102'], severity: 'CRITICAL' }),
            at({ id: idOf(3), lines: ['103'], severity: 'LOW', duration: 'PT3H' }),
        ]

        expect(incidenceGroups(lineStatuses(map, incidences, NOW)).map(group => group.incidence.id)).toEqual([idOf(2), idOf(3), idOf(1)])
    })

    it('una línea con varias incidencias queda en la peor, no en las dos', () => {
        const incidences = [
            at({ id: idOf(1), lines: ['101'], severity: 'LOW' }),
            at({ id: idOf(2), lines: ['101'], severity: 'HIGH' }),
        ]

        const groups = incidenceGroups(lineStatuses(map, incidences, NOW))

        expect(groups.map(group => group.incidence.id)).toEqual([idOf(2)])
    })
})

describe('severitySections', () => {
    it('agrupa las incidencias por gravedad, de más a menos grave, sin bloques vacíos', () => {
        const at = (id: string, lines: string[], severity: Severity) => incidence({ id, lines, severity, start: '2026-12-01T09:00:00Z', duration: 'PT3H' })
        const groups = incidenceGroups(lineStatuses(map, [
            at('00000000-0000-4000-8000-000000000001', ['101'], 'LOW'),
            at('00000000-0000-4000-8000-000000000002', ['102'], 'CRITICAL'),
            at('00000000-0000-4000-8000-000000000003', ['103'], 'LOW'),
        ], NOW))

        const sections = severitySections(groups)

        expect(sections.map(section => [section.severity, section.groups.length])).toEqual([['CRITICAL', 1], ['LOW', 2]])
        expect(severitySections([])).toEqual([])
    })
})

describe('cuándo pasa una incidencia, dicho con el día', () => {
    // Local dates: the day that is named is the one of the viewer.
    const now = new Date(2026, 11, 19, 10, 0)
    const at = (day: number, hour: number, minute = 0) => new Date(2026, 11, day, hour, minute)

    it.each([
        [at(19, 22), 'hoy'],
        [at(20, 8), 'mañana'],
        [at(18, 8), 'ayer'],
        [at(24, 20), 'el 24 dic'],
    ])('nombra el día de %s como «%s»', (date, phrase) => {
        expect(dayPhrase(date, now)).toBe(phrase)
    })

    it.each([
        [at(19, 12, 30), 'Hasta las 12:30'],
        [at(20, 8, 45), 'Hasta mañana a las 08:45'],
        [at(27, 8, 45), 'Hasta el 27 dic a las 08:45'],
    ])('dice hasta cuándo dura con el día si no es hoy (%s)', (end, label) => {
        expect(endLabel(end, now)).toBe(label)
    })

    it.each([
        ['aún no ha empezado', at(24, 20, 30), 'PT12H15M', 'Empieza el 24 dic a las 20:30'],
        ['está en marcha', at(19, 9), 'PT23H', 'Hasta mañana a las 08:00'],
        ['ya terminó', at(18, 7), 'PT1H', 'Terminó ayer a las 08:00'],
    ])('si %s lo dice así', (_case, start, duration, label) => {
        expect(timingLabel(incidence({ start: start.toISOString(), duration }), now)).toBe(label)
    })
})

describe('fechas completas', () => {
    it('escriben la hora con dos cifras, como los paneles', () => {
        expect(displayDate(new Date(2026, 11, 19, 0, 5).toISOString())).toBe('19 dic 2026, 00:05')
        expect(displayDate('no es una fecha')).toBe('no es una fecha')
    })
})
