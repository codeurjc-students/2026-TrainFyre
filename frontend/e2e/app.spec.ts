import {
    expect,
    test,
} from '@playwright/test'

const USER_ID = '00000000-0000-4000-8000-000000000001'
const INCIDENCE_ID = '00000000-0000-4000-8000-000000000002'

const API_ORIGIN = 'https://localhost:443'
const API_PATH = '/api/v2'
const APP_ORIGIN = 'http://localhost:4173'
const INCIDENCE_NAME = 'Trabajos en la vía'
const HEADING_LOGIN = 'Inicia sesión'

const CORS_HEADERS = {
    'Access-Control-Allow-Origin': APP_ORIGIN,
}

test('a visitor browses incidences and does not see administration', async ({ page }) => {
    await page.route(`${API_ORIGIN}${API_PATH}/**`, route => route.fulfill({
        status: 200,
        contentType: 'application/json',
        headers: CORS_HEADERS,
        body: JSON.stringify({
            content: [
                {
                    id: INCIDENCE_ID,
                    affectedNetwork: {
                        provider: 'renfe',
                        mapExternalId: 'map-1',
                        lineExternalIds: ['C4'],
                    },
                    occurrence: {
                        timestamp: '2026-11-03T12:00:00Z',
                        duration: 'PT15M',
                    },
                    description: {
                        name: INCIDENCE_NAME,
                        summary: 'Mantenimiento programado.',
                    },
                    classification: {
                        severity: 'LOW',
                        cause: 'MAINTENANCE',
                    },
                },
            ],
            page: 0,
            size: 100,
            totalElements: 1,
        }),
    }))

    await page.goto('/incidencias')

    // By default only the current ones are listed; this incidence is already over.
    await expect(
        page.getByRole('heading', { name: 'Incidencias vigentes' }),
    ).toBeVisible()

    await page.getByRole('button', { name: 'Ver el historial' }).click()

    await expect(
        page.getByRole('link', { name: INCIDENCE_NAME }),
    ).toBeVisible()

    await expect(
        page.getByRole('link', { name: 'Administración' }),
    ).toHaveCount(0)

    await page.getByRole('link', { name: INCIDENCE_NAME }).click()

    await expect(
        page.getByRole('heading', { name: 'Qué está ocurriendo' }),
    ).toBeVisible()
})

test('signing up signs in and keeps the session on reload', async ({ page }) => {
    const calls: string[] = []

    const payload = Buffer.from(JSON.stringify({
        sub: USER_ID,
        roles: ['USER'],
        exp: Math.floor(Date.now() / 1000) + 900,
    })).toString('base64url')

    const jwt = `header.${payload}.signature`

    await page.route(`${API_ORIGIN}${API_PATH}/**`, async route => {
        const request = route.request()
        const path = new URL(request.url()).pathname

        if (request.method() === 'OPTIONS') {
            await route.fulfill({
                status: 204,
                headers: {
                    ...CORS_HEADERS,
                    'Access-Control-Allow-Methods': 'GET, POST, PUT, DELETE, OPTIONS',
                    'Access-Control-Allow-Headers': 'Authorization, Content-Type',
                },
            })

            return
        }

        calls.push(`${request.method()} ${path}`)

        let body: unknown
        let status = 200

        if (
            path === `${API_PATH}/users` &&
            request.method() === 'POST'
        ) {
            body = { id: USER_ID }
            status = 201
        } else if (path === `${API_PATH}/auth/login`) {
            body = {
                accessToken: jwt,
                tokenType: 'Bearer',
                expiresIn: 900,
            }
        } else if (path === `${API_PATH}/users/me`) {
            body = {
                email: 'pablo@trainfyre.test',
                roles: ['USER'],
                alertSubscriptions: [],
            }
        } else {
            status = 404
            body = {}
        }

        await route.fulfill({
            status,
            contentType: 'application/json',
            headers: CORS_HEADERS,
            body: JSON.stringify(body),
        })
    })

    await page.goto('/registro')

    // Selected by name so that the help texts inside the labels do not alter the selectors.
    await page.locator('input[name="email"]').fill('pablo@trainfyre.test')

    await page.locator('input[name="password"]').fill(
        'contraseña-segura',
    )

    await page.locator('input[name="confirmation"]').fill(
        'contraseña-segura',
    )

    await page.getByRole('button', {
        name: 'Crear cuenta y entrar',
    }).click()

    await expect(
        page.getByRole('heading', {
            name: 'Mi cuenta',
            exact: true,
        }),
    ).toBeVisible()

    expect(calls).toContain(`POST ${API_PATH}/users`)
    expect(calls).toContain(`POST ${API_PATH}/auth/login`)

    expect(
        calls.indexOf(`POST ${API_PATH}/users`),
    ).toBeLessThan(
        calls.indexOf(`POST ${API_PATH}/auth/login`),
    )

    const stored = await page.evaluate(() => ({
        local: localStorage.length,
        session: sessionStorage.length,
    }))

    expect(stored).toEqual({
        local: 0,
        session: 1,
    })

    await page.reload()

    await expect(page.getByRole('button', { name: 'Salir' })).toBeVisible()
})

