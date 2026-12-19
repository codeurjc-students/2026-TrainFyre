import { expect, test } from '@playwright/test'

const API = 'https://localhost:443/api/v2'
const CORS = { 'Access-Control-Allow-Origin': 'http://localhost:4173' }

const incidence = {
    id: '00000000-0000-4000-8000-0000000000a1',
    affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['101'] },
    occurrence: { timestamp: new Date(Date.now() - 60_000).toISOString(), duration: 'PT2H' },
    description: { name: 'Retrasos en la línea 1', summary: 'Retrasos de 10 minutos.' },
    classification: { severity: 'MODERATE', cause: 'TECHNICAL_PROBLEM' },
}

test('si una actualización falla se sigue viendo el listado, se avisa con la hora y al volver la red se actualiza solo', async ({ page }) => {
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
