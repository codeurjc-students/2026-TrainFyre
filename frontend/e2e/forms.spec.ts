import { expect, test } from '@playwright/test'

test('el formulario de registro dice en línea qué falta, en español y sin burbuja del navegador', async ({ page }) => {
    await page.goto('/registro')

    await page.getByRole('button', { name: 'Crear cuenta' }).click()

    await expect(page.getByRole('alert').first()).toHaveText('Rellena este campo.')
    await expect(page.getByLabel('Usuario')).toBeFocused()
    await expect(page.getByLabel('Usuario')).toHaveAttribute('aria-invalid', 'true')
})

test('avisa de cuántos caracteres faltan al salir de una contraseña corta y deja verla', async ({ page }) => {
    await page.goto('/registro')

    const password = page.getByLabel('Contraseña', { exact: true })
    await password.fill('corta')
    await password.blur()

    await expect(page.getByText('Escribe al menos 12 caracteres (llevas 5).')).toBeVisible()
    await expect(password).toHaveAttribute('type', 'password')

    await page.getByRole('button', { name: 'Mostrar contraseña' }).first().click()

    await expect(password).toHaveAttribute('type', 'text')
    await expect(password).toHaveValue('corta')
})

test.describe('en el móvil', () => {
    test.use({ viewport: { width: 390, height: 844 }, hasTouch: true })

    test('el campo de contraseña y su botón caben sin desbordar y miden 44 px', async ({ page }) => {
        await page.goto('/acceso')

        const toggle = page.getByRole('button', { name: 'Mostrar contraseña' })
        const box = await toggle.boundingBox()

        expect(box?.height).toBeGreaterThanOrEqual(44)
        expect(await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)).toBe(0)
    })
})
