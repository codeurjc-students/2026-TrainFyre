import { expect, test } from '@playwright/test'

test('el formulario de registro dice en línea qué falta, en español y sin burbuja del navegador', async ({ page }) => {
    await page.goto('/registro')

    await page.getByRole('button', { name: 'Crear cuenta' }).click()

    await expect(page.getByRole('alert').first()).toHaveText('Rellena este campo.')
    await expect(page.getByLabel('Correo electrónico')).toBeFocused()
    await expect(page.getByLabel('Correo electrónico')).toHaveAttribute('aria-invalid', 'true')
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

test('la contraseña del registro tiene una barra que se llena y cambia de estado al cumplir el mínimo', async ({ page }) => {
    await page.goto('/registro')

    const password = page.getByLabel('Contraseña', { exact: true })
    const bar = page.getByRole('progressbar', { name: 'Longitud de contraseña' })

    await expect(bar).toHaveAttribute('value', '0')

    await password.fill('trenes')
    await expect(bar).toHaveAttribute('value', '6')
    await expect(page.getByText('6 de 12 caracteres como mínimo.')).toBeVisible()

    await password.fill('trenes-puntuales-2026')
    await expect(bar).toHaveAttribute('value', '12')
    await expect(page.getByText('Ya cumple el mínimo de 12 caracteres.')).toBeVisible()
})

test('el inicio de sesión no lleva barra: ahí no se elige contraseña', async ({ page }) => {
    await page.goto('/acceso')

    await expect(page.getByRole('progressbar')).toHaveCount(0)
})

test('entre dos enlaces de la navegación no hay hueco muerto: el puntero siempre cae en uno', async ({ page }) => {
    await page.setViewportSize({ width: 1280, height: 800 })
    await page.goto('/acceso')

    await expect(page.getByRole('navigation', { name: /principal/i })).toBeVisible()

    // Everything is measured at once, with the fonts already loaded: between two measurements the header could move.
    const { gap, hit } = await page.evaluate(async () => {
        await document.fonts.ready
        const [first, second] = [...document.querySelectorAll('nav[aria-label="Navegación principal"] a')].map(link => link.getBoundingClientRect())
        const x = (first.right + second.left) / 2

        return { gap: second.left - first.right, hit: document.elementFromPoint(x, first.top + first.height / 2)?.closest('a')?.textContent }
    })

    // Right between the two links, where there used to be a 4 px gap, the pointer lands on a link.
    expect(hit).toBeTruthy()
    expect(gap).toBeLessThan(1)
})
