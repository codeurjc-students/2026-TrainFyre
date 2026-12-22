import { expect, test } from '@playwright/test'

const API = 'https://localhost:443/api/v2'
const HEADERS = { 'Access-Control-Allow-Origin': 'http://localhost:4173' }

const incidences = Array.from({ length: 10 }, (_, index) => ({
    id: `00000000-0000-4000-8000-${String(index + 1).padStart(12, '0')}`,
    affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['101'] },
    occurrence: { timestamp: new Date(Date.now() - (index + 1) * 60_000).toISOString(), duration: 'PT4H' },
    description: { name: `Retrasos ${index + 1}`, summary: 'Retrasos de 10 minutos.' },
    classification: { severity: 'MODERATE', cause: 'TECHNICAL_PROBLEM' },
}))

const reply = (body: unknown) => ({ status: 200, contentType: 'application/json', headers: HEADERS, body: JSON.stringify(body) })

test.use({ viewport: { width: 375, height: 667 } })

test('al volver de una incidencia, el listado sigue con sus filtros y en el mismo punto', async ({ page }) => {
    await page.route(`${API}/incidences?**`, route => route.fulfill(
        reply({ content: incidences, page: 0, size: 100, totalElements: incidences.length }),
    ))
    await page.route(`${API}/incidences/*`, route => {
        const id = new URL(route.request().url()).pathname.split('/').at(-1)

        return route.fulfill(reply(incidences.find(item => item.id === id)))
    })
    await page.route(`${API}/maps/**`, route => route.fulfill({ status: 404, headers: HEADERS, body: '{}' }))

    await page.goto('/incidencias')
    // On phones the filters are folded.
    await page.getByText('Filtros', { exact: true }).click()
    await page.getByLabel('Gravedad').selectOption('MODERATE')
    await expect(page).toHaveURL(/\?gravedad=MODERATE$/)

    const last = page.getByRole('link', { name: 'Retrasos 10' })

    await last.scrollIntoViewIfNeeded()
    const left = await page.evaluate(() => globalThis.scrollY)

    expect(left).toBeGreaterThan(300)

    await last.click()
    await expect(page.getByRole('heading', { name: 'Retrasos 10', level: 1 })).toBeVisible()
    // A new page starts at the top.
    await expect.poll(() => page.evaluate(() => globalThis.scrollY)).toBe(0)

    await page.goBack()

    // It comes back with the filters in view, and says how many there are.
    await expect(page.getByLabel('Gravedad')).toHaveValue('MODERATE')
    await expect(page.getByLabel('Gravedad')).toBeVisible()
    await expect(page.getByText('· 1 activo')).toBeVisible()
    // It comes back to the same area: the row that was opened is in view (the browser may adjust a few pixels if what
    // is above finishes loading later).
    await expect(last).toBeInViewport()
    expect(await page.evaluate(() => globalThis.scrollY)).toBeGreaterThan(left / 2)
})

test('sin el resaltado del navegador, los controles sin botón propio responden al pulsarlos', async ({ page }) => {
    await page.route(`${API}/incidences?**`, route => route.fulfill(reply({ content: [], page: 0, size: 100, totalElements: 0 })))
    await page.goto('/incidencias')

    const summary = page.getByText('Filtros', { exact: true }).locator('xpath=ancestor::summary')
    const background = () => summary.evaluate(element => getComputedStyle(element).backgroundColor)
    const resting = await background()
    const box = (await summary.boundingBox())!

    await page.mouse.move(box.x + box.width / 2, box.y + box.height / 2)
    await page.mouse.down()
    expect(await background()).not.toBe(resting)
    await page.mouse.up()
    expect(await background()).toBe(resting)
})

/** Opens «Filtros» and records the height of the disclosure in each frame until it stops changing. */
async function openFilters(page: import('@playwright/test').Page) {
    await page.route(`${API}/incidences?**`, route => route.fulfill(reply({ content: [], page: 0, size: 100, totalElements: 0 })))
    await page.goto('/incidencias')

    const details = page.locator('details', { has: page.getByText('Filtros', { exact: true }) })
    const closed = (await details.boundingBox())!.height
    const heights = details.evaluate(element => new Promise<number[]>(resolve => {
        const seen: number[] = []
        const sample = () => {
            seen.push(element.getBoundingClientRect().height)
            if (seen.length > 40) resolve(seen)
            else requestAnimationFrame(sample)
        }

        requestAnimationFrame(sample)
    }))

    await page.getByText('Filtros', { exact: true }).click()

    return { closed, heights: await heights }
}

test('un desplegable crece hasta su altura en lugar de aparecer de golpe', async ({ page }) => {
    const { closed, heights } = await openFilters(page)
    const open = heights.at(-1)!

    expect(open).toBeGreaterThan(closed + 100)
    // Hay fotogramas a medio camino.
    expect(heights.some(height => height > closed + 10 && height < open - 10)).toBe(true)
})

test.describe('con movimiento reducido', () => {
    test.use({ reducedMotion: 'reduce' })

    test('el desplegable se abre de golpe', async ({ page }) => {
        const { closed, heights } = await openFilters(page)
        const open = heights.at(-1)!

        expect(heights.filter(height => height > closed + 10 && height < open - 10)).toEqual([])
    })
})
