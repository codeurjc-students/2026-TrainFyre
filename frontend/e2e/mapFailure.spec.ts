import { expect, test, type Page } from '@playwright/test'

import { openHome } from './homeApi'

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

test('on a wide screen, the diagram of a network with hundreds of lines can be read', async ({ page }) => {
    await page.route(/NetworkMap.*\.js/, route => route.fulfill({ status: 404 }))
    await openHome(page, { lines: 239 })

    const diagram = page.getByRole('figure', { name: 'Esquema de Metro' })
    const plate = await diagram.locator('rect').first().boundingBox()

    expect(plate!.height).toBeGreaterThan(20)
    // It scrolls inside its frame, which fits in the window.
    expect(await diagram.evaluate(frame => frame.scrollHeight > frame.clientHeight && frame.clientHeight < innerHeight)).toBe(true)
})
