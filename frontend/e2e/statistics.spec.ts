import { expect, test } from '@playwright/test'

import { stubStatistics } from './statisticsApi'

test.beforeEach(async ({ page }) => {
    await page.clock.setFixedTime(new Date('2026-12-16T10:00:00Z'))
    await stubStatistics(page)
})

test('un visitante consulta cómo fue el último mes, lo compara y recorre la evolución', async ({ page }) => {
    await page.goto('/estadisticas')

    await expect(page.getByRole('heading', { name: 'Estadísticas', level: 1 })).toBeVisible()
    await expect(page.getByText('noviembre de 2026', { exact: true }).first()).toBeVisible()
    await expect(page.getByText(/Metro de Madrid sumó/)).toBeVisible()
    await expect(page.getByText(/ que octubre de 2026$/).first()).toBeVisible()

    await page.getByRole('button', { name: 'Periodo anterior' }).click()

    await expect(page).toHaveURL(/fecha=2026-10-01/)
    await expect(page.getByText(/En octubre de 2026, Metro de Madrid sumó/)).toBeVisible()

    await page.getByRole('tab', { name: 'Evolución' }).click()

    await expect(page).toHaveURL(/vista=evolucion/)
    await expect(page.getByRole('list', { name: 'Incidencias por periodo' })).toBeVisible()
})

test('el ranking lleva a la estadística de una línea y se puede volver a todo el mapa', async ({ page }) => {
    await page.goto('/estadisticas')

    await page.getByRole('tab', { name: 'Líneas' }).click()
    await page.getByRole('button', { name: /Ver las estadísticas de la línea L/ }).first().click()

    await expect(page).toHaveURL(/linea=\d+/)
    await expect(page.getByText(/sumó/)).toContainText('la línea L')
    await expect(page.getByRole('list', { name: /Líneas ordenadas por/ })).toHaveCount(0)

    await page.getByRole('button', { name: 'Ver todo el mapa' }).click()
    await page.getByRole('tab', { name: 'Líneas' }).click()

    await expect(page.getByRole('list', { name: /Líneas ordenadas por/ })).toBeVisible()
})

test('un periodo sin estadísticas lo dice y ofrece volver', async ({ page }) => {
    await page.goto('/estadisticas?periodo=mes&fecha=2024-01-01')

    await expect(page.getByText(/no tiene estadísticas/)).toBeVisible()
})

test.describe('en el móvil', () => {
    test.use({ viewport: { width: 390, height: 844 }, hasTouch: true })

    test('una barra fija dice qué se mira y las secciones responden a las preguntas', async ({ page }) => {
        await page.goto('/estadisticas')

        const bar = page.getByRole('button', { name: /Cambiar mapa, línea o periodo/ })
        await expect(bar).toBeVisible()
        await expect(page.getByRole('tab')).toHaveCount(0)

        // The ranking of the open section loads by itself: wait for it to finish so that nothing moves under the
        // finger.
        await expect(page.getByRole('list', { name: /Líneas ordenadas por/ })).toBeVisible()

        // The code of a line is never cut, even if it is long (SE766) and the name next to it fills the row.
        const clipped = await page.getByRole('list', { name: /Líneas ordenadas por/ }).evaluate(list =>
            [...list.querySelectorAll('li span[style]')].filter(plate => plate.scrollWidth > plate.clientWidth + 1).map(plate => plate.textContent))

        expect(clipped).toEqual([])
        await page.getByRole('button', { name: /¿Cuándo empiezan\?/ }).tap()
        await expect(page.getByRole('list', { name: 'Incidencias por hora de inicio' })).toBeVisible()

        await page.evaluate(() => window.scrollTo(0, document.body.scrollHeight))
        await expect(bar).toBeInViewport()

        // The buttons are inside the bar: their radius is the one of the bar minus border and padding, not the same.
        const radius = (element: Element) => Number.parseFloat(getComputedStyle(element).borderTopLeftRadius)
        const outer = await bar.locator('xpath=ancestor::*[contains(@class, "bar")][1]').evaluate(radius)
        const inner = await page.getByRole('button', { name: 'Periodo anterior' }).evaluate(radius)

        expect(inner).toBeLessThan(outer)
        expect(inner).toBeGreaterThanOrEqual(outer / 2)

        await page.getByRole('button', { name: 'Periodo anterior' }).tap()
        await expect(page).toHaveURL(/fecha=2026-10-01/)
    })
})

test('se busca una línea por su código y vaciar el campo vuelve a todo el mapa', async ({ page }) => {
    await page.goto('/estadisticas')

    const field = page.getByRole('combobox', { name: 'Línea' })
    await field.fill('L3')
    await page.getByRole('option', { name: /L3 · / }).click()

    await expect(page).toHaveURL(/linea=3/)
    await expect(page.getByText(/sumó/)).toContainText('la línea L3')

    await field.fill('')

    await expect(page).not.toHaveURL(/linea=/)
})
