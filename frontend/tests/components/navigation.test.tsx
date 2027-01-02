// @vitest-environment jsdom
import { cleanup, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useLocation } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { api, login, logout } from '../../src/api'
import { publishSession } from '../../src/api/session'
import { SiteHeader } from '../../src/components/SiteHeader'
import { useResource } from '../../src/hooks/useResource'
import { AppRoutes } from '../../src/Routes'
import { Access } from '../../src/pages/Access'
import { AdminUsers } from '../../src/pages/AdminUsers'
import { AccountForm } from '../../src/pages/account/AccountForm'
import { DeleteAccount } from '../../src/pages/account/DeleteAccount'
import { IncidenceEditor } from '../../src/pages/incidences/IncidenceEditor'
import { IncidencePage } from '../../src/pages/incidences/IncidencePage'
import { render } from './render'
import { resourceData } from './resources'

import type { Incidence, UserDetails } from '../../src/model'

vi.mock('../../src/hooks/useResource', () => ({ useResource: vi.fn() }))
vi.mock('../../src/api', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api')>(),
    login: vi.fn(),
}))

const id = '00000000-0000-4000-8000-000000000001'
const user: UserDetails = { email: 'pablo@trainfyre.test', roles: ['ADMIN'], alertSubscriptions: [] }
const incidence: Incidence = {
    id,
    affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['101'] },
    occurrence: { timestamp: '2026-11-03T12:00:00Z', duration: 'PT15M' },
    description: { name: 'Mantenimiento', summary: 'Trabajos programados' },
    classification: { severity: 'LOW', cause: 'MAINTENANCE' },
}

/** Shows the current route to check where each action navigates to. */
function Where() {
    return <output data-testid="where">{useLocation().pathname}</output>
}

function signIn() {
    publishSession({ id, token: 'token', deadline: Date.now() + 60_000, user })
}

beforeEach(() => {
    vi.spyOn(api, 'avatar').mockResolvedValue(null)
    vi.mocked(useResource).mockImplementation(((key: string) => ({
        data: resourceData(key, undefined),
        error: '',
        loading: false,
        reload: vi.fn(),
    })) as typeof useResource)
})

afterEach(() => {
    cleanup()
    logout('')
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
})