test('the administration routes are not accessible without a session', async ({ page }) => {
    await page.goto('/admin/usuarios')

    await expect(
        page.getByRole('heading', {
            name: HEADING_LOGIN,
            exact: true,
        }),
    ).toBeVisible()

    await expect(
        page.getByRole('heading', {
            name: 'Crear usuario',
            exact: true,
        }),
    ).toHaveCount(0)
})

test('an administrator checks their account and publishes an incidence', async ({ page }) => {
    const calls: string[] = []
    const payload = Buffer.from(JSON.stringify({
        sub: USER_ID,
        roles: ['ADMIN'],
        exp: Math.floor(Date.now() / 1000) + 900,
    })).toString('base64url')
    const jwt = `header.${payload}.signature`

    await page.route(`${API_ORIGIN}${API_PATH}/**`, async route => {
        const request = route.request()
        const url = new URL(request.url())
        const path = url.pathname

        calls.push(`${request.method()} ${path}`)

        let body: unknown = {}
        let status = 200

        if (path === `${API_PATH}/auth/login`) {
            body = { accessToken: jwt, tokenType: 'Bearer', expiresIn: 900 }
        } else if (path === `${API_PATH}/users/me`) {
            body = { email: 'admin@trainfyre.test', roles: ['ADMIN'], alertSubscriptions: [] }
        } else if (path === `${API_PATH}/incidences` && request.method() === 'POST') {
            body = { id: INCIDENCE_ID }
            status = 201
        } else if (path === `${API_PATH}/incidences/${INCIDENCE_ID}`) {
            body = {
                id: INCIDENCE_ID,
                affectedNetwork: { provider: 'renfe', mapExternalId: 'map-1', lineExternalIds: ['C4'] },
                occurrence: { timestamp: '2026-11-03T12:00:00Z', duration: 'PT15M' },
                description: { name: INCIDENCE_NAME, summary: 'Mantenimiento programado.' },
                classification: { severity: 'LOW', cause: 'MAINTENANCE' },
            }
        } else {
            status = 404
        }

        await route.fulfill({
            status,
            contentType: 'application/json',
            headers: CORS_HEADERS,
            body: JSON.stringify(body),
        })
    })

    await page.goto('/acceso')
    await page.locator('input[name="email"]').fill('admin@trainfyre.test')
    await page.locator('input[name="password"]').fill('contraseña-segura')
    await page.getByRole('button', { name: 'Iniciar sesión' }).click()

    await expect(page.getByRole('heading', { name: 'Mi cuenta', exact: true })).toBeVisible()
    await expect(page.getByRole('link', { name: 'Administración' })).toBeVisible()

    await page.goto('/incidencias/nueva')
    await page.locator('input[name="name"]').fill(INCIDENCE_NAME)
    await page.locator('textarea[name="summary"]').fill('Mantenimiento programado.')
    await page.locator('input[name="provider"]').fill('renfe')
    await page.locator('input[name="mapExternalId"]').fill('map-1')
    await page.locator('input[name="lineExternalIds"]').fill('C4')
    await page.locator('select[name="cause"]').selectOption('MAINTENANCE')
    await page.getByRole('button', { name: 'Crear incidencia' }).click()

    await expect(page.getByRole('heading', { name: 'Qué está ocurriendo' })).toBeVisible()
    expect(calls).toContain(`POST ${API_PATH}/incidences`)

    // In the verdict, title, lines and actions share an axis (the mark hangs on the left) and «Editar» does not stretch
    // to the height of the hold hint.
    const title = await page.getByRole('heading', { level: 1 }).boundingBox()
    const line = await page.getByText('Línea C4').boundingBox()
    const edit = await page.getByRole('link', { name: 'Editar' }).boundingBox()
    const remove = await page.getByRole('button', { name: 'Eliminar' }).boundingBox()

    expect(Math.abs(line!.x - title!.x)).toBeLessThan(2)
    expect(Math.abs(edit!.x - title!.x)).toBeLessThan(2)
    expect(Math.abs(edit!.height - remove!.height)).toBeLessThan(6)
})

