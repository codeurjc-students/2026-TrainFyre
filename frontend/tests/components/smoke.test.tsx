// @vitest-environment jsdom
import { cleanup, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { AppRoutes } from '../../src/Routes'
import App from '../../src/App'
import { Field } from '../../src/components/Field'
import { Heading } from '../../src/components/Heading'
import { Notice } from '../../src/components/Notice'
import { Retry } from '../../src/components/Retry'
import { SiteFooter } from '../../src/components/SiteFooter'
import { SiteHeader } from '../../src/components/SiteHeader'
import { api, getAuthState, logout, notify } from '../../src/api'
import { Require } from '../../src/components/Require'
import { ErrorBoundary } from '../../src/components/ErrorBoundary'
import { publishSession } from '../../src/api/session'
import { Home } from '../../src/pages/Home'
import { ErrorPage } from '../../src/pages/ErrorPage'
import { IncidenceFilters } from '../../src/pages/incidences/IncidenceFilters'
import { IncidenceTable } from '../../src/pages/incidences/IncidenceTable'
import { emptyFilters } from '../../src/model'
import { render } from './render'

const user = {
    email: 'admin@trainfyre.test',
    roles: ['ADMIN' as const],
    alertSubscriptions: [],
}

const incidence = {
    id: '00000000-0000-4000-8000-000000000001',
    affectedNetwork: { provider: 'renfe', mapExternalId: 'map-1', lineExternalIds: ['C4'] },
    occurrence: { timestamp: '2026-11-03T12:00:00Z', duration: 'PT15M' },
    description: { name: 'Mantenimiento', summary: 'Trabajos en la vía' },
    classification: { severity: 'LOW' as const, cause: 'MAINTENANCE' as const },
}

beforeEach(() => {
    // The authenticated header requests the avatar; touching the network is avoided.
    vi.spyOn(api, 'avatar').mockResolvedValue(null)
})

afterEach(() => {
    cleanup()
    logout('')
})

describe('presentation components and public routes', () => {
    it('shows the error page when a component fails unexpectedly', () => {
        const error = new Error('fallo de prueba')
        const errorSpy = vi.spyOn(console, 'error').mockImplementation(() => {})

        function BrokenComponent(): never {
            throw error
        }

        render(
            <ErrorBoundary>
                <BrokenComponent />
            </ErrorBoundary>,
        )

        expect(screen.getByRole('heading', { name: 'Algo no ha salido bien' })).toBeInTheDocument()
        expect(errorSpy).toHaveBeenCalledWith(
            'Error inesperado al renderizar la página.',
            error,
            expect.anything(),
        )
    })

    it('renders the children when there are no errors and allows reloading from the error page', async () => {
        const user = userEvent.setup()
        const reload = vi.fn()
        vi.stubGlobal('location', { reload })

        render(
            <ErrorBoundary>
                <p>Contenido correcto</p>
            </ErrorBoundary>,
        )

        expect(screen.getByText('Contenido correcto')).toBeInTheDocument()

        render(<ErrorPage />)
        await user.click(screen.getByRole('button', { name: 'Recargar página' }))

        expect(reload).toHaveBeenCalledOnce()
        expect(screen.getByRole('link', { name: 'Volver al inicio' })).toHaveAttribute('href', '/')
    })

    it('mounts the application and updates the title of the route', () => {
        vi.stubGlobal('scrollTo', vi.fn())
        const focus = vi.spyOn(HTMLElement.prototype, 'focus')
        render(<App />)

        // Focus goes to the content without scrolling the page: the header does not disappear on load.
        expect(screen.getByRole('main')).toHaveFocus()
        expect(focus).toHaveBeenCalledWith({ preventScroll: true })
        focus.mockRestore()
        expect(screen.getByRole('main')).toBeInTheDocument()
        expect(document.title).toBe('Incidencias del transporte público hoy · TrainFyre')
        expect(screen.getByRole('link', { name: 'Saltar al contenido' })).toBeInTheDocument()
    })

    it('closes global notices and moves the focus to the content', async () => {
        const user = userEvent.setup()

        render(<App />)
        const main = screen.getByRole('main')

        publishSession({
            id: '00000000-0000-4000-8000-000000000001',
            token: 'token',
            deadline: Date.now() + 60_000,
            user: { email: 'user@trainfyre.test', roles: ['USER'], alertSubscriptions: [] },
        })
        notify('Aviso de prueba')

        await screen.findByText('Aviso de prueba')
        await user.click(screen.getByRole('button', { name: 'Cerrar aviso' }))
        expect(screen.queryByText('Aviso de prueba')).not.toBeInTheDocument()

        await user.click(screen.getByRole('link', { name: 'Saltar al contenido' }))
        expect(main).toHaveFocus()
    })

    it('keeps the session in the tab and removes it on signing out', () => {
        publishSession({
            id: '00000000-0000-4000-8000-000000000001',
            token: 'token',
            deadline: Date.now() + 60_000,
            user: { email: 'user@trainfyre.test', roles: ['USER'], alertSubscriptions: [] },
        })

        expect(sessionStorage.getItem('trainfyre.session')).toContain('"token":"token"')

        logout('')

        expect(sessionStorage.getItem('trainfyre.session')).toBeNull()
    })

    it('renders basic components and their variants', () => {
        render(
            <>
                <Field label="Nombre" hint="Ayuda"><input /></Field>
                <Heading title="Título" actions={<button>Acción</button>}>Descripción</Heading>
                <Notice>Correcto</Notice>
                <Notice error>Error</Notice>
                <Retry error="Fallo" retry={() => {}} />
                <SiteFooter />
            </>,
        )

        expect(screen.getByText('Nombre')).toBeInTheDocument()
        expect(screen.getByText('Ayuda')).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Título' })).toBeInTheDocument()
        expect(screen.getAllByRole('alert').map(alert => alert.textContent)).toEqual([
            'Error',
            'Fallo',
        ])
        expect(screen.getByRole('button', { name: 'Volver a cargar' })).toBeInTheDocument()
        expect(screen.getByText(/Información para moverte mejor/)).toBeInTheDocument()
    })

    it('renders the header for a visitor', () => {
        render(<SiteHeader />)

        expect(screen.getByRole('link', { name: 'TrainFyre, inicio' })).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Acceder' })).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: 'Salir' })).not.toBeInTheDocument()
    })

    it.each(['/acceso', '/registro'])('on %s it does not offer «Acceder», which would lead to where one already is', route => {
        render(<SiteHeader />, { route })

        expect(screen.queryByRole('link', { name: 'Acceder' })).not.toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'TrainFyre, inicio' })).toBeInTheDocument()
    })

    it('renders signed-in states, filters and the incidence table', () => {
        publishSession({
            id: '00000000-0000-4000-8000-000000000001',
            token: 'token',
            deadline: Date.now() + 60_000,
            user,
        })

        render(
            <>
                <SiteHeader />
                <Require><Home /></Require>
                <Require admin><Home /></Require>
                <IncidenceFilters
                    filters={emptyFilters}
                    onChange={() => {}}
                    onClear={() => {}}
                />
                <IncidenceTable
                    rows={[incidence]}
                    total={1}
                    filteredCount={1}
                    page={0}
                    lastPage={0}
                    onPageChange={() => {}}
                />
            </>,
        )

        expect(getAuthState().session?.user.email).toBe('admin@trainfyre.test')
        expect(screen.getByRole('button', { name: 'Salir' })).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Administración' })).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Mantenimiento' })).toBeInTheDocument()
        expect(screen.getByText('Mapa map-1')).toBeInTheDocument()
    })

    it.each([
        ['/acceso', 'Qué bueno verte de nuevo.'],
        ['/registro', 'Tu próximo viaje empieza aquí.'],
        ['/ruta-inexistente', 'Página no encontrada'],
        ['/incidencias/incorrecto', 'Página no encontrada'],
    ])('resolves the public route %s', (path, text) => {
        render(<AppRoutes />, { route: path })

        expect(screen.getByText(text, { exact: false })).toBeInTheDocument()
    })
})
