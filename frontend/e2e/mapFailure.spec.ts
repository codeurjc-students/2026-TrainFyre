import { expect, test, type Page } from '@playwright/test'

const API = 'https://localhost:443/api/v2'
const MAP_ID = '22222222-2222-4222-8222-222222222201'
const CORS = { 'Access-Control-Allow-Origin': 'http://localhost:4173' }

const map = {
    id: MAP_ID, provider: 'seed', externalId: '1', name: 'Metro', timezone: 'Europe/Madrid', country: 'ES', website: null,
    lastUpdatedAt: '2026-10-02T00:00:00Z', bounds: { south: 40.4, west: -3.8, north: 40.5, east: -3.6 },
}
const line = { id: 6, externalId: '106', shortName: 'L6', longName: 'Línea 6: Norte - Sur', type: 'METRO', color: '9A9A9A', textColor: 'FFFFFF' }

async function openHome(page: Page) {
    const reply = (body: unknown) => ({ status: 200, contentType: 'application/json', headers: CORS, body: JSON.stringify(body) })

    await page.route(`${API}/maps?**`, route => route.fulfill(reply({ content: [map], page: 0, hasNext: false })))
    await page.route(`${API}/maps/${MAP_ID}`, route => route.fulfill(reply({ ...map, lines: [{ ...line, hasGeometry: true }] })))
    await page.route(`${API}/maps/${MAP_ID}/geometry`, route => route.fulfill(reply({
        type: 'FeatureCollection',
        features: [{ type: 'Feature', id: 6, properties: { ...line, lineId: 6 }, geometry: { type: 'MultiLineString', coordinates: [[[-3.75, 40.41], [-3.65, 40.48]]] } }],
    })))
    await page.route(`${API}/incidences?**`, route => route.fulfill(reply({
        content: [{
            id: '00000000-0000-4000-8000-000000000002',
            affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['106'] },
            occurrence: { timestamp: new Date(Date.now() - 30 * 60_000).toISOString(), duration: 'PT2H' },
            description: { name: 'Retrasos en la línea 6', summary: 'Retrasos de 10 minutos.' },
            classification: { severity: 'MODERATE', cause: 'TECHNICAL_PROBLEM' },
        }],
        page: 0, size: 100, totalElements: 1,
    })))

    await page.goto('/')
}

async function expectIncidencesAndDiagram(page: Page) {
    await expect(page.getByRole('article', { name: /Retrasos en la línea 6/ })).toBeVisible()
    await expect(page.getByRole('img', { name: /Con incidencia: L6 \(moderada\)/ })).toBeVisible()
    await expect(page.getByText('Algo no ha salido bien')).toHaveCount(0)
}

test('a browser that cannot draw the map still shows the incidences and the diagram', async ({ page }) => {
    await page.addInitScript(() => {
        HTMLCanvasElement.prototype.getContext = () => null
    })
    await openHome(page)

    await expect(page.getByText('Este navegador no puede mostrar el mapa')).toBeVisible()
    await expect(page.getByRole('button', { name: 'Recargar página' })).toHaveCount(0)
    await expectIncidencesAndDiagram(page)
})

test('if the file of the map is no longer in the server, the incidences stay and the page can be reloaded', async ({ page }) => {
    await page.route(/NetworkMap.*\.js/, route => route.fulfill({ status: 404 }))
    await openHome(page)

    await expect(page.getByText('No se ha podido cargar el mapa.')).toBeVisible()
    await expectIncidencesAndDiagram(page)

    await page.unroute(/NetworkMap.*\.js/)
    await page.getByRole('button', { name: 'Recargar página' }).click()

    await expect(page.getByText('No se ha podido cargar el mapa.')).toHaveCount(0)
    await expect(page.getByRole('region', { name: /^Mapa de Metro/ })).toBeVisible()
})
