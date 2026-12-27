import { expect, test, type Page } from '@playwright/test'

const API = 'https://localhost:443/api/v2'
const HEADERS = { 'Access-Control-Allow-Origin': 'http://localhost:4173' }
const reply = (body: unknown) => ({ status: 200, contentType: 'application/json', headers: HEADERS, body: JSON.stringify(body) })

const map = {
    id: '22222222-2222-4222-8222-222222222201', provider: 'emt-madrid', externalId: 'madrid', name: 'EMT Madrid', timezone: 'Europe/Madrid', country: 'ES',
    website: null, lastUpdatedAt: '2026-10-02T00:00:00Z', bounds: null,
    lines: ['320', '32'].map((code, index) => ({ id: index + 1, externalId: `id-${code}`, shortName: code, longName: `Línea ${code}`, type: 'BUS', color: '0070BA', textColor: 'FFFFFF' })),
}
const incidences = Array.from({ length: 25 }, (_, index) => ({
    id: `00000000-0000-4000-8000-${String(index + 1).padStart(12, '0')}`,
    affectedNetwork: { provider: 'emt-madrid', mapExternalId: 'madrid', lineExternalIds: [index === 24 ? 'id-32' : 'id-320'] },
    occurrence: { timestamp: new Date(Date.now() - (index + 1) * 60_000).toISOString(), duration: 'PT4H' },
    description: { name: `Aviso ${index + 1}`, summary: index === 20 ? 'Avería de un autobús.' : 'Desvío por obras.' },
    classification: { severity: 'MODERATE', cause: 'OTHER' },
}))

test.use({ viewport: { width: 375, height: 667 } })

async function openList(page: Page) {
    await page.route(`${API}/incidences?**`, route => route.fulfill(reply({ content: incidences, page: 0, size: 100, totalElements: incidences.length })))
    await page.route(`${API}/incidences/*`, route => route.fulfill(reply(incidences.find(({ id }) => route.request().url().endsWith(id)))))
    await page.route(`${API}/maps?**`, route => route.fulfill(reply({ content: [map], page: 0, hasNext: false })))
    await page.route(`${API}/maps/**`, route => route.fulfill(reply(map)))
    await page.goto('/incidencias')
}

const rows = (page: Page) => page.getByRole('link', { name: /^Aviso \d/ })

test('«Más resultados» adds ten more, and coming back from one of them returns to it without having scrolled', async ({ page }) => {
    await openList(page)
    await expect(rows(page)).toHaveCount(10)

    await page.getByRole('button', { name: 'Más resultados' }).click()
    await expect(rows(page)).toHaveCount(20)

    const eleventh = page.getByRole('link', { name: 'Aviso 11' })

    await expect(eleventh).toBeFocused()
    await expect(eleventh).toBeInViewport()

    await page.keyboard.press('Enter')
    await expect(page.getByRole('heading', { name: 'Aviso 11', level: 1 })).toBeVisible()

    await page.goBack()
    await expect(rows(page)).toHaveCount(20)
    await expect(eleventh).toBeInViewport()
})

test('the search ignores accents, finds a line by its code and does not rewrite the address with each letter', async ({ page }) => {
    await page.addInitScript(() => {
        const replace = history.replaceState.bind(history)
        const counter = globalThis as unknown as { writes: number }

        counter.writes = 0
        history.replaceState = (...args) => { counter.writes++; replace(...args) }
    })
    await openList(page)
    await page.getByText('Filtros', { exact: true }).click()

    const search = page.getByRole('searchbox', { name: 'Buscar' })
    const before = await page.evaluate(() => (globalThis as unknown as { writes: number }).writes)

    await search.pressSequentially('averia de un autobus')
    await expect(rows(page)).toHaveText(['Aviso 21'])
    await expect(page).toHaveURL(/texto=averia\+de\+un\+autobus$/)
    expect(await page.evaluate(() => (globalThis as unknown as { writes: number }).writes) - before).toBeLessThan(5)

    // The whole code: the 32 does not bring the ones of the 320.
    await search.fill('32')
    await expect(rows(page)).toHaveText(['Aviso 25'])
})
