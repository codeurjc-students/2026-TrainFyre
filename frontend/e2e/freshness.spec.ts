import { expect, test } from '@playwright/test'

import { openHome } from './homeApi'

const API = 'https://localhost:443/api/v2'
const CORS = { 'Access-Control-Allow-Origin': 'http://localhost:4173' }

const incidence = {
    id: '00000000-0000-4000-8000-0000000000a1',
    affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['101'] },
    occurrence: { timestamp: new Date(Date.now() - 60_000).toISOString(), duration: 'PT2H' },
    description: { name: 'Retrasos en la línea 1', summary: 'Retrasos de 10 minutos.' },
    classification: { severity: 'MODERATE', cause: 'TECHNICAL_PROBLEM' },
}

test('if a refresh fails the list is still seen, the time is told and it refreshes by itself when the network returns', async ({ page }) => {
    let online = true

    await page.route(`${API}/maps?**`, route => route.fulfill({ status: 200, contentType: 'application/json', headers: CORS, body: JSON.stringify({ content: [], page: 0, hasNext: false }) }))
    await page.route(`${API}/incidences?**`, route => online
        ? route.fulfill({ status: 200, contentType: 'application/json', headers: CORS, body: JSON.stringify({ content: [incidence], page: 0, size: 100, totalElements: 1 }) })
        : route.abort('failed'))

    await page.goto('/incidencias')

    await expect(page.getByRole('link', { name: 'Retrasos en la línea 1' })).toBeVisible()
    await expect(page.getByText(/^Datos de las \d\d:\d\d \(ahora mismo\)$/)).toBeVisible()

    online = false
    await page.getByRole('button', { name: 'Actualizar' }).click()

    await expect(page.getByRole('alert')).toContainText('No se pudo actualizar. Lo que ves es de las')
    await expect(page.getByRole('link', { name: 'Retrasos en la línea 1' })).toBeVisible()

    online = true
    await page.getByRole('button', { name: 'Reintentar' }).click()

    await expect(page.getByRole('alert')).toHaveCount(0)
    await expect(page.getByRole('link', { name: 'Retrasos en la línea 1' })).toBeVisible()
})

test('the home page left open refreshes by itself: it does not draw the map again if nothing changes, and shows what is new', async ({ page }) => {
    await page.clock.install()
    await openHome(page, { lines: 2 })

    const plate = page.locator('.maplibregl-marker').first()

    await expect(plate).toBeVisible()
    // The map finishes framing the network, which places the plates again.
    await page.clock.runFor(3000)
    await plate.evaluate(element => { element.dataset.same = 'yes' })

    const asked: string[] = []

    page.on('request', request => { if (/\/api\/v2\//.test(request.url())) asked.push(new URL(request.url()).pathname) })
    await page.clock.runFor(125_000)

    // Only the incidences: the maps hardly change.
    await expect.poll(() => asked).toEqual(['/api/v2/incidences'])
    await expect(page.getByText(/^Datos de las \d\d:\d\d \(ahora mismo\)$/)).toBeVisible()
    await expect(plate).toHaveAttribute('data-same', 'yes')

    const accident = {
        ...incidence,
        affectedNetwork: { ...incidence.affectedNetwork, lineExternalIds: ['106'] },
        description: { name: 'Accidente en Moncloa', summary: 'Sin servicio.' },
        classification: { severity: 'CRITICAL', cause: 'ACCIDENT' },
    }
    const delay = { ...accident, id: '00000000-0000-4000-8000-000000000002', description: { name: 'Retrasos en la línea 6', summary: 'Retrasos.' }, classification: { severity: 'MODERATE', cause: 'OTHER' } }

    await page.route(`${API}/incidences?**`, route => route.fulfill({
        status: 200, contentType: 'application/json', headers: CORS, body: JSON.stringify({ content: [delay, accident], page: 0, size: 100, totalElements: 2 }),
    }))
    await page.clock.runFor(125_000)

    // The most serious one takes the panel, and the other is one press away.
    const panel = page.getByRole('article', { name: /Crítica\. Accidente en Moncloa/ })

    await expect(panel).toBeVisible()
    await panel.getByText('Y 1 incidencia más').click()
    await expect(panel.getByRole('link', { name: 'Moderada. Retrasos en la línea 6' })).toBeVisible()
})