test('shows and recovers from an error loading incidences', async ({ page }) => {
    // Fails until a reload is requested: it does not depend on how many requests the app makes (in development, React
    // doubles them).
    let failing = true

    await page.route(`${API_ORIGIN}${API_PATH}/**`, async route => {
        const path = new URL(route.request().url()).pathname

        if (path !== `${API_PATH}/incidences`) {
            await route.fulfill({
                status: 404,
                headers: CORS_HEADERS,
                body: '{}',
            })
            return
        }

        if (failing) {
            await route.fulfill({
                status: 503,
                contentType: 'application/json',
                headers: CORS_HEADERS,
                body: '{}',
            })
            return
        }

        await route.fulfill({
            status: 200,
            contentType: 'application/json',
            headers: CORS_HEADERS,
            body: JSON.stringify({
                content: [],
                page: 0,
                size: 100,
                totalElements: 0,
            }),
        })
    })

    await page.goto('/incidencias')
    await expect(page.getByRole('button', { name: 'Volver a cargar' })).toBeVisible()
    failing = false
    await page.getByRole('button', { name: 'Volver a cargar' }).click()
    await expect(page.getByText('No hay incidencias para esta consulta')).toBeVisible()
})

test('the home page shows the status of the lines and the diagram of the network', async ({ page }) => {
    const now = Date.now()
    const map = {
        id: '22222222-2222-4222-8222-222222222201',
        provider: 'seed',
        externalId: '1',
        name: 'Metro',
        timezone: 'Europe/Madrid',
        country: 'ES',
        website: null,
        lastUpdatedAt: '2026-10-02T00:00:00Z',
    }
    const lines = [
        { id: 1, externalId: '101', shortName: 'L1', longName: 'Línea 1: Norte - Sur', type: 'METRO', color: '2DBEF0', textColor: 'FFFFFF' },
        { id: 6, externalId: '106', shortName: 'L6', longName: 'Línea 6: Circular', type: 'METRO', color: '9A9A9A', textColor: 'FFFFFF' },
    ]
    const delay = {
        id: INCIDENCE_ID,
        affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['106'] },
        occurrence: { timestamp: new Date(now - 30 * 60_000).toISOString(), duration: 'PT2H' },
        description: { name: 'Retrasos en la línea 6', summary: 'Retrasos de 10 minutos.' },
        classification: { severity: 'MODERATE', cause: 'TECHNICAL_PROBLEM' },
    }
    const reply = (body: unknown) => ({
        status: 200,
        contentType: 'application/json',
        headers: CORS_HEADERS,
        body: JSON.stringify(body),
    })

    await page.route(`${API_ORIGIN}${API_PATH}/maps?**`, route => route.fulfill(
        reply({ content: [map], page: 0, hasNext: false }),
    ))
    await page.route(`${API_ORIGIN}${API_PATH}/maps/${map.id}`, route => route.fulfill(
        reply({ ...map, lines }),
    ))
    await page.route(`${API_ORIGIN}${API_PATH}/incidences?**`, route => route.fulfill(
        reply({ content: [delay], page: 0, size: 100, totalElements: 1 }),
    ))

    await page.goto('/')

    await expect(page.getByRole('heading', { name: 'Estado de la red', level: 1 })).toBeVisible()
    await expect(page.getByText('1 línea de la red tiene una incidencia vigente.')).toBeVisible()

    const l6 = page.getByRole('article', { name: 'Línea L6' })

    await expect(l6).toContainText('Retrasos en la línea 6')
    await expect(page.getByRole('img', { name: /Con incidencia: L6 \(moderada\)/ })).toBeVisible()

    await l6.getByRole('link', { name: /Ver incidencia/ }).click()
    await expect(page).toHaveURL(new RegExp(`/incidencias/${INCIDENCE_ID}$`))
})

