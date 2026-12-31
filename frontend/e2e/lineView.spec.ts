import { expect, test } from '@playwright/test'

import { openHome } from './homeApi'

const LINE = '/?proveedor=seed&mapa=1&linea=106'

test('a line opens in the panel, with its stops, and the browser goes back to the list', async ({ page }) => {
    await openHome(page, { lines: 3 })
    await page.getByRole('link', { name: 'Ver la línea L6' }).last().click()

    await expect(page.getByRole('heading', { name: 'Línea L6: Norte - Sur' })).toBeFocused()
    await expect(page.getByRole('heading', { name: 'Hacia Sur' })).toBeVisible()
    await expect(page.getByRole('list', { name: 'Paradas. Hacia Sur' }).getByRole('button')).toHaveCount(5)

    await page.getByRole('button', { name: 'Cambiar sentido' }).click()
    await expect(page.getByRole('heading', { name: 'Hacia Norte' })).toBeVisible()

    await page.goBack()
    await expect(page.getByRole('heading', { name: 'Incidencias vigentes (1)' })).toBeVisible()
})

test('a stop pressed on the map is marked in the list', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 })
    await openHome(page, { lines: 3, path: LINE })

    const name = page.getByRole('region', { name: /^Mapa de Metro/ }).getByText('Sur', { exact: true })
    const row = page.getByRole('list', { name: /^Paradas\./ }).getByRole('button', { name: /^Sur/ })

    // The names move while the map is being framed on the line: it tries again until the map is still.
    await expect(async () => {
        const { x, y, width, height } = (await name.boundingBox({ timeout: 1000 }))!

        // Each name hangs 16 px from its stop, on one of its sides.
        for (const side of [x - 16, x + width + 16]) {
            if (await row.getAttribute('aria-pressed') === 'false') await page.mouse.click(side, y + height / 2)
        }

        await expect(row).toHaveAttribute('aria-pressed', 'true', { timeout: 500 })
    }).toPass({ timeout: 20_000 })
})

/** A train that goes south and is about to arrive at the station in the middle. */
const TRAIN = {
    tripExternalId: 't1', stopExternalIds: ['p0', 'p1', 'p2', 'p3', 'p4'], currentStop: 2, status: 'ARRIVING',
    latitude: 40.445, longitude: -3.7, platform: '2', delaySeconds: 250, seenAt: new Date().toISOString(),
}

test('a train that is running is in the row of its stop, and on the map it leads to it', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 })
    await openHome(page, { lines: 1, path: LINE, trains: [TRAIN] })

    const row = page.getByRole('list', { name: /^Paradas\./ }).getByRole('button', { name: /4 min de retraso · Llegando por la vía 2/ })

    await expect(page.getByText('1 tren en marcha en este sentido.')).toBeVisible()
    await expect(row).toContainText('Universidad Pontificia de Comillas')

    // Unlike the list, the map only draws it: it has no name for the readers.
    const sign = page.locator('.maplibregl-marker:has(svg):not(:has(button))')

    // The map takes a while to start in a busy machine without a graphics card.
    await expect(sign).toHaveCount(1, { timeout: 20_000 })
    // It moves while the map is being framed on the line.
    await expect(async () => {
        await sign.click({ timeout: 1000 })
        await expect(row).toHaveAttribute('aria-pressed', 'true', { timeout: 500 })
    }).toPass({ timeout: 20_000 })

    await page.getByRole('button', { name: 'Cambiar sentido' }).click()
    await expect(page.getByText(/en marcha/)).toHaveCount(0)
})

/** The next departures of a stop, so many minutes from now. */
const leaving = (minutes: number, changes: object = {}) => {
    const at = new Date(Date.now() + minutes * 60_000 + 30_000).toISOString()

    return { tripExternalId: `t${minutes}`, stopExternalIds: ['p0', 'p1', 'p2', 'p3', 'p4'], stop: 2, plannedAt: at, expectedAt: at, status: 'SCHEDULED', ...changes }
}

test.describe('on a phone', () => {
    test.use({ viewport: { width: 320, height: 640 }, hasTouch: true, isMobile: true })

    test('a stop says what leaves next, also after following a transfer, and nothing overflows', async ({ page }) => {
        const departures = [leaving(3, { status: 'EXPECTED' }), leaving(9, { status: 'CANCELLED' }), leaving(90, { stopExternalIds: ['p0', 'p1', 'p2', 'p3'] })]
        await openHome(page, { lines: 2, path: LINE, departures })

        const next = page.getByRole('list', { name: /^Próximas salidas/ }).getByRole('listitem')

        await page.getByRole('list', { name: /^Paradas\./ }).getByRole('button', { name: /^Universidad Pontificia/ }).click()
        await expect(next).toHaveText([/3 min En hora$/, /Cancelado$/, /Según horario a Río$/])

        await page.getByRole('link', { name: /^Línea L7/ }).click()
        await expect(page.getByRole('heading', { level: 2, name: /^Línea L7/ })).toBeFocused()
        await expect(next.first()).toBeInViewport()
        expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
    })

    test('a line opens at its top, with the map folded between its state and its stops, and nothing overflows', async ({ page }) => {
        await openHome(page, { lines: 40 })
        await page.getByText('39 líneas sin incidencias').tap()
        await page.getByRole('link', { name: 'Ver la línea L30' }).tap()

        const heading = page.getByRole('heading', { name: 'Línea L30: Norte - Sur' })
        const fold = page.getByText('Mapa de la línea')
        const stops = page.getByRole('list', { name: 'Paradas. Hacia Sur' })

        await expect(heading).toBeInViewport()
        await expect(stops).toBeVisible()
        expect(await page.evaluate(() => scrollY)).toBe(0)
        await expect(page.getByLabel(/^Mapa interactivo/)).toHaveCount(0)

        const [title, map, list] = await Promise.all([heading, fold, stops].map(async place => (await place.boundingBox())!.y))

        expect(title).toBeLessThan(map)
        expect(map).toBeLessThan(list)
        expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)

        // Going back returns to the same row of the list.
        await page.goBack()
        await expect(page.getByRole('link', { name: 'Ver la línea L30' })).toBeInViewport()
    })
})
