// @vitest-environment jsdom
import { cleanup, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useLocation } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { ApiError, clearMapCache, loadFirstSummaries, logout, networkApi } from '../../src/api'
import { loadMapSummaryPage } from '../../src/api/client'
import { publishSession } from '../../src/api/session'
import { SiteHeader } from '../../src/components/SiteHeader'
import { useResource } from '../../src/hooks/useResource'
import { AppRoutes } from '../../src/Routes'
import { AdminUsers } from '../../src/pages/AdminUsers'
import { AdminNav } from '../../src/pages/admin/AdminNav'
import { MapCreate } from '../../src/pages/admin/MapCreate'
import { MapDetail } from '../../src/pages/admin/MapDetail'
import { MapsAdmin } from '../../src/pages/admin/MapsAdmin'
import { render } from './render'

import type { NetworkLine, TransportMap, TransportMapSummary } from '../../src/model'

vi.mock('../../src/hooks/useResource', () => ({ useResource: vi.fn() }))
vi.mock('../../src/api/client', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/client')>(),
    loadMapSummaryPage: vi.fn(),
}))

const resource = vi.mocked(useResource)
const reload = vi.fn()

const MAP_ID = '22222222-2222-4222-8222-222222222201'

function summary(index: number): TransportMapSummary {
    return {
        id: `22222222-2222-4222-8222-2222222222${String(index).padStart(2, '0')}`,
        provider: 'seed',
        externalId: String(index),
        name: `Mapa ${index}`,
        timezone: 'Europe/Madrid',
        country: 'ES',
        website: null,
        lastUpdatedAt: '2026-10-02T00:00:00Z',
    }
}

function line(id: number, shortName: string, longName: string, type: NetworkLine['type'] = 'METRO'): NetworkLine {
    return { id, externalId: `ext-${id}`, shortName, longName, type, color: '004B8D', textColor: 'FFFFFF' }
}

const lines = [line(1, 'L1', 'Línea 1: Norte - Sur'), line(2, 'T2', 'Tranvía 2: Centro', 'TRAM')]

const detail: TransportMap = { ...summary(1), id: MAP_ID, name: 'Metro de prueba', website: 'https://metro.example', lines }

function provide(table: Record<string, unknown>, state: { loading?: string[], errors?: Record<string, string>, more?: boolean } = {}) {
    resource.mockImplementation(((key: string) => ({
        data: table[key],
        error: state.errors?.[key] ?? '',
        loading: state.loading?.includes(key) ?? false,
        reload,
    })) as typeof useResource)
}

function Where() {
    const { pathname } = useLocation()

    return <output data-testid="where">{pathname}</output>
}

function signInAs(roles: ('USER' | 'ADMIN')[]) {
    publishSession({
        id: '00000000-0000-4000-8000-000000000001',
        token: 'token',
        deadline: Date.now() + 60_000,
        user: { email: 'admin@trainfyre.test', roles, alertSubscriptions: [] },
    })
}

beforeEach(() => {
    signInAs(['ADMIN'])
    vi.spyOn(networkApi, 'createMap').mockResolvedValue(MAP_ID)
    vi.spyOn(networkApi, 'updateMap').mockResolvedValue(undefined)
    vi.spyOn(networkApi, 'deleteMap').mockResolvedValue(undefined)
    vi.spyOn(networkApi, 'createLine').mockResolvedValue(undefined)
    vi.spyOn(networkApi, 'updateLine').mockResolvedValue(undefined)
    vi.spyOn(networkApi, 'deleteLine').mockResolvedValue(undefined)
})

afterEach(() => {
    cleanup()
    logout('')
    clearMapCache()
    resource.mockReset()
    reload.mockReset()
    vi.restoreAllMocks()
})

describe('administration routes and menu', () => {
    it('the submenu leads to Users and Maps and marks the current section', () => {
        render(<AdminNav />, { route: '/admin/mapas' })

        expect(screen.getByRole('link', { name: 'Mapas' })).toHaveAttribute('aria-current', 'page')
        expect(screen.getByRole('link', { name: 'Usuarios' })).not.toHaveAttribute('aria-current')
    })

    it('the users screen also has the submenu', () => {
        render(<AdminUsers />, { route: '/admin/usuarios' })

        expect(screen.getByRole('navigation', { name: 'Secciones de administración' })).toBeInTheDocument()
    })

    it('the main menu marks Administration in any of its sections', () => {
        provide({})
        render(<SiteHeader />, { route: '/admin/mapas/nuevo' })

        expect(screen.getByRole('link', { name: 'Administración' })).toHaveAttribute('aria-current', 'page')

        cleanup()
        render(<SiteHeader />, { route: '/incidencias' })

        expect(screen.getByRole('link', { name: 'Administración' })).not.toHaveAttribute('aria-current')
    })

    it('the bottom bar adds the administration section as the fourth one and marks it as active', () => {
        provide({})
        render(<SiteHeader />, { route: '/admin/mapas' })

        const nav = screen.getByRole('navigation', { name: 'Navegación principal' })

        expect(nav.style.getPropertyValue('--count')).toBe('4')
        expect(nav.style.getPropertyValue('--index')).toBe('3')
        expect(nav).toHaveAttribute('data-active', 'true')
        expect(nav.querySelectorAll('svg')).toHaveLength(4)
    })

    it.each(['/admin/mapas', '/admin/mapas/nuevo', `/admin/mapas/${MAP_ID}`])('%s requires being an administrator', route => {
        signInAs(['USER'])
        provide({})

        render(<AppRoutes />, { route })

        expect(screen.getByRole('heading', { name: 'Acceso restringido' })).toBeInTheDocument()
    })

    it('a map address that is not a UUID does not exist', () => {
        provide({})

        render(<AppRoutes />, { route: '/admin/mapas/no-es-un-uuid' })

        expect(screen.queryByRole('heading', { name: 'Administrar mapas' })).not.toBeInTheDocument()
        expect(screen.getByRole('heading', { level: 1 })).toBeInTheDocument()
    })

    it('the three screens are available to an administrator', () => {
        provide({ 'map-summaries': [summary(1)], [`map:${MAP_ID}`]: detail })

        render(<AppRoutes />, { route: '/admin/mapas' })
        expect(screen.getByRole('heading', { name: 'Administrar mapas' })).toBeInTheDocument()

        cleanup()
        render(<AppRoutes />, { route: '/admin/mapas/nuevo' })
        expect(screen.getByRole('heading', { name: 'Nuevo mapa' })).toBeInTheDocument()

        cleanup()
        render(<AppRoutes />, { route: `/admin/mapas/${MAP_ID}` })
        expect(screen.getByRole('heading', { name: 'Metro de prueba', level: 1 })).toBeInTheDocument()
    })
})

