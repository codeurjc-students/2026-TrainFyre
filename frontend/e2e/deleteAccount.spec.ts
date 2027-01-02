import { expect, test } from '@playwright/test'

import type { Page } from '@playwright/test'

const USER = 'https://localhost:443/api/v2/users'
const USER_ID = '00000000-0000-4000-8000-000000000001'
const PASSWORD = 'trenes-puntuales-2026'
const CORS = {
    'Access-Control-Allow-Origin': 'http://localhost:4173',
    'Access-Control-Allow-Methods': 'GET, DELETE, OPTIONS',
    'Access-Control-Allow-Headers': 'Authorization, Content-Type',
}

/** Opens the account of a signed-in rider in a fake server that knows their password. Returns the passwords it is given. */
async function openAccount(page: Page) {
    const profile = { email: 'pablo@trainfyre.test', roles: ['USER'], emailConfirmed: true, alertSubscriptions: [] }
    const given: string[] = []

    await page.route(`${USER}/*`, async route => {
        const request = route.request()

        if (request.method() === 'OPTIONS') return route.fulfill({ status: 204, headers: CORS })
        if (request.method() === 'GET') return route.fulfill({ headers: CORS, contentType: 'application/json', body: JSON.stringify(profile) })

        given.push(request.postDataJSON().currentPassword)
        if (given.at(-1) === PASSWORD) return route.fulfill({ status: 204, headers: CORS })

        return route.fulfill({
            status: 403, headers: CORS, contentType: 'application/problem+json',
            body: JSON.stringify({ status: 403, detail: 'The current password is not correct' }),
        })
    })
    await page.addInitScript(session => sessionStorage.setItem('trainfyre.session', JSON.stringify(session)), {
        id: USER_ID, token: 'token', deadline: Date.now() + 10 * 60_000, user: profile,
    })
    await page.goto('/cuenta')

    return given
}

test('deleting the account needs its password', async ({ page }) => {
    const given = await openAccount(page)
    const password = page.getByLabel('Tu contraseña', { exact: true })
    const remove = page.getByRole('button', { name: 'Eliminar mi cuenta' })

    await remove.dblclick()
    await expect(page.getByText('Rellena este campo.')).toBeVisible()
    await expect(password).toBeFocused()

    await password.fill('another-password')
    await password.press('Enter')
    expect(given).toEqual([])
    await remove.dblclick()
    await expect(page.getByText('La contraseña actual no es correcta.')).toBeVisible()
    await expect(page).toHaveURL(/\/cuenta$/)

    await password.fill(PASSWORD)
    await remove.dblclick()
    await expect(page).toHaveURL(/\/$/)
    await expect(page.getByText('Tu cuenta se ha eliminado.')).toBeVisible()
    expect(given).toEqual(['another-password', PASSWORD])
})
