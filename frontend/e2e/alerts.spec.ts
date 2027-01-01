import { expect, test } from '@playwright/test'

import type { Page } from '@playwright/test'

import type { Subscription, UpdateUser } from '../src/model'

const API = 'https://localhost:443/api/v2'
const USER_ID = '00000000-0000-4000-8000-000000000001'
const MAP_ID = '22222222-2222-4222-8222-222222222201'
const CORS = {
    'Access-Control-Allow-Origin': 'http://localhost:4173',
    'Access-Control-Allow-Methods': 'GET, PUT, OPTIONS',
    'Access-Control-Allow-Headers': 'Authorization, Content-Type',
}

/** As many lines as a network of buses, which are too many to go through one by one. */
const LINES = Array.from({ length: 220 }, (_, index) => ({
    id: index + 1, externalId: String(index + 1), shortName: String(index + 1), longName: `Embajadores - Barrio ${index + 1}`,
    type: 'BUS', color: '0072CE', textColor: 'FFFFFF',
}))

const summary = {
    id: MAP_ID, provider: 'emt', externalId: '1', name: 'EMT Madrid', timezone: 'Europe/Madrid', country: 'ES', website: null,
    lastUpdatedAt: '2026-10-02T00:00:00Z',
}

/** Opens the account of a signed-in rider whose alerts are kept by a fake server, which are returned. */
async function openAccount(page: Page) {
    const alerts: Subscription[] = []
    const profile = () => ({ email: 'pablo@trainfyre.test', roles: ['USER'], emailConfirmed: true, alertSubscriptions: alerts })
    const answer = (body: () => unknown) => ({ contentType: 'application/json', headers: CORS, body: JSON.stringify(body()) })

    await page.route(`${API}/maps?**`, route => route.fulfill(answer(() => ({ content: [summary], page: 0, hasNext: false }))))
    await page.route(`${API}/maps/${MAP_ID}`, route => route.fulfill(answer(() => ({ ...summary, lines: LINES }))))
    await page.route(`${API}/statistics/punctuality/lines?**`, route => route.fulfill(answer(() => [])))
    await page.route(`${API}/statistics/lines?**`, route => route.fulfill(answer(() => [])))
    await page.route(`${API}/users/*`, async route => {
        const request = route.request()

        if (request.method() === 'OPTIONS') {
            await route.fulfill({ status: 204, headers: CORS })
            return
        }
        if (request.method() === 'GET') {
            await route.fulfill(answer(profile))
            return
        }

        const change = request.postDataJSON() as UpdateUser

        for (const removed of change.alertSubscriptionListToDelete ?? []) {
            alerts.splice(alerts.findIndex(alert => JSON.stringify(alert) === JSON.stringify(removed)), 1)
        }
        alerts.push(...change.alertSubscriptionListToAdd ?? [])
        await route.fulfill({ status: 204, headers: CORS })
    })
    await page.addInitScript(session => sessionStorage.setItem('trainfyre.session', JSON.stringify(session)), {
        id: USER_ID, token: 'token', deadline: Date.now() + 10 * 60_000, user: profile(),
    })
    await page.goto('/cuenta')

    return alerts
}

test('a rider creates, edits and deletes an alert', async ({ page }) => {
    const alerts = await openAccount(page)

    await page.getByRole('combobox', { name: 'Mapa' }).click()
    await page.getByRole('option', { name: /EMT Madrid/ }).click()
    await page.getByLabel('Buscar línea').fill('187')
    await page.getByRole('checkbox', { name: /187/ }).check()
    await page.getByLabel('Desde las').fill('18:00')
    await page.getByLabel('Hasta las').fill('20:30')
    await page.getByRole('button', { name: 'Añadir alerta' }).click()

    const alert = page.getByRole('article')
    const week = page.getByRole('heading', { name: 'Tu semana' })

    await expect(page.getByRole('heading', { name: 'Alertas (1)' })).toBeVisible()
    // How its lines were last week is there as soon as there is one.
    await expect(week).toBeVisible()
    await expect(page.getByText('Todavía no hay datos de esa semana.')).toBeVisible()
    await expect(alert).toContainText('18:00 – 20:30')
    await expect(alert).toContainText('187')
    expect(alerts).toMatchObject([{ lines: [187], startTime: '18:00:00', daysOfTheWeek: ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY'] }])
    // Without a date it notifies for 30 days.
    expect((Date.parse(alerts[0].expiration) - Date.now()) / 86_400_000).toBeCloseTo(30, 1)

    await alert.getByRole('button', { name: 'Editar' }).click()
    await page.getByLabel('Hasta las').fill('21:00')
    await page.getByLabel('Sábado').check()
    await page.getByRole('button', { name: 'Guardar alerta' }).click()

    await expect(alert).toContainText('18:00 – 21:00')
    await expect(alert).toContainText('Sábado')
    await expect(page.getByRole('heading', { name: 'Alertas (1)' })).toBeVisible()

    await alert.getByRole('button', { name: 'Eliminar' }).click()
    await alert.getByRole('button', { name: 'Pulsa otra vez para confirmar' }).click()

    await expect(page.getByRole('heading', { name: 'Alertas (0)' })).toBeVisible()
    await expect(page.getByText('Todavía no hay alertas configuradas.')).toBeVisible()
    await expect(week).toHaveCount(0)
    expect(alerts).toEqual([])
})

test.describe('on the narrowest phones', () => {
    test.use({ viewport: { width: 320, height: 640 }, hasTouch: true })

    test('the form with more than 200 lines is short and does not overflow', async ({ page }) => {
        await openAccount(page)
        await page.getByRole('combobox', { name: 'Mapa' }).click()
        await page.getByRole('option', { name: /EMT Madrid/ }).click()

        await expect(page.getByRole('button', { name: 'Ver las 220 líneas' })).toBeVisible()
        await expect(page.getByRole('group', { name: 'Líneas de EMT Madrid' }).getByRole('checkbox')).toHaveCount(24)
        expect(await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)).toBe(0)
    })
})