describe('list of maps', () => {
    const maps = Array.from({ length: 11 }, (_, index) => summary(index + 1))

    it('shows a loading notice while the list arrives', () => {
        provide({}, { loading: ['map-summaries'] })

        render(<MapsAdmin />)

        expect(screen.getByText('Cargando los mapas…')).toBeInTheDocument()
        expect(screen.queryByRole('table')).not.toBeInTheDocument()
    })

    it('if it fails, offers to load again without breaking the screen', async () => {
        const events = userEvent.setup()

        provide({}, { errors: { 'map-summaries': 'Sin conexión' } })
        render(<MapsAdmin />)

        expect(screen.getByRole('heading', { name: 'Administrar mapas' })).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalled()
    })

    it('without maps it invites to create the first one', () => {
        provide({ 'map-summaries': [] })

        render(<MapsAdmin />)

        expect(screen.getByRole('heading', { name: 'Todavía no hay mapas' })).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Crear el primero' })).toHaveAttribute('href', '/admin/mapas/nuevo')
        expect(screen.queryByRole('combobox')).not.toBeInTheDocument()
    })

    /** Leaves the list of maps as completely downloaded, so that it does not say that more keep arriving. */
    async function completeCatalog() {
        vi.mocked(loadMapSummaryPage).mockResolvedValue({ content: [], page: 0, hasNext: false })
        await loadFirstSummaries()
    }

    it('lists the maps with their country, source and time zone, and links to each one', async () => {
        await completeCatalog()
        provide({ 'map-summaries': maps.slice(0, 3) })

        render(<MapsAdmin />)

        const rows = within(screen.getByRole('table')).getAllByRole('row').slice(1)

        expect(rows).toHaveLength(3)
        expect(within(rows[0]).getByRole('link', { name: 'Mapa 1' })).toHaveAttribute('href', `/admin/mapas/${maps[0].id}`)
        expect(rows[0]).toHaveTextContent('España (ES)')
        expect(rows[0]).toHaveTextContent('seedId. 1')
        expect(rows[0]).toHaveTextContent('Europe/Madrid')
        expect(screen.getByText('3 en total')).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Nuevo mapa' })).toHaveAttribute('href', '/admin/mapas/nuevo')
    })

    it('while maps keep arriving it says so in the count and in a note', () => {
        provide({ 'map-summaries': maps.slice(0, 3) })

        render(<MapsAdmin />)

        expect(screen.getByText('3 hasta ahora')).toBeInTheDocument()
        expect(screen.getByText('Cargando más mapas… (3 hasta ahora)')).toBeInTheDocument()
    })

    it('a map without a country shows a dash', () => {
        provide({ 'map-summaries': [{ ...summary(1), country: null }] })

        render(<MapsAdmin />)

        expect(within(screen.getByRole('table')).getAllByRole('cell')[1]).toHaveTextContent('—')
    })

    it('shows ten and adds more under what was being read, where the focus goes', async () => {
        const events = userEvent.setup()

        provide({ 'map-summaries': maps })
        render(<MapsAdmin />)

        expect(screen.getByText(`Mostrando 10 de ${maps.length}`)).toBeInTheDocument()
        expect(screen.queryByRole('link', { name: 'Mapa 11' })).not.toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Más resultados' }))

        expect(screen.getByRole('link', { name: 'Mapa 1' })).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Mapa 11' })).toHaveFocus()
        expect(screen.queryByRole('button', { name: 'Más resultados' })).not.toBeInTheDocument()
    })

    it('the search opens the chosen map', async () => {
        const events = userEvent.setup()

        provide({ 'map-summaries': maps.slice(0, 3) })
        render(<><MapsAdmin /><Where /></>, { route: '/admin/mapas' })

        await events.type(screen.getByRole('combobox', { name: 'Mapa' }), 'Mapa 2')
        await events.click(screen.getByRole('option', { name: /Mapa 2/ }))

        expect(screen.getByTestId('where')).toHaveTextContent(`/admin/mapas/${maps[1].id}`)
    })

    it('the search does nothing if the choice is emptied', async () => {
        const events = userEvent.setup()

        provide({ 'map-summaries': maps.slice(0, 3) })
        render(<><MapsAdmin /><Where /></>, { route: '/admin/mapas' })

        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.keyboard('{Escape}')

        expect(screen.getByTestId('where')).toHaveTextContent('/admin/mapas')
    })
})

