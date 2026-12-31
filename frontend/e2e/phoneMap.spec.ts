import { expect, test } from '@playwright/test'

import { openHome } from './homeApi'

test.use({ viewport: { width: 390, height: 844 }, hasTouch: true, isMobile: true })

test('"Ver en el mapa" leaves the whole map in view', async ({ page }) => {
    await openHome(page, { lines: 40, affected: 2 })
    await page.getByRole('article', { name: /Retrasos en la línea 6/ }).getByRole('button', { name: /Ver en el mapa/ }).click()

    const map = page.getByRole('region', { name: /^Mapa de Metro/ })

    await expect(map).toBeInViewport({ ratio: 1 })
    // Still there when the fold has finished growing.
    await page.waitForTimeout(600)
    await expect(map).toBeInViewport({ ratio: 1 })
})

test('one finger over the map moves the page, and the map says how to move it', async ({ page }) => {
    await openHome(page, { lines: 40 })
    await page.getByText(/^Mapa de la red/).click()

    const canvas = page.getByLabel(/^Mapa interactivo/)

    await expect(canvas).toBeVisible()
    await expect(canvas).toHaveCSS('touch-action', 'pan-x pan-y')
    await expect(page.getByText('Usa dos dedos para mover el mapa')).toBeAttached()
})

test('pressing the plate of a line on the map opens that line', async ({ page }) => {
    await openHome(page, { lines: 40 })
    await page.getByText(/^Mapa de la red/).click()
    await page.getByRole('button', { name: /^Línea L6, moderada/ }).tap()

    await expect(page.getByRole('heading', { name: 'Línea L6: Norte - Sur' })).toBeInViewport()
    await expect(page).toHaveURL(/linea=106/)
})
