import type { Page } from '@playwright/test'

const API = 'https://localhost:443/api/v2'
const MAP_ID = '22222222-2222-4222-8222-222222222201'
const CORS = { 'Access-Control-Allow-Origin': 'http://localhost:4173' }

const map = {
    id: MAP_ID, provider: 'seed', externalId: '1', name: 'Metro', timezone: 'Europe/Madrid', country: 'ES', website: null,
    lastUpdatedAt: '2026-10-02T00:00:00Z', bounds: { south: 40.4, west: -3.8, north: 40.5, east: -3.6 },
}

/** Lines from L6 on; L6 is the only one with an incidence. */
function linesOf(count: number) {
    return Array.from({ length: count }, (_, index) => ({
        id: 6 + index, externalId: String(106 + index), shortName: `L${6 + index}`, longName: `Línea ${6 + index}: Norte - Sur`, type: 'METRO', color: '9A9A9A', textColor: 'FFFFFF',
    }))
}

/** Every line stops in these stations, from north to south; the way back is the reverse. */
const STATIONS = ['Norte', 'Plaza Mayor', 'Universidad Pontificia de Comillas', 'Río', 'Sur']

function stopsOf(lines: ReturnType<typeof linesOf>) {
    const ids = STATIONS.map((_, index) => `p${index}`)

    return {
        stops: STATIONS.map((name, index) => ({ externalId: ids[index], name, latitude: 40.48 - index * 0.0175, longitude: -3.65 - index * 0.025 })),
        lines: lines.map(({ id, externalId }) => ({
            lineId: id, externalId, stopExternalIds: ids, stopSequences: [{ stopExternalIds: ids }, { stopExternalIds: ids.toReversed() }],
        })),
    }
}

/** Opens the home page with a network that has paths, and an incidence that affects its first lines, from L6 on. */
export async function openHome(page: Page, { lines: count = 1, affected = 1, path = '/', trains = [] as object[], departures = [] as object[] } = {}) {
    const lines = linesOf(count)
    // The same start in every answer: a refresh without changes brings the same data.
    const start = new Date(Date.now() - 30 * 60_000).toISOString()
    const reply = (body: unknown) => ({ status: 200, contentType: 'application/json', headers: CORS, body: JSON.stringify(body) })

    await page.route(`${API}/maps?**`, route => route.fulfill(reply({ content: [map], page: 0, hasNext: false })))
    await page.route(`${API}/maps/${MAP_ID}`, route => route.fulfill(reply({ ...map, lines: lines.map(line => ({ ...line, hasGeometry: true })) })))
    await page.route(`${API}/maps/${MAP_ID}/geometry`, route => route.fulfill(reply({
        type: 'FeatureCollection',
        features: lines.map((line, index) => ({
            type: 'Feature', id: line.id, properties: { ...line, lineId: line.id },
            geometry: { type: 'MultiLineString', coordinates: [[[-3.75, 40.41 + index * 0.0005], [-3.65, 40.48 + index * 0.0005]]] },
        })),
    })))
    await page.route(`${API}/maps/${MAP_ID}/stops`, route => route.fulfill(reply(stopsOf(lines))))
    await page.route(`${API}/trips/running?**`, route => route.fulfill(reply(trains)))
    await page.route(`${API}/trips/departures?**`, route => route.fulfill(reply(departures)))
    await page.route(`${API}/maps/sources/seed/1`, route => route.fulfill(reply({ ...map, lines: lines.map(line => ({ ...line, hasGeometry: true })) })))
    await page.route(`${API}/incidences?**`, route => route.fulfill(reply({
        content: [{
            id: '00000000-0000-4000-8000-000000000002',
            affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: lines.slice(0, affected).map(line => line.externalId) },
            occurrence: { timestamp: start, duration: 'PT2H' },
            description: { name: 'Retrasos en la línea 6', summary: 'Retrasos de 10 minutos.' },
            classification: { severity: 'MODERATE', cause: 'TECHNICAL_PROBLEM' },
        }],
        page: 0, size: 100, totalElements: 1,
    })))

    await page.goto(path)
}
