import { describe, expect, it } from 'vitest'

import {
    INSTANT_WINDOW_HOURS,
    dayPhrase,
    displayDate,
    endLabel,
    byRecent,
    incidenceGroups,
    noticeCount,
    severitySections,
    bySeverity,
    bySeverityThenRecent,
    incidenceEnd,
    timingLabel,
    isActive,
    describeNetwork,
    linesLabel,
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
    summary?: string
}): Incidence {
    return {
        id: overrides.id ?? '00000000-0000-4000-8000-000000000001',
        affectedNetwork: {
            provider: overrides.provider ?? 'seed',
            mapExternalId: overrides.mapExternalId ?? '1',
            lineExternalIds: overrides.lines ?? ['101'],
        },
        occurrence: { timestamp: overrides.start ?? '2026-12-01T09:30:00Z', duration: overrides.duration ?? 'PT2H' },
        description: { name: overrides.name ?? `Incidencia ${overrides.id ?? '1'}`, summary: overrides.summary ?? 'Resumen' },
        classification: { severity: overrides.severity ?? 'MODERATE', cause: 'OTHER' },
    }
}

describe('whether an incidence is current', () => {
    it('ends when its duration is added to its start', () => {
        expect(incidenceEnd(incidence({ start: '2026-12-01T09:30:00Z', duration: 'PT2H' })).toISOString())
            .toBe('2026-12-01T11:30:00.000Z')
    })

    it('keeps an instant notice current during its fixed window', () => {
        const instant = incidence({ start: '2026-12-01T09:00:00Z', duration: 'PT0S', severity: 'INFORMATIONAL' })

        expect(incidenceEnd(instant).toISOString())
            .toBe(new Date(Date.parse('2026-12-01T09:00:00Z') + INSTANT_WINDOW_HOURS * 3_600_000).toISOString())
    })

    it.each([
        ['before starting', '2026-12-01T10:30:00Z', 'PT1H', false],
        ['right at the start', '2026-12-01T10:00:00Z', 'PT1H', true],
        ['in progress', '2026-12-01T09:00:00Z', 'PT2H', true],
        ['right at the end', '2026-12-01T09:00:00Z', 'PT1H', false],
        ['already over', '2026-11-30T09:00:00Z', 'PT2H', false],
    ])('is current %s: %s', (_name, start, duration, expected) => {
        expect(isActive(incidence({ start, duration }), NOW)).toBe(expected)
    })
})

describe('status of each line', () => {
    it('marks the line affected by a current incidence and leaves the rest without incidences', () => {
        const [first, second, third] = lineStatuses(map, [incidence({ lines: ['101'] })], NOW)

        expect(first.severity).toBe('MODERATE')
        expect(first.until?.toISOString()).toBe('2026-12-01T11:30:00.000Z')
        expect(second.severity).toBeUndefined()
        expect(third.incidence).toBeUndefined()
    })

    it.each([
        ['another provider', { provider: 'otro' }],
        ['another map', { mapExternalId: '2' }],
        ['another line', { lines: ['999'] }],
        ['already over', { start: '2026-11-01T09:00:00Z' }],
    ])('ignores an incidence of %s', (_name, overrides) => {
        expect(lineStatuses(map, [incidence(overrides)], NOW).every(status => !status.severity)).toBe(true)
    })

    it('chooses the most serious incidence and, with the same severity, the one that ends later', () => {
        const light = incidence({ id: '00000000-0000-4000-8000-0000000000a1', severity: 'LOW' })
        const heavy = incidence({ id: '00000000-0000-4000-8000-0000000000a2', severity: 'HIGH' })
        const early = incidence({ id: '00000000-0000-4000-8000-0000000000a3', severity: 'HIGH', duration: 'PT1H' })

        expect(lineStatuses(map, [light, heavy], NOW)[0].incidence?.id).toBe(heavy.id)
        expect(lineStatuses(map, [early, heavy], NOW)[0].incidence?.id).toBe(heavy.id)
        expect(lineStatuses(map, [heavy, early], NOW)[0].incidence?.id).toBe(heavy.id)
        expect(lineStatuses(map, [heavy, light], NOW)[0].incidence?.id).toBe(heavy.id)
    })

    it('sorts first the lines with incidences, from most to least serious, and keeps the order of the rest', () => {
        const statuses = lineStatuses(map, [
            incidence({ lines: ['103'], severity: 'CRITICAL' }),
            incidence({ id: '00000000-0000-4000-8000-000000000002', lines: ['102'], severity: 'LOW' }),
        ], NOW)

        expect(bySeverity(statuses).map(status => status.line.externalId)).toEqual(['103', '102', '101'])
    })

    it('sorts the severities from most to least serious', () => {
        const order: Severity[] = ['INFORMATIONAL', 'LOW', 'MODERATE', 'HIGH', 'CRITICAL']

        expect(order.map(severity => severityRank(severity))).toEqual([1, 2, 3, 4, 5])
    })
})

