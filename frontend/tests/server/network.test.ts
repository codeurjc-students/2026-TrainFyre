import { afterAll, beforeAll, describe, expect, it } from 'vitest'

import {
    api, getDailyStatistics, getLinePunctuality, getPunctuality, getStatisticRange, loadDepartures, loadGeometry, loadIncidence,
    loadIncidences, loadMap, loadMapBySource, loadMapStops, loadMapSummaryPage, loadRunningTrips, login, logout, networkApi,
} from '../../src/api'
import { ADMIN, signal, unique } from './accounts'

import type { IncidenceDetails, LineInput, TransportMap } from '../../src/model'

const PROVIDER = 'client-tests'
const line = (code: string): LineInput => ({ externalId: code, name: { shortName: code, longName: `Línea ${code}` }, type: 'METRO', colors: { color: '0070BA', textColor: 'FFFFFF' } })

describe('a map in the real server', () => {
    const externalId = unique('map')
    let map: TransportMap

    beforeAll(async () => {
        await login(ADMIN.email, ADMIN.password)
        const id = await networkApi.createMap({ provider: PROVIDER, externalId, name: 'Mapa de prueba', timezone: 'Europe/Madrid', country: null, website: null }, [line('L1'), line('L2')])
        map = await loadMap(id, signal())
    })

    afterAll(async () => {
        if (map) await networkApi.deleteMap(map.id)
        logout()
    })

    it('is the same by its id and by its source, and is in the list of its lines', async () => {
        expect(map).toMatchObject({ provider: PROVIDER, externalId, name: 'Mapa de prueba', timezone: 'Europe/Madrid' })
        expect(map.lines.map(({ shortName }) => shortName).toSorted()).toEqual(['L1', 'L2'])

        expect((await loadMapBySource(PROVIDER, externalId, signal())).id).toBe(map.id)
        expect((await loadMapSummaryPage(0, signal(), [map.lines[0].id])).content.map(({ id }) => id)).toEqual([map.id])
    })

    it('shows a change of one of its lines', async () => {
        const [first] = map.lines
        await networkApi.updateLine(map.id, first.id, { name: { shortName: first.shortName, longName: 'Otro nombre' } })

        expect((await loadMap(map.id, signal())).lines.find(({ id }) => id === first.id)?.longName).toBe('Otro nombre')
    })

    it('has no paths, stops, trains or departures until its provider says them', async () => {
        expect((await loadGeometry(map.id, signal())).features).toEqual([])
        expect((await loadMapStops(map.id, signal())).stops).toEqual([])
        expect(await loadRunningTrips(map, map.lines[0], signal())).toEqual([])
        expect(await loadDepartures(map, map.lines[0], 'A', signal())).toEqual([])
    })

    it('has no score without trains, in the map and in each line', async () => {
        const query = { mapId: map.id, granularity: 'WEEK', date: '2026-10-12' } as const

        expect(await getPunctuality(query)).toMatchObject({ periodStart: '2026-10-12', whole: { trips: 0, reliability: null } })
        expect((await getLinePunctuality(query)).map(({ lineId }) => lineId).toSorted()).toEqual(map.lines.map(({ id }) => id).toSorted())
        expect(Array.isArray(await getDailyStatistics(query))).toBe(true)
        await expect(getStatisticRange(map.id)).resolves.toBeDefined()
    })

    it('publishes, corrects and deletes its incidences', async () => {
        const details: IncidenceDetails = {
            affectedNetwork: { provider: PROVIDER, mapExternalId: externalId, lineExternalIds: ['L1'] },
            occurrence: { timestamp: new Date().toISOString(), duration: 'PT2H' },
            description: { name: 'Tren averiado', summary: 'Un tren no puede seguir' },
            classification: { severity: 'MODERATE', cause: 'TECHNICAL_PROBLEM' },
        }
        const scope = { provider: PROVIDER, mapExternalId: externalId, current: true } as const
        // More than a page, which has two in these tests
        const ids = await Promise.all([1, 2, 3].map(() => api.createIncidence(details)))

        expect((await loadIncidences(signal(), scope)).map(({ id }) => id).toSorted()).toEqual(ids.toSorted())

        await api.updateIncidence(ids[0], { ...details, classification: { severity: 'HIGH', cause: 'OTHER' } })
        expect((await loadIncidence(ids[0], signal())).classification).toEqual({ severity: 'HIGH', cause: 'OTHER' })

        for (const id of ids) await api.deleteIncidence(id)
        await expect(loadIncidence(ids[0], signal())).rejects.toMatchObject({ status: 404, message: 'La incidencia no existe o ya no está disponible.' })
    })
})
