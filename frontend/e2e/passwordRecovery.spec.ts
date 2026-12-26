import { expect, test } from '@playwright/test'

import type { Page } from '@playwright/test'

const AUTH_URL = 'https://localhost:443/api/v2/auth'
const CORS_HEADERS = {
    'Access-Control-Allow-Origin': 'http://localhost:4173',
    'Access-Control-Allow-Methods': 'POST, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type',
}
const PASSWORD = 'trenes-puntuales-2026'

/** Answers the requests to `path` and returns the bodies it receives. */
async function answer(page: Page, path: string, status: number) {
    const bodies: unknown[] = []

    await page.route(`${AUTH_URL}/${path}`, async route => {
        const preflight = route.request().method() === 'OPTIONS'

        if (!preflight) bodies.push(route.request().postDataJSON())
        await route.fulfill({ status: preflight ? 204 : status, headers: CORS_HEADERS })
    })

    return bodies
}

test('whoever forgot the password asks for a link from the sign-in page', async ({ page }) => {
    const requests = await answer(page, 'password-recovery', 202)

    await page.goto('/acceso')
    await page.getByRole('link', { name: '¿Has olvidado tu contraseña?' }).click()
    await page.getByLabel('Correo electrónico').fill('pablo@trainfyre.test')
    await page.getByRole('button', { name: 'Enviar enlace' }).click()

    await expect(page.getByText('Si hay una cuenta con pablo@trainfyre.test, te hemos enviado un enlace.')).toBeVisible()
    expect(requests).toEqual([{ email: 'pablo@trainfyre.test' }])
})

test('the link chooses another password, also after a reload, and leads to sign in', async ({ page }) => {
    const changes = await answer(page, 'password-reset', 204)

    await page.goto('/nueva-contrasena?token=abc_DEF-123')
    await expect(page).toHaveURL(/\/nueva-contrasena$/)
    await page.reload()
    await page.getByLabel('Nueva contraseña', { exact: true }).fill(PASSWORD)
    await page.getByLabel('Repetir contraseña').fill(PASSWORD)
    await page.getByRole('button', { name: 'Cambiar contraseña' }).click()

    await expect(page).toHaveURL(/\/acceso$/)
    await expect(page.getByText('Contraseña cambiada. Ya puedes iniciar sesión con ella.')).toBeVisible()
    expect(changes).toEqual([{ token: 'abc_DEF-123', password: PASSWORD }])
})

test.describe('on the narrowest phones', () => {
    test.use({ viewport: { width: 320, height: 640 }, hasTouch: true })

    for (const route of ['/acceso', '/recuperar-contrasena', '/nueva-contrasena?token=abc', '/nueva-contrasena']) {
        test(`${route} does not overflow`, async ({ page }) => {
            await page.goto(route)
            await expect(page.getByRole('heading', { level: 1 })).toBeVisible()

            expect(await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)).toBe(0)
        })
    }
})
