import { expect, test } from '@playwright/test'

const API = 'https://localhost:443/api/v2'
const CORS = { 'Access-Control-Allow-Origin': 'http://localhost:4173', 'Access-Control-Allow-Headers': '*' }
const USER = { email: 'admin@trainfyre.test', roles: ['ADMIN'], emailConfirmed: true, alertSubscriptions: [] }

test('an administrator checks whether the data goes on arriving, also on a small phone', async ({ page }) => {
    await page.setViewportSize({ width: 320, height: 700 })
    const now = new Date().toISOString()
    const source = { provider: 'renfe', kind: 'ALERTS', lastReadAt: now, lastErrorAt: null, lastError: null, validUntil: null }

    await page.route(`${API}/**`, route => route.fulfill({ status: 404, headers: CORS, json: {} }))
    await page.route(`${API}/users/*`, route => route.fulfill({ headers: CORS, json: USER }))
    await page.route(`${API}/sources`, route => route.fulfill({
        headers: CORS, json: [source, { ...source, provider: 'metro-madrid', kind: 'TIMETABLE', validUntil: '2026-05-27' }],
    }))
    await page.addInitScript(session => sessionStorage.setItem('trainfyre.session', JSON.stringify(session)), {
        id: '00000000-0000-4000-8000-000000000001', token: 'token', deadline: Date.now() + 10 * 60_000, user: USER,
    })

    await page.goto('/admin/mapas')
    await page.getByRole('link', { name: 'Fuentes' }).click()

    await expect(page).toHaveURL(/\/admin\/fuentes$/)
    await expect(page.getByRole('heading', { name: '1 de 2 fuentes por revisar' })).toBeVisible()
    await expect(page.getByText('Caducó el 27 may')).toBeVisible()
    expect(await page.evaluate(() => document.documentElement.scrollWidth - innerWidth)).toBe(0)
})
