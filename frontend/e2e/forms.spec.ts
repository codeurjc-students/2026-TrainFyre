import { expect, test } from '@playwright/test'

test('the sign-up form says inline what is missing, in Spanish and without the browser bubble', async ({ page }) => {
    await page.goto('/registro')

    await page.getByRole('button', { name: 'Crear cuenta' }).click()

    await expect(page.getByRole('alert').first()).toHaveText('Rellena este campo.')
    await expect(page.getByLabel('Correo electrónico')).toBeFocused()
    await expect(page.getByLabel('Correo electrónico')).toHaveAttribute('aria-invalid', 'true')
})

test('says how many characters are missing on leaving a short password and lets it be seen', async ({ page }) => {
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

test.describe('on phones', () => {
    test.use({ viewport: { width: 390, height: 844 }, hasTouch: true })

    test('the password field and its button fit without overflowing and measure 44 px', async ({ page }) => {
        await page.goto('/acceso')

        const toggle = page.getByRole('button', { name: 'Mostrar contraseña' })
        const box = await toggle.boundingBox()

        expect(box?.height).toBeGreaterThanOrEqual(44)
        expect(await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)).toBe(0)
    })
})

test('the sign-up password has a bar that fills and changes state on reaching the minimum', async ({ page }) => {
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

test('sign-in has no bar: no password is chosen there', async ({ page }) => {
    await page.goto('/acceso')

    await expect(page.getByRole('progressbar')).toHaveCount(0)
})

test('between two navigation links there is no dead gap: the pointer always lands on one', async ({ page }) => {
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