describe('navigation after the actions', () => {
    it('opens an account by UUID and navigates after creating a user from administration', async () => {
        const events = userEvent.setup()
        vi.spyOn(api, 'register').mockResolvedValue(id)

        render(<><AdminUsers /><Where /></>, { route: '/admin/usuarios' })
        await events.type(screen.getByLabelText('UUID del usuario'), id)
        await events.click(screen.getByRole('button', { name: 'Abrir cuenta' }))

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(`/admin/usuarios/${id}`))

        cleanup()
        render(<><AdminUsers /><Where /></>, { route: '/admin/usuarios' })
        await events.type(screen.getAllByRole('textbox')[1], 'nuevo@trainfyre.test')
        await events.type(document.querySelector('input[name="password"]')!, 'contraseña-segura')
        await events.type(screen.getByLabelText('Repetir contraseña'), 'contraseña-segura')
        await events.click(screen.getByRole('button', { name: 'Crear usuario' }))

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(`/admin/usuarios/${id}`))
    })

    it('goes back to sign-in on changing the own password', async () => {
        const events = userEvent.setup()
        vi.spyOn(api, 'updateUser').mockResolvedValue(undefined)
        signIn()

        render(<><AccountForm id={id} own user={user} onSaved={() => {}} /><Where /></>, { route: '/cuenta' })
        await events.type(document.querySelector('input[name="password"]')!, 'otra-contraseña-segura')
        await events.type(screen.getByLabelText('Contraseña actual'), 'la-de-siempre')
        await events.click(screen.getByRole('button', { name: /Guardar/ }))

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent('/acceso'))
    })

    it.each([
        ['own', true, '/'],
        ['of someone else', false, '/admin/usuarios'],
    ])('navigates after deleting an account %s', async (_name, own, expected) => {
        const events = userEvent.setup()
        vi.spyOn(api, 'deleteUser').mockResolvedValue(undefined)

        render(
            <><DeleteAccount targetId={id} own={own} /><Where /></>,
            { route: '/cuenta' },
        )
        await events.type(screen.getByLabelText('Tu contraseña'), 'la-de-siempre')
        await events.dblClick(screen.getByRole('button', { name: /Eliminar/ }))

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(new RegExp(`^${expected}$`)))
    })

    it.each([
        ['creates and opens the detail', id, `/incidencias/${id}`],
        ['creates and goes back to the list if the identifier is not valid', 'no-uuid', '/incidencias'],
    ])('%s', async (_name, createdId, expected) => {
        const events = userEvent.setup()
        vi.spyOn(api, 'createIncidence').mockResolvedValue(createdId)

        render(<><IncidenceEditor /><Where /></>, { route: '/incidencias/nueva' })
        await events.type(screen.getByRole('textbox', { name: 'Nombre' }), 'Nueva')
        await events.type(screen.getByRole('textbox', { name: 'Descripción' }), 'Descripción')
        await events.type(screen.getByRole('textbox', { name: 'Proveedor' }), 'seed')
        await events.type(screen.getByRole('textbox', { name: 'ID externo del mapa' }), '1')
        await events.type(screen.getByRole('textbox', { name: /IDs externos de líneas/ }), '101')
        await events.click(screen.getByRole('button', { name: 'Crear incidencia' }))

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(new RegExp(`^${expected}$`)))
    })

    it('goes back to the detail after updating an incidence', async () => {
        const events = userEvent.setup()
        vi.spyOn(api, 'updateIncidence').mockResolvedValue(undefined)

        render(<><IncidenceEditor initial={incidence} /><Where /></>, { route: `/incidencias/${id}/editar` })
        await events.click(screen.getByRole('button', { name: 'Guardar incidencia' }))

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(`/incidencias/${id}`))
    })

    it('goes back to the list after deleting an incidence', async () => {
        const events = userEvent.setup()
        vi.spyOn(api, 'deleteIncidence').mockResolvedValue(undefined)
        vi.mocked(useResource).mockImplementation(((key: string) => ({
            data: resourceData(key, incidence),
            error: '',
            loading: false,
            reload: vi.fn(),
        })) as typeof useResource)
        signIn()

        render(<><IncidencePage id={id} /><Where /></>, { route: `/incidencias/${id}` })
        await events.dblClick(screen.getByRole('button', { name: 'Eliminar' }))

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(/^\/incidencias$/))
    })

    async function fillInAndSignIn(events: ReturnType<typeof userEvent.setup>) {
        vi.mocked(login).mockResolvedValue(undefined)
        await events.type(screen.getByLabelText('Correo electrónico'), 'pablo@trainfyre.test')
        await events.type(document.querySelector('input[name="password"]')!, 'contraseña-segura')
        await events.click(screen.getByRole('button', { name: 'Iniciar sesión' }))
    }

    it('opens the home page after signing in without coming from another one', async () => {
        const events = userEvent.setup()

        render(<><Access /><Where /></>, { route: '/acceso' })
        await fillInAndSignIn(events)

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(/^\/$/))
    })

    it.each([
        ['the page that asked for a session', '/cuenta', 'Iniciar sesión'],
        ['the page where the header was pressed', '/estadisticas', 'Acceder'],
    ])('goes back to %s after signing in, even after looking at the sign-up', async (_name, route, link) => {
        const events = userEvent.setup()

        render(<><SiteHeader /><AppRoutes /><Where /></>, { route })
        await events.click(screen.getByRole('link', { name: link }))
        await events.click(screen.getByRole('link', { name: 'Regístrate' }))
        await events.click(screen.getByRole('link', { name: 'Inicia sesión' }))
        await fillInAndSignIn(events)

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(route))
    })

    it('opens the account, to choose the lines, after signing up', async () => {
        const events = userEvent.setup()
        vi.mocked(login).mockResolvedValue(undefined)
        vi.spyOn(api, 'register').mockResolvedValue(id)

        render(<><Access register /><Where /></>, { route: '/registro' })
        await events.type(screen.getByLabelText('Correo electrónico'), 'pablo@trainfyre.test')
        await events.type(document.querySelector('input[name="password"]')!, 'contraseña-segura')
        await events.type(screen.getByLabelText('Repetir contraseña'), 'contraseña-segura')
        await events.click(screen.getByRole('button', { name: 'Crear cuenta y entrar' }))

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent('/cuenta'))
    })

    it('tells when the session ends in the terms of who uses it', () => {
        render(<Access />)

        expect(screen.getByText('Tu sesión se cierra al cerrar esta pestaña o tras un rato sin usar la web.')).toBeInTheDocument()
    })

    it('goes back to the home page on signing out from the header', async () => {
        const events = userEvent.setup()
        signIn()

        render(<><SiteHeader /><Where /></>, { route: '/cuenta' })
        await events.click(screen.getByRole('button', { name: 'Salir' }))

        expect(screen.getByTestId('where')).toHaveTextContent(/^\/$/)
    })
})

describe('protected routes', () => {
    it('offers a visitor to sign in on a route that requires it', () => {
        render(<AppRoutes />, { route: '/cuenta' })

        expect(screen.getByRole('link', { name: 'Iniciar sesión' })).toHaveAttribute('href', '/acceso')
    })

    it('denies the creation of incidences to a user without the administrator role', () => {
        publishSession({
            id,
            token: 'token',
            deadline: Date.now() + 60_000,
            user: { ...user, roles: ['USER'] },
        })

        render(<AppRoutes />, { route: '/incidencias/nueva' })

        expect(screen.getByRole('heading', { name: 'Acceso restringido' })).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Volver al inicio' })).toHaveAttribute('href', '/')
    })

    it('shows the form of a new incidence to an administrator', () => {
        signIn()

        render(<AppRoutes />, { route: '/incidencias/nueva' })

        expect(screen.getByRole('heading', { name: 'Nueva incidencia' })).toBeInTheDocument()
    })

    it('«/admin» leads to the first administration section instead of a page not found', () => {
        render(<><AppRoutes /><Where /></>, { route: '/admin' })

        expect(screen.getByTestId('where')).toHaveTextContent(/^\/admin\/usuarios$/)
        expect(screen.queryByText('Página no encontrada')).not.toBeInTheDocument()
    })
})
