import { expect, test } from '@playwright/test'

import { openHome } from './homeApi'

import type { Page } from '@playwright/test'

const OTHER_WEB = 'http://periodico.example/'
const BOX = 'http://localhost:4173/insertar/estado?proveedor=seed&mapa=1&linea=106'

// The browser does not let a page of the internet show one of this computer, where the tests run; on the server both are of the internet.
test.use({ launchOptions: { args: ['--disable-features=LocalNetworkAccessChecks'] } })

/** A page of another site that shows `address` in a column of this width. */
async function openOtherWeb(page: Page, address: string, width: number) {
    await openHome(page, { lines: 3 })
    await page.route(OTHER_WEB, route => route.fulfill({
        contentType: 'text/html',
        body: `<!doctype html><body style="margin:0;width:${width}px"><iframe src="${address}" title="caja" width="100%" height="370" style="border:0"></iframe>`,
    }))
    await page.goto(OTHER_WEB)
}

test('another web shows the state of a line, and what is pressed opens TrainFyre apart', async ({ page }) => {
    await openOtherWeb(page, BOX, 440)

    const box = page.frameLocator('iframe')

    await expect(box.getByRole('link', { name: /Moderada\. Retrasos en la línea 6/ })).toBeVisible()

    const opened = page.waitForEvent('popup')

    await box.getByRole('link', { name: /^Ver en TrainFyre/ }).click()
    await expect(await opened).toHaveURL('http://localhost:4173/?proveedor=seed&mapa=1&linea=106')
    await expect(page).toHaveURL(OTHER_WEB)
})

test('another web cannot show the pages that have a session', async ({ page }) => {
    await openOtherWeb(page, 'http://localhost:4173/acceso', 440)

    await expect(page.frameLocator('iframe').getByRole('heading')).toHaveCount(0)
})

for (const width of [280, 440]) {
    test(`the box fits in a column of ${width} px without scrolling`, async ({ page }) => {
        await openOtherWeb(page, BOX, width)

        const box = page.frameLocator('iframe')

        await expect(box.getByRole('link', { name: /^Ver en TrainFyre/ })).toBeVisible()
        expect(await box.locator('html').evaluate(html => [html.scrollWidth - html.clientWidth, html.scrollHeight - html.clientHeight])).toEqual([0, 0])
    })
}

test('the web fixes the theme of the box, whatever the one of the reader is', async ({ page }) => {
    await page.emulateMedia({ colorScheme: 'light' })
    await openOtherWeb(page, `${BOX}&tema=oscuro`, 440)

    const body = page.frameLocator('iframe').locator('main')

    await expect(body).toBeVisible()
    expect(await body.evaluate(element => getComputedStyle(element).backgroundColor)).toBe('rgb(18, 34, 48)')
})

test('the guide is in the footer and its box is the real one', async ({ page }) => {
    await openHome(page, { lines: 3 })
    await page.getByRole('contentinfo').getByRole('link', { name: 'Pon TrainFyre en tu web' }).click()

    await expect(page.getByRole('heading', { level: 1, name: 'Pon TrainFyre en tu web' })).toBeVisible()
    await expect(page.frameLocator('iframe').getByText('Retrasos en la línea 6')).toBeVisible()
})
