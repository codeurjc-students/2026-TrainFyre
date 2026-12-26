// @vitest-environment jsdom
import { cleanup, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, useLocation } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { api, logout, publishSession } from '../../src/api'
import { IncidenceLink } from '../../src/components/IncidenceLink'
import { useResource } from '../../src/hooks/useResource'
import { FROM_APP } from '../../src/model'
import { AppRoutes } from '../../src/Routes'
import { resourceData } from './resources'

import type { Incidence } from '../../src/model'

vi.mock('../../src/hooks/useResource', () => ({ useResource: vi.fn() }))

const id = '00000000-0000-4000-8000-000000000001'
const DETAIL = `/incidencias/${id}`
const EDIT = `${DETAIL}/editar`
const LIST = '/incidencias?gravedad=LOW&pagina=2'

const incidence: Incidence = {
    id,
    affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['101'] },
    occurrence: { timestamp: '2026-11-03T12:00:00Z', duration: 'PT15M' },
    description: { name: 'Mantenimiento', summary: 'Trabajos programados' },
    classification: { severity: 'LOW', cause: 'MAINTENANCE' },
}

function Where() {
    const { pathname, search } = useLocation()

    return <output data-testid="where">{pathname + search}</output>
}

const where = () => screen.getByTestId('where')
const inside = (pathname: string) => ({ pathname, state: FROM_APP })

/** The app with this history, on its last page. */
function open(...history: (string | ReturnType<typeof inside>)[]) {
    render(<MemoryRouter initialEntries={history}><AppRoutes /><Where /></MemoryRouter>)
}

beforeEach(() => {
    vi.spyOn(api, 'avatar').mockResolvedValue(null)
    vi.mocked(useResource).mockImplementation(((key: string) => ({
        data: resourceData(key, incidence),
        error: '',
        loading: false,
        reload: vi.fn(),
    })) as typeof useResource)
    publishSession({ id, token: 'token', deadline: Date.now() + 60_000, user: { email: 'admin@trainfyre.test', roles: ['ADMIN'], alertSubscriptions: [] } })
})

afterEach(() => {
    cleanup()
    logout('')
    vi.restoreAllMocks()
})

describe('going back from an incidence', () => {
    it('returns to the page it was opened from, with its filters', async () => {
        open(LIST, inside(DETAIL))
        await userEvent.click(screen.getByRole('button', { name: '← Volver' }))

        await waitFor(() => expect(where()).toHaveTextContent(LIST))
        expect(screen.queryByRole('link', { name: '← Ver todas las incidencias' })).not.toBeInTheDocument()
    })

    it('offers all the incidences to whoever arrived by a shared link', () => {
        open(DETAIL)

        expect(screen.getByRole('link', { name: '← Ver todas las incidencias' })).toHaveAttribute('href', '/incidencias')
        expect(screen.queryByRole('button', { name: '← Volver' })).not.toBeInTheDocument()
    })

    it('is possible from any link to an incidence of the app', async () => {
        render(<MemoryRouter initialEntries={['/no-existe']}><IncidenceLink id={id}>Abrir</IncidenceLink><AppRoutes /><Where /></MemoryRouter>)
        await userEvent.click(screen.getByRole('link', { name: 'Abrir' }))
        await userEvent.click(screen.getByRole('button', { name: '← Volver' }))

        await waitFor(() => expect(where()).toHaveTextContent('/no-existe'))
    })

    it('after saving returns to the incidence, from which one still goes back to the list', async () => {
        vi.spyOn(api, 'updateIncidence').mockResolvedValue(undefined)

        open(LIST, inside(DETAIL))
        await userEvent.click(screen.getByRole('link', { name: 'Editar' }))
        await userEvent.click(screen.getByRole('button', { name: 'Guardar incidencia' }))
        await waitFor(() => expect(where()).toHaveTextContent(DETAIL))
        await userEvent.click(await screen.findByRole('button', { name: '← Volver' }))

        await waitFor(() => expect(where()).toHaveTextContent(LIST))
    })

    it('after deleting it returns to where it was opened from', async () => {
        vi.spyOn(api, 'deleteIncidence').mockResolvedValue(undefined)

        open('/no-existe', inside(DETAIL))
        await userEvent.dblClick(screen.getByRole('button', { name: 'Eliminar' }))

        await waitFor(() => expect(where()).toHaveTextContent('/no-existe'))
    })

    it('after saving a form opened by its address goes to the incidence', async () => {
        vi.spyOn(api, 'updateIncidence').mockResolvedValue(undefined)

        open(EDIT)
        await userEvent.click(screen.getByRole('button', { name: 'Guardar incidencia' }))

        await waitFor(() => expect(where()).toHaveTextContent(DETAIL))
        expect(where()).not.toHaveTextContent('editar')
    })
})