test('the home page lets another map be found by a part of its name', async ({ page }) => {
    const base = { timezone: 'Europe/Madrid', country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z', provider: 'seed' }
    const metro = { ...base, id: '22222222-2222-4222-8222-222222222201', externalId: '1', name: 'Metro de Madrid' }
    const buses = { ...base, id: '22222222-2222-4222-8222-222222222202', externalId: '2', name: 'Autobuses urbanos' }
    const detail = (map: typeof metro, code: string) => ({
        ...map,
        lines: [{ id: 1, externalId: '101', shortName: code, longName: `Línea ${code}: Norte - Sur`, type: 'METRO', color: '2DBEF0', textColor: 'FFFFFF' }],
    })
    const reply = (body: unknown) => ({
        status: 200,
        contentType: 'application/json',
        headers: CORS_HEADERS,
        body: JSON.stringify(body),
    })

    await page.route(`${API_ORIGIN}${API_PATH}/maps?**`, route => route.fulfill(
        reply({ content: [metro, buses], page: 0, hasNext: false }),
    ))
    await page.route(`${API_ORIGIN}${API_PATH}/maps/${metro.id}`, route => route.fulfill(reply(detail(metro, 'L1'))))
    await page.route(`${API_ORIGIN}${API_PATH}/maps/${buses.id}`, route => route.fulfill(reply(detail(buses, '27'))))
    const delayOn = (mapExternalId: string, id: string) => ({
        id,
        affectedNetwork: { provider: 'seed', mapExternalId, lineExternalIds: ['101'] },
        occurrence: { timestamp: new Date(Date.now() - 60_000).toISOString(), duration: 'PT2H' },
        description: { name: 'Retrasos', summary: 'Retrasos de 10 minutos.' },
        classification: { severity: 'MODERATE', cause: 'TECHNICAL_PROBLEM' },
    })

    await page.route(`${API_ORIGIN}${API_PATH}/incidences?**`, route => route.fulfill(
        reply({
            content: [delayOn('1', '00000000-0000-4000-8000-0000000000a1'), delayOn('2', '00000000-0000-4000-8000-0000000000a2')],
            page: 0,
            size: 100,
            totalElements: 2,
        }),
    ))

    await page.goto('/')
    await expect(page.getByRole('article', { name: 'Línea L1' })).toBeVisible()

    const search = page.getByRole('combobox', { name: 'Mapa' })

    await search.fill('autobus')
    await page.getByRole('option', { name: /Autobuses urbanos/ }).click()

    await expect(search).toHaveValue('Autobuses urbanos')
    await expect(page.getByRole('article', { name: 'Línea 27' })).toBeVisible()

    await page.reload()
    await expect(search).toHaveValue('Autobuses urbanos')
})

test('the screens only request the maps they use and do not repeat what is already loaded', async ({ page }) => {
    const base = { timezone: 'Europe/Madrid', country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z', provider: 'seed' }
    const ids = ['22222222-2222-4222-8222-222222222201', '22222222-2222-4222-8222-222222222202', '22222222-2222-4222-8222-222222222203']
    const maps = ids.map((id, index) => ({ ...base, id, externalId: String(index + 1), name: `Mapa ${index + 1}` }))
    const detail = (map: (typeof maps)[number]) => ({
        ...map,
        lines: [{ id: 1, externalId: '101', shortName: 'L1', longName: 'Línea 1: Norte - Sur', type: 'METRO', color: '004B8D', textColor: 'FFFFFF' }],
    })
    const reply = (body: unknown) => ({ status: 200, contentType: 'application/json', headers: CORS_HEADERS, body: JSON.stringify(body) })
    const incidence = {
        id: INCIDENCE_ID,
        affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['101'] },
        occurrence: { timestamp: new Date(Date.now() - 60_000).toISOString(), duration: 'PT2H' },
        description: { name: 'Retrasos en la línea 1', summary: 'Retrasos de 10 minutos.' },
        classification: { severity: 'MODERATE', cause: 'TECHNICAL_PROBLEM' },
    }
    const requests: string[] = []

    page.on('request', request => {
        const path = new URL(request.url()).pathname

        if (request.method() === 'GET' && path.startsWith(`${API_PATH}/maps`)) requests.push(path)
    })

    await page.route(`${API_ORIGIN}${API_PATH}/maps?**`, route => route.fulfill(reply({ content: maps, page: 0, hasNext: false })))
    await page.route(`${API_ORIGIN}${API_PATH}/maps/*`, route => {
        const id = new URL(route.request().url()).pathname.split('/').at(-1)
        const map = maps.find(item => item.id === id)

        return map ? route.fulfill(reply(detail(map))) : route.fulfill({ status: 404, headers: CORS_HEADERS, body: '{}' })
    })
    await page.route(`${API_ORIGIN}${API_PATH}/maps/sources/seed/1`, route => route.fulfill(reply(detail(maps[0]))))
    await page.route(`${API_ORIGIN}${API_PATH}/incidences?**`, route => route.fulfill(
        reply({ content: [incidence], page: 0, size: 100, totalElements: 1 }),
    ))
    await page.route(`${API_ORIGIN}${API_PATH}/incidences/${INCIDENCE_ID}`, route => route.fulfill(reply(incidence)))

    // List: only the map of the visible incidence is resolved, by its source.
    await page.goto('/incidencias')
    await expect(page.getByRole('cell', { name: /Mapa 1/ })).toBeVisible()

    const detailOf = (id: string) => requests.filter(path => path === `${API_PATH}/maps/${id}`).length
    const bySource = () => requests.filter(path => path === `${API_PATH}/maps/sources/seed/1`).length

    expect(bySource()).toBe(1)
    expect(ids.map(id => detailOf(id))).toEqual([0, 0, 0])

    // Detail: the map is already in the cache, so it is not requested again.
    await page.getByRole('link', { name: 'Retrasos en la línea 1' }).click()
    await expect(page.getByRole('heading', { name: /Retrasos en la línea 1/ })).toBeVisible()
    await expect(page.getByText('Mapa 1', { exact: true })).toBeVisible()

    expect(bySource()).toBe(1)
    expect(ids.map(id => detailOf(id))).toEqual([0, 0, 0])

    // Home: only the detail of the map on screen is requested.
    await page.goto('/')
    await expect(page.getByRole('combobox', { name: 'Mapa' })).toHaveValue('Mapa 1')

    expect(detailOf(ids[0])).toBe(1)
    expect(detailOf(ids[1]) + detailOf(ids[2])).toBe(0)
})

test.describe('loading skeletons', () => {
    const map = {
        id: '22222222-2222-4222-8222-222222222201',
        provider: 'seed',
        externalId: '1',
        name: 'Metro',
        timezone: 'Europe/Madrid',
        country: 'ES',
        website: null,
        lastUpdatedAt: '2026-10-02T00:00:00Z',
    }
    const lines = [
        { id: 1, externalId: '101', shortName: 'L1', longName: 'Línea 1: Norte - Sur', type: 'METRO', color: '2DBEF0', textColor: 'FFFFFF' },
        { id: 6, externalId: '106', shortName: 'L6', longName: 'Línea 6: Circular', type: 'METRO', color: '9A9A9A', textColor: 'FFFFFF' },
    ]
    const delay = {
        id: INCIDENCE_ID,
        affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['106'] },
        occurrence: { timestamp: new Date(Date.now() - 60_000).toISOString(), duration: 'PT2H' },
        description: { name: 'Retrasos en la línea 6', summary: 'Retrasos de 10 minutos.' },
        classification: { severity: 'MODERATE', cause: 'TECHNICAL_PROBLEM' },
    }
    const reply = (body: unknown) => ({
        status: 200,
        contentType: 'application/json',
        headers: CORS_HEADERS,
        body: JSON.stringify(body),
    })
    const wait = (ms: number) => new Promise(resolve => setTimeout(resolve, ms))

    async function slowRoutes(page: import('@playwright/test').Page, { mapMs, incidenceMs }: { mapMs: number, incidenceMs: number }) {
        await page.route(`${API_ORIGIN}${API_PATH}/maps?**`, route => route.fulfill(reply({ content: [map], page: 0, hasNext: false })))
        await page.route(`${API_ORIGIN}${API_PATH}/maps/${map.id}`, async route => {
            await wait(mapMs)
            await route.fulfill(reply({ ...map, lines })).catch(() => undefined)
        })
        await page.route(`${API_ORIGIN}${API_PATH}/incidences?**`, async route => {
            await wait(incidenceMs)
            await route.fulfill(reply({ content: [delay], page: 0, size: 100, totalElements: 1 })).catch(() => undefined)
        })
    }

    test('the home page shows its skeleton without moving the header and colors the diagram when the incidences arrive', async ({ page }) => {
        await slowRoutes(page, { mapMs: 900, incidenceMs: 1800 })
        await page.goto('/')

        const title = page.getByRole('heading', { name: 'Estado de la red', level: 1 })

        await expect(title).toBeVisible()
        const before = await title.boundingBox()

        // After 200 ms, the skeleton of the panels and the diagram is visible and tells screen readers.
        await expect(page.locator('[aria-busy="true"] [aria-hidden="true"]').first()).toBeVisible()
        await expect(page.getByText('Cargando las líneas…')).toBeAttached()

        // The map arrives: the diagram is drawn in gray, without claiming anything about the status.
        await expect(page.getByRole('img', { name: /Todavía se está cargando el estado/ })).toBeVisible()
        await expect(page.getByRole('article')).toHaveCount(0)

        // The incidences arrive: it is colored and the panels appear.
        await expect(page.getByRole('article', { name: 'Línea L6' })).toBeVisible()
        await expect(page.getByRole('img', { name: /Con incidencia: L6 \(moderada\)/ })).toBeVisible()

        const after = await title.boundingBox()

        expect(after?.y).toBe(before?.y)
        expect(after?.x).toBe(before?.x)
    })

    test('with reduced motion the skeleton stays still', async ({ page }) => {
        await page.emulateMedia({ reducedMotion: 'reduce' })
        await slowRoutes(page, { mapMs: 1500, incidenceMs: 1500 })
        await page.goto('/')

        const shapes = page.locator('[aria-busy="true"] [aria-hidden="true"]').first()

        await expect(shapes).toBeVisible()
        expect(await shapes.evaluate(element => getComputedStyle(element).animationName)).toBe('none')
    })

    test('with normal motion the skeleton pulses with opacity', async ({ page }) => {
        await slowRoutes(page, { mapMs: 1500, incidenceMs: 1500 })
        await page.goto('/')

        const shapes = page.locator('[aria-busy="true"] [aria-hidden="true"]').first()

        await expect(shapes).toBeVisible()
        expect(await shapes.evaluate(element => getComputedStyle(element).animationName)).toMatch(/pulse/)
    })

    test('a fast load shows no skeleton', async ({ page }) => {
        await slowRoutes(page, { mapMs: 0, incidenceMs: 0 })
        await page.goto('/')

        await expect(page.getByRole('article', { name: 'Línea L6' })).toBeVisible()
        await expect(page.locator('[aria-busy="true"] [aria-hidden="true"]')).toHaveCount(0)
    })
})


