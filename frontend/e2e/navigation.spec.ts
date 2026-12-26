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

test('on coming back from an incidence, the list keeps its filters and its position', async ({ page }) => {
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

    await page.getByRole('button', { name: '← Volver' }).click()
    await expect(page).toHaveURL(/\?gravedad=MODERATE$/)

    // It comes back with the filters in view, and says how many there are.
    await expect(page.getByLabel('Gravedad')).toHaveValue('MODERATE')
    await expect(page.getByLabel('Gravedad')).toBeVisible()
    await expect(page.getByText('· 1 activo')).toBeVisible()
    // It comes back to the same area: the row that was opened is in view (the browser may adjust a few pixels if what
    // is above finishes loading later).
    await expect(last).toBeInViewport()
    expect(await page.evaluate(() => globalThis.scrollY)).toBeGreaterThan(left / 2)
})

test('without the browser highlight, the controls without their own button respond when pressed', async ({ page }) => {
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

test('a disclosure grows to its height instead of appearing all at once', async ({ page }) => {
    const { closed, heights } = await openFilters(page)
    const open = heights.at(-1)!

    expect(open).toBeGreaterThan(closed + 100)
    // Hay fotogramas a medio camino.
    expect(heights.some(height => height > closed + 10 && height < open - 10)).toBe(true)
})

test.describe('with reduced motion', () => {
    test.use({ reducedMotion: 'reduce' })

    test('the disclosure opens at once', async ({ page }) => {
        const { closed, heights } = await openFilters(page)
        const open = heights.at(-1)!

        expect(heights.filter(height => height > closed + 10 && height < open - 10)).toEqual([])
    })
})

/** The boxes of the sections of the menu and the one of the header. */
async function menu(page: import('@playwright/test').Page) {
    const links = await page.getByRole('navigation', { name: 'Navegación principal' }).getByRole('link').all()
    const boxes = await Promise.all(links.map(link => link.boundingBox()))

    return { sections: boxes.map(box => box!), header: (await page.getByRole('banner').boundingBox())! }
}

const overflow = (page: import('@playwright/test').Page) => page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)

test('on a small phone on its side there is a single bar, with the sections in it', async ({ page }) => {
    await page.route(`${API}/incidences?**`, route => route.fulfill(reply({ content: [], page: 0, size: 100, totalElements: 0 })))
    await page.setViewportSize({ width: 667, height: 375 })
    await page.goto('/incidencias')

    const { sections, header } = await menu(page)

    for (const section of sections) expect(section.y + section.height).toBeLessThanOrEqual(header.y + header.height)
    expect(header.height).toBeLessThan(80)
    expect(await overflow(page)).toBe(0)
})

test('with the text twice as big nothing leaves the screen and the sections do not overlap', async ({ page }) => {
    await page.route(`${API}/incidences?**`, route => route.fulfill(reply({ content: [], page: 0, size: 100, totalElements: 0 })))
    await page.setViewportSize({ width: 390, height: 844 })
    await page.goto('/incidencias')
    await page.evaluate(() => { document.documentElement.style.fontSize = '200%' })

    const { sections } = await menu(page)
    const texts = await page.getByRole('navigation', { name: 'Navegación principal' }).getByRole('link').locator('span')
        .evaluateAll(spans => spans.map(span => ({ needs: span.scrollWidth, has: span.parentElement!.clientWidth })))

    expect(await overflow(page)).toBe(0)
    sections.slice(1).forEach((section, index) => expect(section.x).toBeGreaterThanOrEqual(sections[index].x + sections[index].width - 1))
    for (const { needs, has } of texts) expect(needs).toBeLessThanOrEqual(has)
})

test('the links of the footer are as tall as a finger needs', async ({ page }) => {
    await page.route(`${API}/incidences?**`, route => route.fulfill(reply({ content: [], page: 0, size: 100, totalElements: 0 })))
    await page.goto('/incidencias')

    for (const link of await page.getByRole('contentinfo').getByRole('listitem').getByRole('link').all()) {
        expect((await link.boundingBox())!.height).toBeGreaterThanOrEqual(44)
    }
})
