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

describe('rutas y menú de administración', () => {
    it('el submenú lleva a Usuarios y a Mapas y marca la sección actual', () => {
        render(<AdminNav />, { route: '/admin/mapas' })

        expect(screen.getByRole('link', { name: 'Mapas' })).toHaveAttribute('aria-current', 'page')
        expect(screen.getByRole('link', { name: 'Usuarios' })).not.toHaveAttribute('aria-current')
    })

    it('la pantalla de usuarios también lleva el submenú', () => {
        render(<AdminUsers />, { route: '/admin/usuarios' })

        expect(screen.getByRole('navigation', { name: 'Secciones de administración' })).toBeInTheDocument()
    })

    it('el menú principal marca Administración en cualquiera de sus secciones', () => {
        provide({})
        render(<SiteHeader />, { route: '/admin/mapas/nuevo' })

        expect(screen.getByRole('link', { name: 'Administración' })).toHaveAttribute('aria-current', 'page')

        cleanup()
        render(<SiteHeader />, { route: '/incidencias' })

        expect(screen.getByRole('link', { name: 'Administración' })).not.toHaveAttribute('aria-current')
    })

    it('la barra inferior suma la sección de administración como cuarta y la marca como activa', () => {
        provide({})
        render(<SiteHeader />, { route: '/admin/mapas' })

        const nav = screen.getByRole('navigation', { name: 'Navegación principal' })

        expect(nav.style.getPropertyValue('--count')).toBe('4')
        expect(nav.style.getPropertyValue('--index')).toBe('3')
        expect(nav).toHaveAttribute('data-active', 'true')
        expect(nav.querySelectorAll('svg')).toHaveLength(4)
    })

    it.each(['/admin/mapas', '/admin/mapas/nuevo', `/admin/mapas/${MAP_ID}`])('%s exige ser administrador', route => {
        signInAs(['USER'])
        provide({})

        render(<AppRoutes />, { route })

        expect(screen.getByRole('heading', { name: 'Acceso restringido' })).toBeInTheDocument()
    })

    it('una dirección de mapa que no es un UUID no existe', () => {
        provide({})

        render(<AppRoutes />, { route: '/admin/mapas/no-es-un-uuid' })

        expect(screen.queryByRole('heading', { name: 'Administrar mapas' })).not.toBeInTheDocument()
        expect(screen.getByRole('heading', { level: 1 })).toBeInTheDocument()
    })

    it('las tres pantallas están disponibles para un administrador', () => {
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

describe('lista de mapas', () => {
    const maps = Array.from({ length: 11 }, (_, index) => summary(index + 1))

    it('muestra un aviso de carga mientras llega el listado', () => {
        provide({}, { loading: ['map-summaries'] })

        render(<MapsAdmin />)

        expect(screen.getByText('Cargando los mapas…')).toBeInTheDocument()
        expect(screen.queryByRole('table')).not.toBeInTheDocument()
    })

    it('si falla, ofrece volver a cargar sin tirar la pantalla', async () => {
        const events = userEvent.setup()

        provide({}, { errors: { 'map-summaries': 'Sin conexión' } })
        render(<MapsAdmin />)

        expect(screen.getByRole('heading', { name: 'Administrar mapas' })).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalled()
    })

    it('sin mapas invita a crear el primero', () => {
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

    it('lista los mapas con su país, su origen y su zona horaria, y enlaza a cada uno', async () => {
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

    it('mientras siguen llegando mapas lo dice en la cuenta y en una nota', () => {
        provide({ 'map-summaries': maps.slice(0, 3) })

        render(<MapsAdmin />)

        expect(screen.getByText('3 hasta ahora')).toBeInTheDocument()
        expect(screen.getByText('Cargando más mapas… (3 hasta ahora)')).toBeInTheDocument()
    })

    it('un mapa sin país muestra una raya', () => {
        provide({ 'map-summaries': [{ ...summary(1), country: null }] })

        render(<MapsAdmin />)

        expect(within(screen.getByRole('table')).getAllByRole('cell')[1]).toHaveTextContent('—')
    })

    it('pagina de diez en diez', async () => {
        const events = userEvent.setup()

        provide({ 'map-summaries': maps })
        render(<MapsAdmin />)

        expect(screen.getByText('Página 1 de 2')).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Anterior' })).toBeDisabled()

        await events.click(screen.getByRole('button', { name: 'Siguiente' }))

        expect(screen.getByText('Página 2 de 2')).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Mapa 11' })).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Siguiente' })).toBeDisabled()

        await events.click(screen.getByRole('button', { name: 'Anterior' }))

        expect(screen.getByText('Página 1 de 2')).toBeInTheDocument()
    })

    it('el buscador abre el mapa elegido', async () => {
        const events = userEvent.setup()

        provide({ 'map-summaries': maps.slice(0, 3) })
        render(<><MapsAdmin /><Where /></>, { route: '/admin/mapas' })

        await events.type(screen.getByRole('combobox', { name: 'Mapa' }), 'Mapa 2')
        await events.click(screen.getByRole('option', { name: /Mapa 2/ }))

        expect(screen.getByTestId('where')).toHaveTextContent(`/admin/mapas/${maps[1].id}`)
    })

    it('el buscador no hace nada si se vacía la elección', async () => {
        const events = userEvent.setup()

        provide({ 'map-summaries': maps.slice(0, 3) })
        render(<><MapsAdmin /><Where /></>, { route: '/admin/mapas' })

        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.keyboard('{Escape}')

        expect(screen.getByTestId('where')).toHaveTextContent('/admin/mapas')
    })
})

describe('crear un mapa', () => {
    async function fillBasics(events: ReturnType<typeof userEvent.setup>) {
        await events.type(screen.getByRole('textbox', { name: 'Nombre' }), 'Metro nuevo')
        await events.type(screen.getByRole('combobox', { name: /^País/ }), 'España')
        await events.type(screen.getByRole('textbox', { name: 'Proveedor' }), 'prov')
        await events.type(screen.getByRole('textbox', { name: 'Identificador del mapa' }), '42')
    }

    it('sugiere la zona horaria del navegador y deja el origen editable', () => {
        render(<MapCreate />)

        expect(screen.getByRole('combobox', { name: /^Zona horaria/ })).toHaveValue(Intl.DateTimeFormat().resolvedOptions().timeZone)
        expect(screen.getByRole('textbox', { name: 'Proveedor' })).not.toHaveAttribute('readonly')
        expect(screen.queryByRole('button', { name: /Cambiar origen/ })).not.toBeInTheDocument()
        expect(screen.getByText('Cómo nombra este mapa tu fuente de datos. Las incidencias lo usan para encontrarlo.')).toBeInTheDocument()
    })

    it('crea el mapa y va a su detalle', async () => {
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

    it('añade y quita líneas iniciales y las envía con el mapa', async () => {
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

    it('al editar una de varias líneas iniciales no toca las demás', async () => {
        const events = userEvent.setup()

        render(<MapCreate />)
        await events.click(screen.getByRole('button', { name: 'Añadir una línea' }))
        await events.click(screen.getByRole('button', { name: 'Añadir una línea' }))

        const [first, second] = screen.getAllByRole('textbox', { name: /^Nombre corto/ })

        await events.type(second, 'T2')

        expect(first).toHaveValue('')
        expect(second).toHaveValue('T2')
    })

    it('explica qué falta antes de enviar nada', async () => {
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

    it('muestra el error del servidor, ya traducido, sin salir de la pantalla', async () => {
        const events = userEvent.setup()

        vi.mocked(networkApi.createMap).mockRejectedValue(new Error('Ya hay un mapa con ese proveedor y ese identificador.'))
        render(<MapCreate />)
        await fillBasics(events)
        await events.click(screen.getByRole('button', { name: 'Crear mapa' }))

        expect(await screen.findByText('Ya hay un mapa con ese proveedor y ese identificador.')).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Nuevo mapa' })).toBeInTheDocument()
    })

    it('si ya existe un mapa con ese origen, marca los dos campos y lo explica', async () => {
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

    it('otros errores no marcan el origen', async () => {
        const events = userEvent.setup()

        vi.mocked(networkApi.createMap).mockRejectedValue(new ApiError(500, 'Fallo'))
        render(<MapCreate />)
        await fillBasics(events)
        await events.click(screen.getByRole('button', { name: 'Crear mapa' }))

        await screen.findByText('Fallo')

        expect(screen.getByRole('textbox', { name: 'Proveedor' })).not.toHaveAttribute('aria-invalid')
    })

    it('si el servidor no devuelve un identificador válido, vuelve a la lista', async () => {
        const events = userEvent.setup()

        vi.mocked(networkApi.createMap).mockResolvedValue('no-uuid')
        render(<><MapCreate /><Where /></>, { route: '/admin/mapas/nuevo' })
        await fillBasics(events)
        await events.click(screen.getByRole('button', { name: 'Crear mapa' }))

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(/^\/admin\/mapas$/))
    })
})

describe('detalle de un mapa', () => {
    const table = { [`map:${MAP_ID}`]: detail }

    it('muestra un aviso de carga con un esqueleto y no la ficha', () => {
        provide({}, { loading: [`map:${MAP_ID}`] })

        render(<MapDetail id={MAP_ID} />)

        expect(screen.getByText('Cargando el mapa…')).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: 'Borrar mapa' })).not.toBeInTheDocument()
    })

    it('si falla, ofrece volver a cargar y deja el submenú', async () => {
        const events = userEvent.setup()

        provide({}, { errors: { [`map:${MAP_ID}`]: 'No se pudo cargar' } })
        render(<MapDetail id={MAP_ID} />)

        expect(screen.getByRole('navigation', { name: 'Secciones de administración' })).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(reload).toHaveBeenCalled()
    })

    it('muestra los datos del mapa, su web y un hueco reservado para las imágenes', () => {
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

    it('un mapa sin web ni país muestra rayas', () => {
        provide({ [`map:${MAP_ID}`]: { ...detail, website: null, country: null } })

        render(<MapDetail id={MAP_ID} />)

        expect(screen.getAllByText('—').length).toBeGreaterThanOrEqual(2)
        expect(screen.queryByRole('link', { name: /metro.example/ })).not.toBeInTheDocument()
    })

    it('edita los datos con el origen bloqueado hasta pedir cambiarlo', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Editar datos' }))

        expect(screen.getByRole('textbox', { name: 'Proveedor' })).toHaveAttribute('readonly')
        expect(screen.queryByText(/dejarán de encontrarlo/)).not.toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Cambiar origen (avanzado)' }))

        expect(screen.getByRole('textbox', { name: 'Proveedor' })).not.toHaveAttribute('readonly')
        expect(screen.getByText('Las incidencias y las suscripciones que apuntan a este origen dejarán de encontrarlo.')).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: 'Cambiar origen (avanzado)' })).not.toBeInTheDocument()
    })

    it('guarda los datos editados y recarga el mapa', async () => {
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

    it('un mapa sin web ni país se guarda sin ellos', async () => {
        const events = userEvent.setup()

        provide({ [`map:${MAP_ID}`]: { ...detail, website: null, country: null } })
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Editar datos' }))
        await events.click(screen.getByRole('button', { name: 'Guardar datos' }))

        await waitFor(() => expect(networkApi.updateMap).toHaveBeenCalledWith(MAP_ID, expect.objectContaining({ country: null, website: null })))
    })

    it('al editar, guardar va antes que cancelar y un conflicto de origen marca los campos', async () => {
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

    it('cancelar la edición deja los datos como estaban', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Editar datos' }))
        await events.click(screen.getByRole('button', { name: 'Cancelar' }))

        expect(networkApi.updateMap).not.toHaveBeenCalled()
        expect(screen.getByRole('button', { name: 'Editar datos' })).toBeInTheDocument()
    })

    it('muestra el error al guardar sin salir de la edición', async () => {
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

describe('borrar un mapa', () => {
    const table = { [`map:${MAP_ID}`]: detail }

    async function openDialog(events: ReturnType<typeof userEvent.setup>) {
        render(<><MapDetail id={MAP_ID} /><Where /></>, { route: `/admin/mapas/${MAP_ID}` })
        await events.click(screen.getByRole('button', { name: 'Borrar mapa' }))

        return screen.getByRole('alertdialog', { name: 'Borrar el mapa' })
    }

    it('dice qué se pierde y no deja confirmar hasta escribir el nombre', async () => {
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

    it('confirmar borra el mapa y vuelve a la lista', async () => {
        const events = userEvent.setup()

        provide(table)

        const dialog = await openDialog(events)

        await events.type(within(dialog).getByRole('textbox'), 'Metro de prueba')
        await events.click(within(dialog).getByRole('button', { name: 'Borrar mapa' }))

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(/^\/admin\/mapas$/))
        expect(networkApi.deleteMap).toHaveBeenCalledWith(MAP_ID)
    })

    it('cancelar cierra el diálogo sin borrar', async () => {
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
    ])('con %i líneas lo dice con las palabras justas', async (count, text) => {
        const events = userEvent.setup()

        provide({ [`map:${MAP_ID}`]: { ...detail, lines: lines.slice(0, count) } })

        const dialog = await openDialog(events)

        expect(dialog).toHaveTextContent(text)
    })

    it('si el servidor lo rechaza, muestra el motivo y no sale', async () => {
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

describe('líneas de un mapa', () => {
    const table = { [`map:${MAP_ID}`]: detail }

    it('las lista con su placa, su nombre, su tipo y las acciones', () => {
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

    it('una línea sin nombre largo muestra su nombre corto', () => {
        provide({ [`map:${MAP_ID}`]: { ...detail, lines: [line(3, 'X3', '')] } })

        render(<MapDetail id={MAP_ID} />)

        expect(within(screen.getByRole('table', { name: 'Líneas del mapa' })).getAllByRole('cell')[1]).toHaveTextContent('X3')
    })

    it('filtra por nombre, identificador o tipo, y avisa si ninguna coincide', async () => {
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

    it('un mapa sin líneas invita a añadir la primera', async () => {
        const events = userEvent.setup()

        provide({ [`map:${MAP_ID}`]: { ...detail, lines: [] } })
        render(<MapDetail id={MAP_ID} />)

        expect(screen.getByRole('heading', { name: 'Este mapa no tiene líneas todavía' })).toBeInTheDocument()
        expect(screen.queryByRole('searchbox')).not.toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Añadir línea' }))

        expect(screen.getByRole('complementary', { name: 'Nueva línea' })).toBeInTheDocument()
    })

    it('crea una línea desde el panel, lo cierra y recarga el mapa', async () => {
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

    it('edita una línea con sus datos y envía solo lo que cambió', async () => {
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

    it('con un color a medias deja enviar y explica qué falla', async () => {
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

    it('muestra el error del servidor al guardar una línea y no cierra el panel', async () => {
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

    it('el panel se cierra con el botón y con Escape, y devuelve el foco', async () => {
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

    describe('en pantalla estrecha', () => {
        beforeEach(() => {
            vi.stubGlobal('matchMedia', (query: string) => ({ matches: true, media: query, addEventListener: vi.fn(), removeEventListener: vi.fn() }))
        })

        afterEach(() => vi.unstubAllGlobals())

        it('el panel es un diálogo modal y atrapa el foco con Tab y Mayús+Tab', async () => {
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

        it('Tab entre campos intermedios no se desvía', async () => {
            const events = userEvent.setup()

            provide(table)
            render(<MapDetail id={MAP_ID} />)
            await events.click(screen.getByRole('button', { name: 'Nueva línea' }))
            await events.tab()

            expect(within(screen.getByRole('dialog')).getByRole('textbox', { name: /^Nombre corto/ })).toHaveFocus()
        })
    })

    it('al abrirse el panel se trae a la vista entero', async () => {
        const events = userEvent.setup()
        const scroll = vi.fn()

        Element.prototype.scrollIntoView = scroll
        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: 'Nueva línea' }))

        expect(scroll).toHaveBeenCalledWith({ block: 'nearest' })
        Reflect.deleteProperty(Element.prototype, 'scrollIntoView')
    })

    it('en escritorio el panel no es modal y Tab sigue su camino', async () => {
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

    it('crear y añadir otra guarda la línea, mantiene el panel abierto y conserva tipo y colores', async () => {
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

    it('al editar una línea no se ofrece añadir otra', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: /Editar la línea L1/ }))

        expect(screen.queryByRole('button', { name: 'Crear y añadir otra' })).not.toBeInTheDocument()
    })

    it('si hay algo escrito, cerrar el panel pregunta antes de descartarlo', async () => {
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

    it('editar sin cambiar nada se cierra sin preguntar', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: /Editar la línea L1/ }))
        await events.click(screen.getByRole('button', { name: 'Cerrar' }))

        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument()
        expect(screen.queryByRole('complementary')).not.toBeInTheDocument()
    })

    it('un color habitual rellena la placa y el texto, y queda marcado', async () => {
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

    it('marca la fila de la línea que se edita y el panel dice a qué mapa pertenece', async () => {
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

    it('abrir otra línea reinicia el panel con los datos de esa línea', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: /Editar la línea L1/ }))
        await events.click(screen.getByRole('button', { name: /Editar la línea T2/ }))

        expect(screen.getByRole('complementary', { name: 'Editar la línea T2' })).toBeInTheDocument()
        expect(screen.getByRole('textbox', { name: /^Nombre corto/ })).toHaveValue('T2')
    })

    it('borrar una línea pide confirmación, avisa de las alertas y recarga', async () => {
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

    it('cancelar el borrado de una línea no hace nada', async () => {
        const events = userEvent.setup()

        provide(table)
        render(<MapDetail id={MAP_ID} />)
        await events.click(screen.getByRole('button', { name: /Borrar la línea L1/ }))
        await events.click(screen.getByRole('button', { name: 'Cancelar' }))

        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument()
        expect(networkApi.deleteLine).not.toHaveBeenCalled()
    })
})