describe('create a map', () => {
    async function fillBasics(events: ReturnType<typeof userEvent.setup>) {
        await events.type(screen.getByRole('textbox', { name: 'Nombre' }), 'Metro nuevo')
        await events.type(screen.getByRole('combobox', { name: /^País/ }), 'España')
        await events.type(screen.getByRole('textbox', { name: 'Proveedor' }), 'prov')
        await events.type(screen.getByRole('textbox', { name: 'Identificador del mapa' }), '42')
    }

    it('suggests the time zone of the browser and leaves the source editable', () => {
        render(<MapCreate />)

        expect(screen.getByRole('combobox', { name: /^Zona horaria/ })).toHaveValue(Intl.DateTimeFormat().resolvedOptions().timeZone)
        expect(screen.getByRole('textbox', { name: 'Proveedor' })).not.toHaveAttribute('readonly')
        expect(screen.queryByRole('button', { name: /Cambiar origen/ })).not.toBeInTheDocument()
        expect(screen.getByText('Cómo nombra este mapa tu fuente de datos. Las incidencias lo usan para encontrarlo.')).toBeInTheDocument()
    })

    it('creates the map and goes to its detail', async () => {
        const events = userEvent.setup()

        render(<><MapCreate /><Where /></>, { route: '/admin/mapas/nuevo' })
        await fillBasics(events)
        await events.click(screen.getByRole('button', { name: 'Crear mapa' }))

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(`/admin/mapas/${MAP_ID}`))
        expect(networkApi.createMap).toHaveBeenCalledWith(
            expect.objectContaining({ name: 'Metro nuevo', country: 'ES', provider: 'prov', externalId: '42' }),
            [],
        )
    })

    it('adds and removes initial lines and sends them with the map', async () => {
        const events = userEvent.setup()

        render(<MapCreate />)
        await fillBasics(events)
        await events.click(screen.getByRole('button', { name: 'Añadir una línea' }))
        await events.click(screen.getByRole('button', { name: 'Añadir una línea' }))

        expect(screen.getAllByRole('heading', { name: /^Línea \d$/ })).toHaveLength(2)

        await events.click(screen.getByRole('button', { name: 'Quitar línea 1' }))

        expect(screen.getAllByRole('heading', { name: /^Línea \d$/ })).toHaveLength(1)

        await events.type(screen.getByRole('textbox', { name: /^Identificador de la línea/ }), 'L1')
        await events.type(screen.getByRole('textbox', { name: /^Nombre corto/ }), 'L1')
        await events.click(screen.getByRole('button', { name: 'Crear mapa' }))

        await waitFor(() => expect(networkApi.createMap).toHaveBeenCalled())
        expect(vi.mocked(networkApi.createMap).mock.calls[0][1]).toEqual([
            expect.objectContaining({ externalId: 'L1', name: { shortName: 'L1', longName: null }, type: 'METRO' }),
        ])
    })

    it('editing one of several initial lines does not touch the others', async () => {
        const events = userEvent.setup()

        render(<MapCreate />)
        await events.click(screen.getByRole('button', { name: 'Añadir una línea' }))
        await events.click(screen.getByRole('button', { name: 'Añadir una línea' }))

        const [first, second] = screen.getAllByRole('textbox', { name: /^Nombre corto/ })

        await events.type(second, 'T2')

        expect(first).toHaveValue('')
        expect(second).toHaveValue('T2')
    })

    it('explains what is missing before sending anything', async () => {
        const events = userEvent.setup()

        render(<MapCreate />)
        await events.type(screen.getByRole('textbox', { name: 'Nombre' }), 'Metro')
        await events.type(screen.getByRole('textbox', { name: 'Proveedor' }), 'prov')
        await events.type(screen.getByRole('textbox', { name: 'Identificador del mapa' }), '1')
        await events.clear(screen.getByRole('combobox', { name: /^Zona horaria/ }))
        await events.type(screen.getByRole('combobox', { name: /^Zona horaria/ }), 'Marte/Olympus')
        await events.click(screen.getByRole('button', { name: 'Crear mapa' }))

        expect(await screen.findByText('No reconocemos esa zona horaria. Elige una de la lista.')).toBeInTheDocument()
        expect(networkApi.createMap).not.toHaveBeenCalled()
    })

    it('shows the server error, already translated, without leaving the screen', async () => {
        const events = userEvent.setup()

        vi.mocked(networkApi.createMap).mockRejectedValue(new Error('Ya hay un mapa con ese proveedor y ese identificador.'))
        render(<MapCreate />)
        await fillBasics(events)
        await events.click(screen.getByRole('button', { name: 'Crear mapa' }))

        expect(await screen.findByText('Ya hay un mapa con ese proveedor y ese identificador.')).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Nuevo mapa' })).toBeInTheDocument()
    })

    it('if a map with that source already exists, marks both fields and explains it', async () => {
        const events = userEvent.setup()

        vi.mocked(networkApi.createMap).mockRejectedValue(new ApiError(409, 'Ya hay un mapa con ese proveedor y ese identificador.'))
        render(<MapCreate />)
        await fillBasics(events)
        await events.click(screen.getByRole('button', { name: 'Crear mapa' }))

        expect(await screen.findByText('Ya hay un mapa con este origen. Cambia el proveedor o el identificador.')).toBeInTheDocument()
        expect(screen.getByRole('textbox', { name: 'Proveedor' })).toHaveAttribute('aria-invalid', 'true')
        expect(screen.getByRole('textbox', { name: /^Identificador del mapa/ })).toHaveAttribute('aria-invalid', 'true')

        vi.mocked(networkApi.createMap).mockResolvedValue(MAP_ID)
        await events.click(screen.getByRole('button', { name: 'Crear mapa' }))

        await waitFor(() => expect(screen.getByRole('textbox', { name: 'Proveedor' })).not.toHaveAttribute('aria-invalid'))
    })

    it('other errors do not mark the source', async () => {
        const events = userEvent.setup()

        vi.mocked(networkApi.createMap).mockRejectedValue(new ApiError(500, 'Fallo'))
        render(<MapCreate />)
        await fillBasics(events)
        await events.click(screen.getByRole('button', { name: 'Crear mapa' }))

        await screen.findByText('Fallo')

        expect(screen.getByRole('textbox', { name: 'Proveedor' })).not.toHaveAttribute('aria-invalid')
    })

    it('if the server does not return a valid identifier, goes back to the list', async () => {
        const events = userEvent.setup()

        vi.mocked(networkApi.createMap).mockResolvedValue('no-uuid')
        render(<><MapCreate /><Where /></>, { route: '/admin/mapas/nuevo' })
        await fillBasics(events)
        await events.click(screen.getByRole('button', { name: 'Crear mapa' }))

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(/^\/admin\/mapas$/))
    })
})

