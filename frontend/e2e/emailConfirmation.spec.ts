import { expect, test } from '@playwright/test'

import type { Page } from '@playwright/test'

const API_ORIGIN = 'https://localhost:443'
const CONFIRMATION_URL = `${API_ORIGIN}/api/v2/users/email-confirmation`
const CORS_HEADERS = { 'Access-Control-Allow-Origin': 'http://localhost:4173' }

/** Answers the confirmation with `status` and returns the tokens it receives. */
async function answerConfirmation(page: Page, status: number) {
    const tokens: string[] = []

    await page.route(CONFIRMATION_URL, async route => {
        const request = route.request()

        if (request.method() === 'OPTIONS') {
            await route.fulfill({
                status: 204,
                headers: {
                    ...CORS_HEADERS,
                    'Access-Control-Allow-Methods': 'POST, OPTIONS',
                    'Access-Control-Allow-Headers': 'Content-Type',
                },
            })
            return
        }

        tokens.push((request.postDataJSON() as { token: string }).token)
        await route.fulfill({ status, headers: CORS_HEADERS, contentType: 'application/json', body: status === 204 ? '' : '{"detail":"x"}' })
    })

    return tokens
}

test('the link of the email confirms the account and does not leave the token in the address', async ({ page }) => {
    const tokens = await answerConfirmation(page, 204)

    await page.goto('/confirmar-correo?token=abc_DEF-123')

    await expect(page.getByRole('heading', { name: 'Correo confirmado' })).toBeVisible()
    await expect(page).toHaveURL(/\/confirmar-correo$/)
    await expect(page).toHaveTitle(/Confirmar correo/)
    expect(tokens).toEqual(['abc_DEF-123'])
    await page.getByRole('link', { name: 'Iniciar sesión' }).click()
    await expect(page).toHaveURL(/\/acceso$/)
})

test('an expired link explains it and offers to request another one', async ({ page }) => {
    await answerConfirmation(page, 400)

    await page.goto('/confirmar-correo?token=caducado')

    await expect(page.getByRole('heading', { name: 'Este enlace ya no sirve' })).toBeVisible()
    await expect(page.getByRole('link', { name: 'Iniciar sesión para pedir otro' })).toBeVisible()
})
