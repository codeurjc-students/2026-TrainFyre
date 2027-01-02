import { expect, test, type Page } from '@playwright/test'

const API = 'https://localhost:443/api/v2'
const CORS = { 'Access-Control-Allow-Origin': 'http://localhost:4173' }
const ID = '00000000-0000-4000-8000-000000000001'
const MIDDAY = new Date('2026-10-14T10:00:00Z')

const reply = (body: unknown) => ({ status: 200, contentType: 'application/json', headers: CORS, body: JSON.stringify(body) })

const line = (number: number) => ({
    id: number, externalId: `L${number}`, shortName: `L${number}`, longName: `Línea ${number}`, type: 'METRO', color: '0070BA', textColor: 'FFFFFF',
})

const map = {
    id: '22222222-2222-4222-8222-222222222201', provider: 'metro-madrid', externalId: 'madrid', name: 'Metro de Madrid', timezone: 'Europe/Madrid',
    country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z', bounds: null, lines: [1, 2, 3, 4].map(number => line(number)),
}

/** Opens an incidence of six hours that affects one of the four lines of its map, in the middle of its day. */
async function openIncidence(page: Page, { severity = 'HIGH', openEnded = false } = {}) {
    const incidence = {
        id: ID,
        affectedNetwork: { provider: map.provider, mapExternalId: map.externalId, lineExternalIds: ['L1'] },
        occurrence: { timestamp: '2026-10-14T08:00:00Z', duration: 'PT6H', openEnded },
        description: { name: 'Corte entre dos estaciones', summary: 'Resumen' },
        classification: { severity, cause: 'OTHER' },
    }

    await page.clock.setFixedTime(MIDDAY)
    await page.route(`${API}/maps/**`, route => route.fulfill(reply(map)))
    await page.route(`${API}/incidences/${ID}`, route => route.fulfill(reply(incidence)))
    await page.goto(`/incidencias/${ID}`)
    await expect(page.getByRole('heading', { name: incidence.description.name })).toBeVisible()
    await expect(page.getByText('Metro de Madrid', { exact: true }).first()).toBeVisible()
}

test('an incidence says which part of its map and of the day it takes', async ({ page }) => {
    await openIncidence(page)

    await expect(page.getByText('25 %: 1 de sus 4 líneas')).toBeVisible()
    await expect(page.getByText('25 %: 6 h de hoy')).toBeVisible()
})

test('without an announced end it only says the part of the map', async ({ page }) => {
    await openIncidence(page, { openEnded: true })

    await expect(page.getByText('25 %: 1 de sus 4 líneas')).toBeVisible()
    await expect(page.getByText('Parte del día')).toHaveCount(0)
})

test('an informational incidence has no impact', async ({ page }) => {
    await openIncidence(page, { severity: 'INFORMATIONAL' })

    await expect(page.getByText('Parte del mapa')).toHaveCount(0)
    await expect(page.getByText('Parte del día')).toHaveCount(0)
})
