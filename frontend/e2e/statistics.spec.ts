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

    await page.getByLabel('Línea').selectOption('')
    await page.getByRole('tab', { name: 'Líneas' }).click()

    await expect(page.getByRole('list', { name: /Líneas ordenadas por/ })).toBeVisible()
})

test('un periodo sin estadísticas lo dice y ofrece volver', async ({ page }) => {
    await page.goto('/estadisticas?periodo=mes&fecha=2024-01-01')

    await expect(page.getByText(/no tiene estadísticas/)).toBeVisible()
})