// The simulated server acts as a stateful mock-up: it is long on purpose, it is not production code.
// eslint-disable-next-line complexity
test('an administrator creates, edits and deletes a map with its lines', async ({ page }) => {
    const payload = Buffer.from(JSON.stringify({ sub: USER_ID, roles: ['ADMIN'], exp: Math.floor(Date.now() / 1000) + 900 })).toString('base64url')
    const jwt = `header.${payload}.signature`
    const MAP_ID = '33333333-3333-4333-8333-333333333301'
    const store: { map?: Record<string, unknown>, lines: Record<string, unknown>[] } = { lines: [] }
    const calls: string[] = []
    let nextLine = 1

    const reply = (status: number, body?: unknown) => ({
        status,
        contentType: 'application/json',
        headers: CORS_HEADERS,
        body: body === undefined ? '' : JSON.stringify(body),
    })

    // eslint-disable-next-line complexity
    await page.route(`${API_ORIGIN}${API_PATH}/**`, async route => {
        const request = route.request()
        const path = new URL(request.url()).pathname.replace(API_PATH, '')
        const method = request.method()
        const body = request.postData() ? JSON.parse(request.postData()!) : undefined

        calls.push(`${method} ${path}`)

        if (path === '/auth/login') return route.fulfill(reply(200, { accessToken: jwt, tokenType: 'Bearer', expiresIn: 900 }))
        if (path === '/users/me') return route.fulfill(reply(200, { email: 'admin@trainfyre.test', roles: ['ADMIN'], alertSubscriptions: [] }))
        if (path === '/incidences') return route.fulfill(reply(200, { content: [], page: 0, size: 100, totalElements: 0 }))

        if (path === '/maps' && method === 'POST') {
            store.map = { id: MAP_ID, ...body.metadata, lastUpdatedAt: new Date().toISOString() }
            store.lines = (body.lines as Record<string, unknown>[]).map(item => ({ id: nextLine++, ...(item.name as object), externalId: item.externalId, type: item.type, ...(item.colors as object) }))

            return route.fulfill(reply(201, MAP_ID))
        }

        if (path === '/maps' && method === 'GET') {
            return route.fulfill(reply(200, { content: store.map ? [store.map] : [], page: 0, hasNext: false }))
        }

        if (path === `/maps/${MAP_ID}`) {
            if (method === 'GET') return route.fulfill(reply(200, { ...store.map, lines: store.lines }))
            if (method === 'PUT') { store.map = { ...store.map, ...body }; return route.fulfill(reply(204)) }
            if (method === 'DELETE') { store.map = undefined; return route.fulfill(reply(204)) }
        }

        if (path === `/maps/${MAP_ID}/lines` && method === 'POST') {
            if (store.lines.some(item => item.externalId === body.externalId)) {
                return route.fulfill(reply(409, { detail: 'a line with external id already exists' }))
            }

            store.lines.push({ id: nextLine++, ...body.name, externalId: body.externalId, type: body.type, ...body.colors })

            return route.fulfill(reply(201))
        }

        const lineMatch = /^\/maps\/[^/]+\/lines\/(\d+)$/.exec(path)

        if (lineMatch) {
            const index = store.lines.findIndex(item => item.id === Number(lineMatch[1]))

            if (method === 'PATCH') {
                store.lines[index] = { ...store.lines[index], ...body.name, ...(body.type && { type: body.type }), ...body.colors }
            } else if (method === 'DELETE') {
                store.lines.splice(index, 1)
            }

            return route.fulfill(reply(204))
        }

        return route.fulfill(reply(404, {}))
    })

    await page.goto('/acceso')
    await page.locator('input[name="email"]').fill('admin@trainfyre.test')
    await page.locator('input[name="password"]').fill('contraseña-segura')
    await page.getByRole('button', { name: 'Iniciar sesión' }).click()
    await expect(page.getByRole('heading', { name: 'Mi cuenta', exact: true })).toBeVisible()

    // Empty list and creation with an initial line
    await page.getByRole('link', { name: 'Administración' }).click()
    await page.getByRole('link', { name: 'Mapas', exact: true }).click()
    await expect(page.getByRole('heading', { name: 'Todavía no hay mapas' })).toBeVisible()
    await page.getByRole('link', { name: 'Crear el primero' }).click()

    await page.getByRole('textbox', { name: 'Nombre', exact: true }).fill('Metro de prueba')
    await page.getByRole('combobox', { name: /^País/ }).fill('España (ES)')
    await page.getByRole('textbox', { name: 'Proveedor' }).fill('seed')
    await page.getByRole('textbox', { name: 'Identificador del mapa' }).fill('1')
    await page.getByRole('button', { name: 'Añadir una línea' }).click()
    await page.getByRole('textbox', { name: /^Identificador de la línea/ }).fill('L1')
    await page.getByRole('textbox', { name: /^Nombre corto/ }).fill('L1')
    await page.getByRole('button', { name: 'Crear mapa' }).click()

    await expect(page.getByRole('heading', { name: 'Metro de prueba', level: 1 })).toBeVisible()
    await expect(page.getByRole('table', { name: 'Líneas del mapa' })).toContainText('L1')

    // The success notice draws its check mark
    const created = page.getByRole('status').filter({ hasText: 'Mapa creado.' }).locator('svg')

    await expect(created).toBeVisible()
    expect(await created.evaluate(element => getComputedStyle(element).animationName)).toMatch(/check-draw/)

    // Add a line and detect the duplicate
    await page.getByRole('button', { name: 'Nueva línea' }).first().click()
    await page.getByRole('textbox', { name: /^Identificador de la línea/ }).fill('L1')
    await page.getByRole('textbox', { name: /^Nombre corto/ }).fill('Otra')
    await page.getByRole('button', { name: 'Crear línea' }).click()
    await expect(page.getByText('Ya existe una línea con ese identificador en este mapa.')).toBeVisible()

    await page.getByRole('textbox', { name: /^Identificador de la línea/ }).fill('L2')
    await page.getByRole('button', { name: 'Crear línea' }).click()
    await expect(page.getByRole('heading', { name: 'Líneas (2)' })).toBeVisible()

    // Edit a line (only the type changes) and the data of the map
    await page.getByRole('button', { name: /Editar la línea Otra/ }).click()
    await page.getByRole('combobox', { name: 'Tipo' }).selectOption('BUS')
    await page.getByRole('button', { name: 'Guardar cambios' }).click()
    await expect(page.getByRole('table', { name: 'Líneas del mapa' })).toContainText('Autobús')
    expect(calls).toContain(`PATCH /maps/${MAP_ID}/lines/2`)

    await page.getByRole('button', { name: 'Editar datos' }).click()
    await page.getByRole('textbox', { name: 'Nombre', exact: true }).fill('Metro renombrado')
    await page.getByRole('button', { name: 'Guardar datos' }).click()
    await expect(page.getByRole('heading', { name: 'Metro renombrado', level: 1 })).toBeVisible()

    // Delete a line and then the map, typing its name
    await page.getByRole('button', { name: /Borrar la línea Otra/ }).click()
    await page.getByRole('button', { name: 'Borrar línea' }).click()
    await expect(page.getByRole('heading', { name: 'Líneas (1)' })).toBeVisible()

    await page.getByRole('button', { name: 'Borrar mapa' }).click()

    // In dark mode, the dialog stands in front with a lighter surface than the one of the page, without shadows
    await page.emulateMedia({ colorScheme: 'dark' })
    const [surface, raised] = await page.getByRole('alertdialog').evaluate(dialog => {
        const probe = document.createElement('div')

        probe.style.background = 'var(--surface)'
        document.body.append(probe)
        const base = getComputedStyle(probe).backgroundColor
        probe.remove()

        return [base, getComputedStyle(dialog).backgroundColor]
    })

    expect(raised).not.toBe(surface)
    await page.emulateMedia({ colorScheme: 'light' })

    const confirm = page.getByRole('alertdialog').getByRole('button', { name: 'Borrar mapa' })

    await expect(confirm).toBeDisabled()
    await page.getByRole('alertdialog').getByRole('textbox').fill('Metro renombrado')

    // The red of destructive actions gets lighter in dark mode: the delete button, once enabled, still meets AA
    // (4.5:1).
    await page.emulateMedia({ colorScheme: 'dark' })
    const dangerContrast = () => confirm.evaluate(button => {
        const channels = (color: string) => (color.match(/[\d.]+/g) ?? []).slice(0, 3).map(Number)
        const luminance = (color: string) => {
            const [r, g, b] = channels(color).map(value => {
                const v = value / 255

                return v <= 0.04045 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4
            })

            return 0.2126 * r + 0.7152 * g + 0.0722 * b
        }
        const style = getComputedStyle(button)
        const [light, dark] = [luminance(style.color), luminance(style.backgroundColor)].sort((a, b) => b - a)

        return (light + 0.05) / (dark + 0.05)
    })

    // Waits for the color transition of the theme change to end.
    await expect.poll(dangerContrast).toBeGreaterThanOrEqual(4.5)
    await page.emulateMedia({ colorScheme: 'light' })

    await confirm.click()

    await expect(page.getByRole('heading', { name: 'Todavía no hay mapas' })).toBeVisible()
    expect(calls).toContain(`DELETE /maps/${MAP_ID}`)

    // With reduced motion the mark appears already drawn
    await page.emulateMedia({ reducedMotion: 'reduce' })

    const deleted = page.getByRole('status').filter({ hasText: 'Mapa borrado.' }).locator('svg')

    await expect(deleted).toBeVisible()
    expect(await deleted.evaluate(element => getComputedStyle(element).animationName)).toBe('none')
})