describe('detail of a map', () => {
    const table = { [`map:${MAP_ID}`]: detail }

    it('shows a loading notice with a skeleton and not the data', () => {
        provide({}, { loading: [`map:${MAP_ID}`] })

        render(<MapDetail id={MAP_ID} />)

        expect(screen.getByText('Cargando el mapa…')).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: 'Borrar mapa' })).not.toBeInTheDocument()
    })

    it('if it fails, offers to load again and keeps the submenu', async () => {
        const events = userEvent.setup()

        provide({}, { errors: { [`map:${MAP_ID}`]: 'No se pudo cargar' } })
        render(<MapDetail id={MAP_ID} />)

        expect(screen.getByRole('navigation', { name: 'Secciones de administración' })).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalled()
    })

    it('shows the data of the map, its website and a space reserved for the images', () => {
        provide(table)

        render(<MapDetail id={MAP_ID} />)

        expect(screen.getByRole('heading', { name: 'Metro de prueba', level: 1 })).toBeInTheDocument()
        expect(screen.getByText('España (ES)')).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'https://metro.example' })).toBeInTheDocument()
        expect(screen.getByText('seed · 1')).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Imagen y logos' })).toBeInTheDocument()
        expect(screen.getByText('Próximamente: sube el esquema del mapa en SVG y los logos del mapa y de sus líneas.')).toBeInTheDocument()
        expect(screen.getByRole('columnheader', { name: 'Logo' })).toBeInTheDocument()
    })

    it('a map without website or country shows dashes', () => {
        provide({ [`map:${MAP_ID}`]: { ...detail, website: null, country: null } })

        render(<MapDetail id={MAP_ID} />)

        expect(screen.getAllByText('—').length).toBeGreaterThanOrEqual(2)
        expect(screen.queryByRole('link', { name: /metro.example/ })).not.toBeInTheDocument()
    })

    it('edits the data with the source locked until changing it is requested', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Editar datos' }))

        expect(screen.getByRole('textbox', { name: 'Proveedor' })).toHaveAttribute('readonly')
        expect(screen.queryByText(/dejarán de encontrarlo/)).not.toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Cambiar origen (avanzado)' }))

        expect(screen.getByRole('textbox', { name: 'Proveedor' })).not.toHaveAttribute('readonly')
        expect(screen.getByText('Las incidencias y las alertas que apuntan a este origen dejarán de encontrarlo.')).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: 'Cambiar origen (avanzado)' })).not.toBeInTheDocument()
    })

    it('saves the edited data and reloads the map', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Editar datos' }))
        await events.clear(screen.getByRole('textbox', { name: 'Nombre' }))
        await events.type(screen.getByRole('textbox', { name: 'Nombre' }), 'Metro renombrado')
        await events.click(screen.getByRole('button', { name: 'Guardar datos' }))

        await waitFor(() => expect(networkApi.updateMap).toHaveBeenCalledWith(MAP_ID, expect.objectContaining({
            name: 'Metro renombrado',
            country: 'ES',
            website: 'https://metro.example',
            provider: 'seed',
        })))
        expect(reload).toHaveBeenCalled()
        expect(screen.queryByRole('button', { name: 'Guardar datos' })).not.toBeInTheDocument()
    })

    it('a map without website or country is saved without them', async () => {
        const events = userEvent.setup()

        provide({ [`map:${MAP_ID}`]: { ...detail, website: null, country: null } })
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Editar datos' }))
        await events.click(screen.getByRole('button', { name: 'Guardar datos' }))

        await waitFor(() => expect(networkApi.updateMap).toHaveBeenCalledWith(MAP_ID, expect.objectContaining({ country: null, website: null })))
    })

    it('when editing, save goes before cancel and a source conflict marks the fields', async () => {
        const events = userEvent.setup()

        vi.mocked(networkApi.updateMap).mockRejectedValue(new ApiError(409, 'Ya hay un mapa con ese proveedor y ese identificador.'))
        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Editar datos' }))

        const buttons = screen.getAllByRole('button').map(button => button.textContent)

        expect(buttons.indexOf('Guardar datos')).toBeLessThan(buttons.indexOf('Cancelar'))

        await events.click(screen.getByRole('button', { name: 'Cambiar origen (avanzado)' }))
        await events.click(screen.getByRole('button', { name: 'Guardar datos' }))

        expect(await screen.findByText(/Ya hay un mapa con este origen/)).toBeInTheDocument()
        expect(screen.getByRole('textbox', { name: 'Proveedor' })).toHaveAttribute('aria-invalid', 'true')
    })

    it('cancelling the edition leaves the data as it was', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Editar datos' }))
        await events.click(screen.getByRole('button', { name: 'Cancelar' }))

        expect(networkApi.updateMap).not.toHaveBeenCalled()
        expect(screen.getByRole('button', { name: 'Editar datos' })).toBeInTheDocument()
    })

    it('shows the error on saving without leaving the edition', async () => {
        const events = userEvent.setup()

        vi.mocked(networkApi.updateMap).mockRejectedValue(new Error('Alguien ha modificado esto mientras lo editabas. Recarga y vuelve a intentarlo.'))
        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Editar datos' }))
        await events.click(screen.getByRole('button', { name: 'Guardar datos' }))

        expect(await screen.findByText(/Alguien ha modificado esto/)).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Guardar datos' })).toBeInTheDocument()
    })
})

