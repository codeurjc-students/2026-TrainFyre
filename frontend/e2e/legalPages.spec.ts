import { expect, test } from '@playwright/test'

test.use({ viewport: { width: 320, height: 640 }, hasTouch: true })

for (const [name, path] of [['Privacidad', '/privacidad'], ['Aviso legal', '/aviso-legal']] as const) {
    test(`«${name}» is reached from the footer, opens at its beginning and fits in a small phone`, async ({ page }) => {
        await page.route('https://localhost:443/api/**', route => route.fulfill({ status: 404, body: '{}' }))
        await page.goto('/acceso')

        await page.getByRole('contentinfo').getByRole('link', { name }).click()

        await expect(page).toHaveURL(path)
        await expect(page).toHaveTitle(`${name} · TrainFyre`)
        await expect(page.getByRole('heading', { level: 1, name })).toBeInViewport()
        expect(await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)).toBe(0)
    })
}
