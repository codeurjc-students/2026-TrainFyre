import { expect, test, type Page } from '@playwright/test'

const API = 'https://localhost:443/api/v2'
const CORS = { 'Access-Control-Allow-Origin': 'http://localhost:4173' }
const reply = (body: unknown) => ({ status: 200, contentType: 'application/json', headers: CORS, body: JSON.stringify(body) })

// Two networks with the same external identifier: what tells them apart is their provider.
const networks = [['1', 'metro-madrid', 'Metro de Madrid', 'L6'], ['2', 'emt-madrid', 'EMT Madrid', '27']].map(([n, provider, name, code]) => ({
    map: {
        id: `22222222-2222-4222-8222-22222222220${n}`, provider, externalId: 'madrid', name, timezone: 'Europe/Madrid', country: 'ES', website: null,
        lastUpdatedAt: '2026-10-02T00:00:00Z', bounds: null,
        lines: [{ id: Number(n), externalId: code, shortName: code, longName: `Línea ${code}`, type: 'BUS', color: '0070BA', textColor: 'FFFFFF' }],
    },
    incidence: {
        id: `00000000-0000-4000-8000-00000000000${n}`,
        affectedNetwork: { provider, mapExternalId: 'madrid', lineExternalIds: [code] },
        occurrence: { timestamp: new Date(Date.now() - 30 * 60_000).toISOString(), duration: 'PT2H' },
        description: { name: `Aviso de ${name}`, summary: 'Resumen' },
        classification: { severity: 'MODERATE', cause: 'OTHER' },
    },
}))

/** An API that filters as the real one, and notes what is asked for. */
async function serve(page: Page) {
    const asked: string[] = []

    await page.route(`${API}/maps**`, route => route.fulfill(reply({ content: networks.map(({ map: { lines: _lines, ...summary } }) => summary), page: 0, hasNext: false })))
    await page.route(`${API}/maps/**`, route => {
        const path = new URL(route.request().url()).pathname
        const found = networks.find(({ map }) => path.endsWith(map.id) || path.endsWith(`/${map.provider}/madrid`))

        return route.fulfill(reply(found!.map))
    })
    await page.route(`${API}/incidences**`, route => {
        const { searchParams } = new URL(route.request().url())
        const provider = searchParams.get('provider')
        const content = networks.filter(({ map }) => !provider || map.provider === provider).map(({ incidence }) => incidence)

        asked.push([provider, searchParams.get('mapExternalId'), searchParams.get('current')].join('/'))

        return route.fulfill(reply({ content, page: 0, size: 100, totalElements: content.length }))
    })
    await page.route(`${API}/incidences/*`, route => {
        const { pathname } = new URL(route.request().url())

        asked.push(pathname.split('/').at(-1)!)

        return route.fulfill(reply(networks.find(({ incidence }) => pathname.endsWith(incidence.id))!.incidence))
    })

    return asked
}

test('the home page asks only for the current incidences of the map on screen', async ({ page }) => {
    const asked = await serve(page)

    await page.goto('/')
    await expect(page.getByRole('article', { name: /Aviso de Metro de Madrid/ })).toBeVisible()
    expect(new Set(asked)).toEqual(new Set(['metro-madrid/madrid/true']))

    await page.getByRole('combobox', { name: 'Mapa' }).fill('EMT')
    await page.getByRole('option', { name: /EMT Madrid/ }).click()

    await expect(page.getByRole('article', { name: /Aviso de EMT Madrid/ })).toBeVisible()
    await expect(page.getByRole('article', { name: /Aviso de Metro de Madrid/ })).toHaveCount(0)
    expect(asked.at(-1)).toBe('emt-madrid/madrid/true')
})

test('filtering by a map does not mix the ones that share its identifier, and an incidence is read on its own', async ({ page }) => {
    const asked = await serve(page)

    await page.goto('/incidencias')
    await expect(page.getByRole('link', { name: /^Aviso de/ })).toHaveCount(2)

    await page.getByText('Filtros', { exact: true }).click()
    await page.getByRole('combobox', { name: 'Mapa' }).fill('EMT')
    await page.getByRole('option', { name: /EMT Madrid/ }).click()

    await expect(page.getByRole('link', { name: 'Aviso de EMT Madrid' })).toBeVisible()
    await expect(page.getByRole('link', { name: 'Aviso de Metro de Madrid' })).toHaveCount(0)
    await expect(page.getByText('Solo se muestran las incidencias de EMT Madrid.')).toBeVisible()
    await expect(page).toHaveURL(/proveedor=emt-madrid&mapa=madrid/)

    // A shared link opens the same, and the detail asks only for that incidence.
    await page.reload()
    await expect(page.getByRole('link', { name: /^Aviso de/ })).toHaveCount(1)

    asked.length = 0
    await page.goto(`/incidencias/${networks[1].incidence.id}`)
    await expect(page.getByRole('heading', { name: 'Aviso de EMT Madrid' })).toBeVisible()
    expect(new Set(asked)).toEqual(new Set([networks[1].incidence.id]))
})