describe('delete a map', () => {
    const table = { [`map:${MAP_ID}`]: detail }

    async function openDialog(events: ReturnType<typeof userEvent.setup>) {
        render(<><MapDetail id={MAP_ID} /><Where /></>, { route: `/admin/mapas/${MAP_ID}` })
        await events.click(screen.getByRole('button', { name: 'Borrar mapa' }))

        return screen.getByRole('alertdialog', { name: 'Borrar el mapa' })
    }

    it('says what is lost and does not allow confirming until the name is typed', async () => {
        const events = userEvent.setup()

        provide(table)

        const dialog = await openDialog(events)
        const confirm = within(dialog).getByRole('button', { name: 'Borrar mapa' })

        expect(dialog).toHaveTextContent('Se borrarán el mapa «Metro de prueba» y sus 2 líneas.')
        expect(dialog).toHaveTextContent('Quien tenga alertas o incidencias de estas líneas dejará de ver sus nombres.')
        expect(confirm).toBeDisabled()

        await events.type(within(dialog).getByRole('textbox'), 'metro de prueba')

        expect(confirm).toBeEnabled()
    })

    it('confirming deletes the map and goes back to the list', async () => {
        const events = userEvent.setup()

        provide(table)

        const dialog = await openDialog(events)

        await events.type(within(dialog).getByRole('textbox'), 'Metro de prueba')
        await events.click(within(dialog).getByRole('button', { name: 'Borrar mapa' }))

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(/^\/admin\/mapas$/))
        expect(networkApi.deleteMap).toHaveBeenCalledWith(MAP_ID)
    })

    it('cancelling closes the dialog without deleting', async () => {
        const events = userEvent.setup()

        provide(table)

        const dialog = await openDialog(events)

        await events.click(within(dialog).getByRole('button', { name: 'Cancelar' }))

        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument()
        expect(networkApi.deleteMap).not.toHaveBeenCalled()
    })

    it.each([
        [0, 'Se borrará el mapa «Metro de prueba», que no tiene líneas.'],
        [1, 'Se borrarán el mapa «Metro de prueba» y su única línea.'],
    ])('with %i lines it says it with the right words', async (count, text) => {
        const events = userEvent.setup()

        provide({ [`map:${MAP_ID}`]: { ...detail, lines: lines.slice(0, count) } })

        const dialog = await openDialog(events)

        expect(dialog).toHaveTextContent(text)
    })

    it('if the server rejects it, shows the reason and stays', async () => {
        const events = userEvent.setup()

        vi.mocked(networkApi.deleteMap).mockRejectedValue(new Error('Ese mapa o esa línea ya no existe.'))
        provide(table)

        const dialog = await openDialog(events)

        await events.type(within(dialog).getByRole('textbox'), 'Metro de prueba')
        await events.click(within(dialog).getByRole('button', { name: 'Borrar mapa' }))

        expect(await within(dialog).findByText('Ese mapa o esa línea ya no existe.')).toBeInTheDocument()
        expect(screen.getByTestId('where')).toHaveTextContent(`/admin/mapas/${MAP_ID}`)
    })
})

