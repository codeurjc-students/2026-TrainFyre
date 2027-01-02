import { expect, test } from '@playwright/test'

import { stubStatistics } from './statisticsApi'

test.beforeEach(async ({ page }) => {
    await page.clock.setFixedTime(new Date('2026-12-16T10:00:00Z'))
    await stubStatistics(page)
})

test('a visitor lands on the last day with statistics and stays on the latest period on changing its size', async ({ page }) => {
    await page.goto('/estadisticas')

    await expect(page.getByText(/El 15 de diciembre de 2026, Metro de Madrid sumó .* que afectaron a \d de sus 5 líneas/)).toBeVisible()
    await expect(page.getByRole('button', { name: 'Periodo siguiente' })).toBeDisabled()

    await page.getByText('Semana', { exact: true }).click()
    await expect(page.getByText(/En la semana del 7 al 13 de diciembre de 2026/)).toBeVisible()

    await page.getByText('Mes', { exact: true }).click()
    await expect(page.getByText(/En noviembre de 2026/)).toBeVisible()
    await expect(page).not.toHaveURL(/fecha=/)
})

test('a visitor checks how the last month went, compares it and goes through the evolution', async ({ page }) => {
    await page.goto('/estadisticas?periodo=mes')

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

test('the ranking leads to the statistic of a line and one can go back to the whole map', async ({ page }) => {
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

test('a visitor checks how reliable the trains are and why, how they did before and which line is the worst', async ({ page }) => {
    await page.goto('/estadisticas')

    await expect(page.getByText('10 de 20 trenes')).toBeVisible()

    await page.getByRole('tab', { name: 'Fiabilidad' }).click()
    await expect(page).toHaveURL(/vista=fiabilidad/)
    await expect(page.getByText('(50 + 100) / 2 = 75')).toBeVisible()
    await expect(page.getByRole('list', { name: 'Cómo llegan los trenes' })).toBeVisible()
    await expect(page.getByText(/De otros 2 trenes no se sabe cómo llegaron/)).toBeVisible()

    await page.getByRole('tab', { name: 'Evolución' }).click()
    await page.getByRole('tabpanel', { name: 'Evolución' }).getByText('Fiabilidad', { exact: true }).click()
    await expect(page.getByRole('list', { name: 'Fiabilidad por periodo' })).toBeVisible()

    await page.getByRole('tab', { name: 'Líneas' }).click()
    await page.getByText('Menos fiables', { exact: true }).click()
    await expect(page.getByRole('list', { name: 'Líneas ordenadas por fiabilidad' }).getByRole('listitem').first()).toContainText('L1')
})

for (const width of [1280, 500, 320]) {
    test(`the figures of hundreds of thousands of trains fit in their column at ${width} px, in one line and with the bars aligned`, async ({ page }) => {
        await page.setViewportSize({ width, height: 900 })
        await page.goto('/estadisticas?periodo=anio')
        await (width > 1000 ? page.getByRole('tab', { name: 'Fiabilidad' }) : page.getByRole('button', { name: /^¿Es fiable\?/ })).click()

        for (const name of [/^Cómo llegan/, /por franja del día$/]) {
            const list = page.getByRole('list', { name })
            await expect(list).toBeVisible()

            const rows = await list.getByRole('listitem').evaluateAll(items => items.map(item => {
                const figure = item.lastElementChild!
                const text = document.createRange()
                text.selectNodeContents(figure)
                const lines = [...figure.querySelectorAll('span')].map(line => line.getClientRects().length + (line.scrollHeight > 30 ? 1 : 0))

                return { over: text.getBoundingClientRect().right - item.getBoundingClientRect().right, barEnd: item.children[1].getBoundingClientRect().right, lines }
            }))

            for (const row of rows) {
                expect(row.over).toBeLessThanOrEqual(0.5)
                expect(row.lines.every(count => count === 1)).toBe(true)
                expect(row.barEnd).toBeCloseTo(rows[0].barEnd, 0)
            }
        }
    })
}

test('a period without statistics says so and offers the last day', async ({ page }) => {
    await page.goto('/estadisticas?periodo=mes&fecha=2024-01-01')

    await expect(page.getByText(/no tiene estadísticas/)).toBeVisible()

    await page.getByRole('button', { name: 'Ver el último día' }).click()

    await expect(page.getByText(/El 15 de diciembre de 2026, Metro de Madrid sumó/)).toBeVisible()
})

test.describe('on phones', () => {
    test.use({ viewport: { width: 390, height: 844 }, hasTouch: true })

    test('a sticky bar says what is being looked at and the sections answer the questions', async ({ page }) => {
        await page.goto('/estadisticas?periodo=mes')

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

test('a line is searched by its code and emptying the field goes back to the whole map', async ({ page }) => {
    await page.goto('/estadisticas')

    const field = page.getByRole('combobox', { name: 'Línea' })
    await field.fill('L3')
    await page.getByRole('option', { name: /L3 · / }).click()

    await expect(page).toHaveURL(/linea=3/)
    await expect(page.getByText(/sumó/)).toContainText('la línea L3')

    await field.fill('')

    await expect(page).not.toHaveURL(/linea=/)
})