describe('lines of the user and labels', () => {
    it('gathers the line identifiers of every subscription', () => {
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
    ])('extracts the ends of "%s"', (name, expected) => {
        expect(terminals(name)).toEqual(expected)
    })

    it('shows the local time in 24-hour format', () => {
        expect(timeLabel(new Date(2026, 11, 1, 7, 5))).toBe('07:05')
        expect(timeLabel(new Date(2026, 11, 1, 23, 59))).toBe('23:59')
        expect(timeLabel(new Date(2026, 11, 1, 9, 30).toISOString())).toBe('09:30')
    })
})

describe('diagram of tracks', () => {
    /** Ordinate of a track at the abscissa `x`, interpolating between its points. */
    function yAt(points: { x: number, y: number }[], x: number): number {
        const index = points.findIndex((point, i) => i > 0 && x <= point.x)
        const [a, b] = [points[index - 1], points[index]]

        return a.y + ((b.y - a.y) * (x - a.x)) / (b.x - a.x)
    }

    it.each([0, 1, 2, 3, 7, 10, 26])('with %i lines it keeps their order and never crosses two tracks', count => {
        const { lanes, height } = layoutLanes(count)

        expect(lanes).toHaveLength(count)

        for (const x of [84, 150, 210, 260, 400, 516]) {
            const ys = lanes.map(lane => yAt(lane.points, x))

            expect([...ys].sort((a, b) => a - b)).toEqual(ys)
            expect(new Set(ys).size).toBe(ys.length)
            expect(ys.every(y => y > 0 && y < height)).toBe(true)
        }
    })

    it('puts the incidence mark on the last section and a plate at each end of the track', () => {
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

    it('keeps the middle tracks straight and bends at 45° the ones of the outer blocks', () => {
        const { lanes } = layoutLanes(9)

        expect(lanes[4].points).toHaveLength(2)

        for (const lane of [lanes[0], lanes[8]]) {
            const [, start, end] = lane.points

            expect(Math.abs(end.y - start.y)).toBe(end.x - start.x)
        }
    })
})

describe('name of the route', () => {
    it.each([
        ['Línea 1: Norte - Sur', 'Norte - Sur'],
        ['Atocha - Chamartín', 'Atocha - Chamartín'],
        ['Cercanías C4:   Alcobendas - Parla', 'Alcobendas - Parla'],
    ])('removes the prefix with the code of "%s"', (name, expected) => {
        expect(routeName(name)).toBe(expected)
    })
})

describe('summary of the lines', () => {
    const codes = (count: number) => Array.from({ length: count }, (_, index) => String(index + 1))

    it.each([
        ['a single one', codes(1), 'Línea 1'],
        ['eight, the most that are named', codes(8), 'Líneas 1, 2, 3, 4, 5, 6, 7, 8'],
        ['nine', codes(9), 'Líneas 1, 2, 3, 4, 5, 6, 7, 8 y 1 más'],
        ['the whole network', codes(217), 'Líneas 1, 2, 3, 4, 5, 6, 7, 8 y 209 más'],
    ])('names %s', (_name, labels, expected) => {
        expect(linesLabel(labels)).toBe(expected)
    })
})

describe('names of the affected network', () => {
    it('translates the external identifiers with the catalogue', () => {
        const described = describeNetwork(
            { provider: 'seed', mapExternalId: '1', lineExternalIds: ['101', '103'] },
            [map],
        )

        expect(described.mapName).toBe('Metro')
        expect(described.lines.map(item => item.label)).toEqual(['L1', 'L3'])
        expect(described.lines[0].line?.id).toBe(1)
    })

    it('gives the lines in the order of the map, and after them the ones that the map does not have', () => {
        const described = describeNetwork(
            { provider: 'seed', mapExternalId: '1', lineExternalIds: ['999', '103', '998', '101'] },
            [map],
        )

        expect(described.lines.map(item => item.label)).toEqual(['L1', 'L3', '999', '998'])
    })

    it.each([
        ['a map that the catalogue does not know', { provider: 'seed', mapExternalId: '9', lineExternalIds: ['101'] }, 'Mapa 9', ['101']],
        ['another provider', { provider: 'otro', mapExternalId: '1', lineExternalIds: ['101'] }, 'Mapa 1', ['101']],
        ['an unknown line', { provider: 'seed', mapExternalId: '1', lineExternalIds: ['999'] }, 'Metro', ['999']],
    ])('shows the identifiers when there is %s', (_name, network, mapName, labels) => {
        const described = describeNetwork(network, [map])

        expect(described.mapName).toBe(mapName)
        expect(described.lines.map(item => item.label)).toEqual(labels)
        expect(described.lines.every(item => item.line === undefined) || mapName === 'Metro').toBe(true)
    })
})

describe('order of the incidences', () => {
    const older = incidence({ id: '00000000-0000-4000-8000-0000000000c1', start: '2026-12-01T08:00:00Z', severity: 'HIGH' })
    const newer = incidence({ id: '00000000-0000-4000-8000-0000000000c2', start: '2026-12-01T09:00:00Z', severity: 'HIGH' })
    const light = incidence({ id: '00000000-0000-4000-8000-0000000000c3', start: '2026-12-01T09:30:00Z', severity: 'LOW' })

    it('sorts the most recent one first', () => {
        expect([older, light, newer].sort(byRecent).map(item => item.id)).toEqual([light.id, newer.id, older.id])
    })

    it('sorts the most serious one first and, with the same severity, the most recent one', () => {
        expect([light, older, newer].sort(bySeverityThenRecent).map(item => item.id)).toEqual([newer.id, older.id, light.id])
    })
})

describe('displayName', () => {
    it.each([
        ['Obras: Marianistas. Afectadas 3 líneas de EMT.', 'Obras: Marianistas'],
        ['Obras: Calle Ciclón. Afectada línea 105 de EMT.', 'Obras: Calle Ciclón'],
        ['Gran Vía. Afectadas 12 líneas de EMT', 'Gran Vía'],
        ['Huelga. Afectadas todas las líneas de EMT.', 'Huelga'],
    ])('removes the count that the provider adds at the end of %s', (name, expected) => {
        expect(displayName(name)).toBe(expected)
    })

    it('leaves the title as it is if it has no count or if it was only the count', () => {
        expect(displayName('Manifestación en Sol')).toBe('Manifestación en Sol')
        expect(displayName('Afectadas 3 líneas de EMT.')).toBe('Afectadas 3 líneas de EMT.')
    })
})

describe('withoutFinalStop', () => {
    it('removes the periods and spaces at the end and leaves the rest', () => {
        expect(withoutFinalStop('Obras en Sol. . ')).toBe('Obras en Sol')
        expect(withoutFinalStop('Sol. Centro')).toBe('Sol. Centro')
        expect(withoutFinalStop('...')).toBe('')
    })
})

describe('incidenceGroups', () => {
    const at = (overrides: Parameters<typeof incidence>[0]) => incidence({ start: '2026-12-01T09:00:00Z', duration: 'PT3H', ...overrides })
    const idOf = (n: number) => `00000000-0000-4000-8000-00000000000${n}`

    it('joins in a single incidence every line it affects', () => {
        const statuses = lineStatuses(map, [at({ id: idOf(1), lines: ['101', '102'] })], NOW)

        const groups = incidenceGroups(statuses)

        expect(groups).toHaveLength(1)
        expect(groups[0].lines.map(item => item.shortName)).toEqual(['L1', 'L2'])
        expect(groups[0].incidence.id).toBe(idOf(1))
    })

    it('joins the notices that arrive one per line with the same title, severity and end', () => {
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

    it('joins the notices even if the count of their title differs and puts first the one that touches more lines', () => {
        const statuses = lineStatuses(map, [
            at({ id: idOf(1), lines: ['101'], name: 'Obras. Afectadas 3 líneas de EMT.' }),
            at({ id: idOf(2), lines: ['102'], name: 'Obras. Afectadas 2 líneas de EMT.' }),
            at({ id: idOf(3), lines: ['103'], name: 'Corte' }),
        ], NOW)

        const groups = incidenceGroups(statuses)

        expect(groups.map(group => group.lines.length)).toEqual([2, 1])
    })

    it('does not include the lines without a current incidence and returns empty if there is none', () => {
        expect(incidenceGroups(lineStatuses(map, [], NOW))).toEqual([])
        expect(incidenceGroups(lineStatuses(map, [at({ id: idOf(1), lines: ['101'] })], NOW)).flatMap(group => group.lines)).toHaveLength(1)
    })

    it('sorts from most to least serious and, with the same severity, the one that ends later first', () => {
        const incidences = [
            at({ id: idOf(1), lines: ['101'], severity: 'LOW', duration: 'PT2H' }),
            at({ id: idOf(2), lines: ['102'], severity: 'CRITICAL' }),
            at({ id: idOf(3), lines: ['103'], severity: 'LOW', duration: 'PT3H' }),
        ]

        expect(incidenceGroups(lineStatuses(map, incidences, NOW)).map(group => group.incidence.id)).toEqual([idOf(2), idOf(3), idOf(1)])
    })

    it('does not join two notices with the same title, severity and end if they say something different', () => {
        const same = { name: 'Tren de las 08:50', severity: 'MODERATE' as const }
        const groups = incidenceGroups(lineStatuses(map, [
            at({ id: idOf(1), lines: ['101'], ...same, summary: 'Circula con 31 minutos de demora.' }),
            at({ id: idOf(2), lines: ['102'], ...same, summary: 'No presta servicio entre Utrera y Dos Hermanas.' }),
        ], NOW))

        expect(groups).toHaveLength(2)
    })

    it('keeps with the worst one the others that also affect its lines, from most to least serious and without repeating them', () => {
        const [status, other] = lineStatuses(map, [
            at({ id: idOf(1), lines: ['101'], severity: 'INFORMATIONAL', name: 'Horarios' }),
            at({ id: idOf(2), lines: ['101', '102'], severity: 'LOW', name: 'Ascensor' }),
            at({ id: idOf(3), lines: ['101', '102'], severity: 'HIGH', name: 'Accidente' }),
            // The provider gives the same notice twice.
            at({ id: idOf(4), lines: ['101'], severity: 'LOW', name: 'Ascensor' }),
            at({ id: idOf(5), lines: ['101'], severity: 'HIGH', name: 'Accidente' }),
        ], NOW)

        expect(status.incidence?.id).toBe(idOf(3))
        expect(status.others.map(item => item.id)).toEqual([idOf(2), idOf(1)])
        expect(other.others.map(item => item.id)).toEqual([idOf(2)])

        const groups = incidenceGroups([status, other])

        expect(groups).toHaveLength(1)
        expect(groups[0].others.map(item => item.id)).toEqual([idOf(2), idOf(1)])
        expect(noticeCount(groups)).toBe(3)
    })

    it('counts once a notice that is the worst of a line and one of the others of another line', () => {
        const groups = incidenceGroups(lineStatuses(map, [
            at({ id: idOf(1), lines: ['101'], severity: 'HIGH', name: 'Accidente' }),
            at({ id: idOf(2), lines: ['101', '102'], severity: 'LOW', name: 'Ascensor' }),
        ], NOW))

        expect(groups.map(group => group.others.length)).toEqual([1, 0])
        expect(noticeCount(groups)).toBe(2)
    })

    it('of two notices with the same severity and end, the most recent one is seen', () => {
        const [status] = lineStatuses(map, [
            at({ id: idOf(1), start: '2026-12-01T08:00:00Z', duration: 'PT4H', name: 'Tren', summary: '16 minutos de demora' }),
            at({ id: idOf(2), start: '2026-12-01T09:00:00Z', duration: 'PT3H', name: 'Tren', summary: '34 minutos de demora' }),
        ], NOW)

        expect(status.incidence?.id).toBe(idOf(2))
        expect(status.others).toHaveLength(1)
    })

    it('a line with several incidences goes in the worst one, not in both', () => {
        const incidences = [
            at({ id: idOf(1), lines: ['101'], severity: 'LOW' }),
            at({ id: idOf(2), lines: ['101'], severity: 'HIGH' }),
        ]

        const groups = incidenceGroups(lineStatuses(map, incidences, NOW))

        expect(groups.map(group => group.incidence.id)).toEqual([idOf(2)])
    })
})

describe('severitySections', () => {
    it('groups the incidences by severity, from most to least serious, without empty blocks', () => {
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

describe('when an incidence happens, said with the day', () => {
    // Local dates: the day that is named is the one of the viewer.
    const now = new Date(2026, 11, 19, 10, 0)
    const at = (day: number, hour: number, minute = 0) => new Date(2026, 11, day, hour, minute)

    it.each([
        [at(19, 22), 'hoy'],
        [at(20, 8), 'mañana'],
        [at(18, 8), 'ayer'],
        [at(24, 20), 'el 24 dic'],
    ])('names the day of %s as «%s»', (date, phrase) => {
        expect(dayPhrase(date, now)).toBe(phrase)
    })

    it.each([
        [at(19, 12, 30), 'Hasta las 12:30'],
        [at(20, 8, 45), 'Hasta mañana a las 08:45'],
        [at(27, 8, 45), 'Hasta el 27 dic a las 08:45'],
    ])('says until when it lasts with the day if it is not today (%s)', (end, label) => {
        expect(endLabel(end, now)).toBe(label)
    })

    it.each([
        ['it has not started yet', at(24, 20, 30), 'PT12H15M', 'Empieza el 24 dic a las 20:30'],
        ['it is in progress', at(19, 9), 'PT23H', 'Hasta mañana a las 08:00'],
        ['it already ended', at(18, 7), 'PT1H', 'Terminó ayer a las 08:00'],
    ])('if %s it says so', (_case, start, duration, label) => {
        const here = { ...map, timezone: Intl.DateTimeFormat().resolvedOptions().timeZone }

        expect(timingLabel(incidence({ start: start.toISOString(), duration }), here, now)).toBe(label)
    })
})

describe('complete dates', () => {
    it('write the hour with two digits, like the station boards', () => {
        expect(displayDate(new Date(2026, 11, 19, 0, 5).toISOString())).toBe('19 dic 2026, 00:05')
        expect(displayDate('no es una fecha')).toBe('no es una fecha')
    })
})