describe('lines of a map', () => {
    const table = { [`map:${MAP_ID}`]: detail }

    it('lists them with their plate, name, type and actions', () => {
        provide(table)

        render(<MapDetail id={MAP_ID} />)

        const rows = within(screen.getByRole('table', { name: 'Líneas del mapa' })).getAllByRole('row').slice(1)

        expect(screen.getByRole('heading', { name: 'Líneas (2)' })).toBeInTheDocument()
        expect(rows).toHaveLength(2)
        expect(rows[0]).toHaveTextContent('L1')
        expect(rows[0]).toHaveTextContent('Norte - Sur')
        expect(rows[0]).toHaveTextContent('Metro')
        expect(rows[1]).toHaveTextContent('Tranvía')
        expect(within(rows[0]).getByRole('button', { name: /Editar la línea L1/ })).toBeInTheDocument()
        expect(within(rows[0]).getByRole('button', { name: /Borrar la línea L1/ })).toBeInTheDocument()
    })

    it('a line without a long name shows its short name', () => {
        provide({ [`map:${MAP_ID}`]: { ...detail, lines: [line(3, 'X3', '')] } })

        render(<MapDetail id={MAP_ID} />)

        expect(within(screen.getByRole('table', { name: 'Líneas del mapa' })).getAllByRole('cell')[1]).toHaveTextContent('X3')
    })

    it('filters by name, identifier or type, and says if none matches', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)

        const filter = screen.getByRole('searchbox', { name: 'Filtrar las líneas' })

        await events.type(filter, 'tranvia')

        expect(within(screen.getByRole('table', { name: 'Líneas del mapa' })).getAllByRole('row')).toHaveLength(2)

        await events.clear(filter)
        await events.type(filter, 'ext-1')

        expect(screen.getByRole('button', { name: /Editar la línea L1/ })).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: /Editar la línea T2/ })).not.toBeInTheDocument()

        await events.clear(filter)
        await events.type(filter, 'zzz')

        expect(screen.getByRole('heading', { name: 'Ninguna línea coincide con «zzz»' })).toBeInTheDocument()
    })

    it('a map without lines invites to add the first one', async () => {
        const events = userEvent.setup()

        provide({ [`map:${MAP_ID}`]: { ...detail, lines: [] } })
        render(<MapDetail id={MAP_ID} />)

        expect(screen.getByRole('heading', { name: 'Este mapa no tiene líneas todavía' })).toBeInTheDocument()
        expect(screen.queryByRole('searchbox')).not.toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Añadir línea' }))

        expect(screen.getByRole('complementary', { name: 'Nueva línea' })).toBeInTheDocument()
    })

    it('creates a line from the panel, closes it and reloads the map', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Nueva línea' }))

        const panel = screen.getByRole('complementary', { name: 'Nueva línea' })

        await events.type(within(panel).getByRole('textbox', { name: /^Identificador de la línea/ }), 'L9')
        await events.type(within(panel).getByRole('textbox', { name: /^Nombre corto/ }), 'L9')
        await events.selectOptions(within(panel).getByRole('combobox', { name: 'Tipo' }), 'BUS')
        await events.click(within(panel).getByRole('button', { name: 'Crear línea' }))

        await waitFor(() => expect(networkApi.createLine).toHaveBeenCalledWith(MAP_ID, expect.objectContaining({ externalId: 'L9', type: 'BUS' })))
        expect(reload).toHaveBeenCalled()
        expect(screen.queryByRole('complementary')).not.toBeInTheDocument()
    })

    it('edits a line with its data and sends only what changed', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: /Editar la línea L1/ }))

        const panel = screen.getByRole('complementary', { name: 'Editar la línea L1' })

        expect(within(panel).getByRole('textbox', { name: /^Identificador de la línea/ })).toHaveAttribute('readonly')
        expect(within(panel).getByRole('textbox', { name: /^Nombre corto/ })).toHaveValue('L1')
        expect(within(panel).getByRole('button', { name: 'Guardar cambios' })).toBeDisabled()

        await events.selectOptions(within(panel).getByRole('combobox', { name: 'Tipo' }), 'RAIL')

        expect(within(panel).getByRole('button', { name: 'Guardar cambios' })).toBeEnabled()

        await events.click(within(panel).getByRole('button', { name: 'Guardar cambios' }))

        await waitFor(() => expect(networkApi.updateLine).toHaveBeenCalledWith(MAP_ID, 1, { type: 'RAIL' }))
        expect(reload).toHaveBeenCalled()
    })

    it('with a half-typed color it allows submitting and explains what is wrong', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: /Editar la línea L1/ }))

        const panel = screen.getByRole('complementary')

        await events.clear(within(panel).getAllByRole('textbox', { name: /Color de la placa/ })[0])
        await events.click(within(panel).getByRole('button', { name: 'Guardar cambios' }))

        expect(await within(panel).findByText(/El color de la placa debe tener seis dígitos/)).toBeInTheDocument()
        expect(networkApi.updateLine).not.toHaveBeenCalled()
    })

    it('shows the server error on saving a line and does not close the panel', async () => {
        const events = userEvent.setup()

        vi.mocked(networkApi.createLine).mockRejectedValue(new Error('Ya existe una línea con ese identificador en este mapa.'))
        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Nueva línea' }))
        await events.type(screen.getByRole('textbox', { name: /^Identificador de la línea/ }), 'L1')
        await events.type(screen.getByRole('textbox', { name: /^Nombre corto/ }), 'L1')
        await events.click(screen.getByRole('button', { name: 'Crear línea' }))

        expect(await screen.findByText('Ya existe una línea con ese identificador en este mapa.')).toBeInTheDocument()
        expect(screen.getByRole('complementary')).toBeInTheDocument()
    })

    it('the panel closes with the button and with Escape, and returns the focus', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)

        const open = screen.getByRole('button', { name: 'Nueva línea' })

        await events.click(open)

        expect(screen.getByRole('textbox', { name: /^Identificador de la línea/ })).toHaveFocus()

        await events.click(screen.getByRole('button', { name: 'Cerrar' }))

        expect(screen.queryByRole('complementary')).not.toBeInTheDocument()

        await events.click(open)
        await events.keyboard('{Escape}')

        expect(screen.queryByRole('complementary')).not.toBeInTheDocument()
    })

    describe('on a narrow screen', () => {
        beforeEach(() => {
            vi.stubGlobal('matchMedia', (query: string) => ({ matches: true, media: query, addEventListener: vi.fn(), removeEventListener: vi.fn() }))
        })

        afterEach(() => vi.unstubAllGlobals())

        it('the panel is a modal dialog and traps the focus with Tab and Shift+Tab', async () => {
            const events = userEvent.setup()

            provide(table)
            render(<MapDetail id={MAP_ID} />)
            await events.click(screen.getByRole('button', { name: 'Nueva línea' }))

            const panel = screen.getByRole('dialog', { name: 'Nueva línea' })

            expect(panel).toHaveAttribute('aria-modal', 'true')

            const close = within(panel).getByRole('button', { name: 'Cerrar' })
            const submit = within(panel).getByRole('button', { name: 'Crear y añadir otra' })

            submit.focus()
            await events.tab()
            expect(close).toHaveFocus()

            await events.tab({ shift: true })
            expect(submit).toHaveFocus()
        })

        it('Tab between middle fields is not diverted', async () => {
            const events = userEvent.setup()

            provide(table)
            render(<MapDetail id={MAP_ID} />)
            await events.click(screen.getByRole('button', { name: 'Nueva línea' }))
            await events.tab()

            expect(within(screen.getByRole('dialog')).getByRole('textbox', { name: /^Nombre corto/ })).toHaveFocus()
        })
    })

    it('when the panel opens it is brought into view whole', async () => {
        const events = userEvent.setup()
        const scroll = vi.fn()

        Element.prototype.scrollIntoView = scroll
        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Nueva línea' }))

        expect(scroll).toHaveBeenCalledWith({ block: 'nearest' })
        Reflect.deleteProperty(Element.prototype, 'scrollIntoView')
    })

    it('on desktop the panel is not modal and Tab goes its way', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Nueva línea' }))

        expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
        expect(screen.getByRole('complementary', { name: 'Nueva línea' })).not.toHaveAttribute('aria-modal')

        screen.getByRole('button', { name: 'Crear y añadir otra' }).focus()
        await events.tab()

        expect(screen.getByRole('complementary')).not.toContainElement(document.activeElement as HTMLElement)
    })

    it('create and add another saves the line, keeps the panel open and keeps type and colors', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Nueva línea' }))
        await events.type(screen.getByRole('textbox', { name: /^Identificador de la línea/ }), 'B1')
        await events.type(screen.getByRole('textbox', { name: /^Nombre corto/ }), 'B1')
        await events.selectOptions(screen.getByRole('combobox', { name: 'Tipo' }), 'BUS')
        await events.click(screen.getByRole('button', { name: 'Usar el rojo' }))
        await events.click(screen.getByRole('button', { name: 'Crear y añadir otra' }))

        await waitFor(() => expect(networkApi.createLine).toHaveBeenCalledWith(MAP_ID, expect.objectContaining({ externalId: 'B1', type: 'BUS' })))
        expect(reload).toHaveBeenCalled()
        expect(screen.getByRole('complementary', { name: 'Nueva línea' })).toBeInTheDocument()
        expect(screen.getByRole('textbox', { name: /^Identificador de la línea/ })).toHaveValue('')
        expect(screen.getByRole('combobox', { name: 'Tipo' })).toHaveValue('BUS')
        expect(screen.getAllByRole('textbox', { name: /Color de la placa/ })[0]).toHaveValue('C8102E')
    })

    it('when editing a line, adding another is not offered', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: /Editar la línea L1/ }))

        expect(screen.queryByRole('button', { name: 'Crear y añadir otra' })).not.toBeInTheDocument()
    })

    it('if something is typed, closing the panel asks before discarding it', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Nueva línea' }))
        await events.type(screen.getByRole('textbox', { name: /^Nombre corto/ }), 'X')
        await events.click(screen.getByRole('button', { name: 'Cerrar' }))

        const dialog = screen.getByRole('alertdialog', { name: '¿Descartar los cambios?' })

        await events.click(within(dialog).getByRole('button', { name: 'Cancelar' }))

        expect(screen.getByRole('complementary')).toBeInTheDocument()

        await events.keyboard('{Escape}')
        await events.click(within(screen.getByRole('alertdialog')).getByRole('button', { name: 'Descartar' }))

        expect(screen.queryByRole('complementary')).not.toBeInTheDocument()
    })

    it('editing without changes closes without asking', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: /Editar la línea L1/ }))
        await events.click(screen.getByRole('button', { name: 'Cerrar' }))

        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument()
        expect(screen.queryByRole('complementary')).not.toBeInTheDocument()
    })

    it('a common color fills the plate and the text, and is marked', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Nueva línea' }))

        const yellow = screen.getByRole('button', { name: 'Usar el amarillo' })

        expect(yellow).toHaveAttribute('aria-pressed', 'false')

        await events.click(yellow)

        expect(screen.getAllByRole('textbox', { name: /Color de la placa/ })[0]).toHaveValue('FFD400')
        expect(screen.getAllByRole('textbox', { name: /Color del texto/ })[0]).toHaveValue('121212')
        expect(yellow).toHaveAttribute('aria-pressed', 'true')
    })

    it('marks the row of the line being edited and the panel says which map it belongs to', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: /Editar la línea T2/ }))

        const rows = within(screen.getByRole('table', { name: 'Líneas del mapa' })).getAllByRole('row').slice(1)

        expect(rows[1]).toHaveAttribute('aria-current', 'true')
        expect(rows[0]).not.toHaveAttribute('aria-current')
        expect(within(rows[1]).getByText('En edición')).toBeInTheDocument()
        expect(within(rows[0]).queryByText('En edición')).not.toBeInTheDocument()
        expect(screen.getByText('En Metro de prueba')).toBeInTheDocument()
    })

    it('opening another line restarts the panel with the data of that line', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: /Editar la línea L1/ }))
        await events.click(screen.getByRole('button', { name: /Editar la línea T2/ }))

        expect(screen.getByRole('complementary', { name: 'Editar la línea T2' })).toBeInTheDocument()
        expect(screen.getByRole('textbox', { name: /^Nombre corto/ })).toHaveValue('T2')
    })

    it('with something typed, opening another line asks first and goes to it only if it is discarded', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: /Editar la línea L1/ }))
        await events.type(screen.getByRole('textbox', { name: /^Nombre corto/ }), 'X')
        await events.click(screen.getByRole('button', { name: /Editar la línea L1/ }))

        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: /Editar la línea T2/ }))
        await events.click(within(screen.getByRole('alertdialog', { name: '¿Descartar los cambios?' })).getByRole('button', { name: 'Cancelar' }))

        expect(screen.getByRole('textbox', { name: /^Nombre corto/ })).toHaveValue('L1X')

        await events.click(screen.getByRole('button', { name: 'Nueva línea' }))
        await events.click(within(screen.getByRole('alertdialog')).getByRole('button', { name: 'Descartar' }))

        expect(screen.getByRole('complementary', { name: 'Nueva línea' })).toBeInTheDocument()
        expect(screen.getByRole('textbox', { name: /^Nombre corto/ })).toHaveValue('')
    })

    it('after adding a line, the focus is on the first field of the next one and closing does not ask', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Nueva línea' }))
        await events.type(screen.getByRole('textbox', { name: /^Identificador de la línea/ }), 'B1')
        await events.type(screen.getByRole('textbox', { name: /^Nombre corto/ }), 'B1')
        await events.selectOptions(screen.getByRole('combobox', { name: 'Tipo' }), 'BUS')
        await events.click(screen.getByRole('button', { name: 'Crear y añadir otra' }))

        await waitFor(() => expect(screen.getByRole('textbox', { name: /^Identificador de la línea/ })).toHaveFocus())

        await events.click(screen.getByRole('button', { name: 'Cerrar' }))

        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument()
        expect(screen.queryByRole('complementary')).not.toBeInTheDocument()
    })

    it.each([
        ['closes the panel if it is the one being edited', /Borrar la línea L1/, 0],
        ['leaves the panel of another line open', /Borrar la línea T2/, 1],
    ])('deleting a line %s', async (_case, name, panels) => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: /Editar la línea L1/ }))
        await events.click(screen.getByRole('button', { name }))
        await events.click(within(screen.getByRole('alertdialog')).getByRole('button', { name: 'Borrar línea' }))

        await waitFor(() => expect(reload).toHaveBeenCalled())
        expect(screen.queryAllByRole('complementary')).toHaveLength(panels)
    })

    it('deleting a line asks for confirmation, warns about the alerts and reloads', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: /Borrar la línea L1/ }))

        const dialog = screen.getByRole('alertdialog', { name: 'Borrar la línea L1' })

        expect(dialog).toHaveTextContent('Se borrará la línea «L1» de Metro de prueba.')
        expect(dialog).toHaveTextContent('Quien tenga esta línea en sus alertas o en incidencias ya publicadas dejará de ver su nombre.')
        expect(within(dialog).queryByRole('textbox')).not.toBeInTheDocument()

        await events.click(within(dialog).getByRole('button', { name: 'Borrar línea' }))

        await waitFor(() => expect(networkApi.deleteLine).toHaveBeenCalledWith(MAP_ID, 1))
        expect(reload).toHaveBeenCalled()
        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument()
    })

    it('cancelling the deletion of a line does nothing', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: /Borrar la línea L1/ }))
        await events.click(screen.getByRole('button', { name: 'Cancelar' }))

        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument()
        expect(networkApi.deleteLine).not.toHaveBeenCalled()
    })
})
