// @vitest-environment jsdom
import { cleanup, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { logout } from '../../src/api'
import { publishSession } from '../../src/api/session'
import { AppRoutes } from '../../src/Routes'
import { render } from './render'

import type { SourceStatus } from '../../src/model'

const fetchMock = vi.fn()

const ago = (minutes: number) => new Date(Date.now() - minutes * 60_000).toISOString()
const source = (changes: Partial<SourceStatus>): SourceStatus =>
    ({ provider: 'renfe', kind: 'ALERTS', lastReadAt: ago(0), lastErrorAt: null, lastError: null, validUntil: null, ...changes })

const answer = (sources: SourceStatus[]) => fetchMock.mockImplementation(async () => new Response(JSON.stringify(sources)))
const open = () => render(<AppRoutes />, { route: '/admin/fuentes' })

function signInAs(role: 'USER' | 'ADMIN') {
    publishSession({
        id: '00000000-0000-4000-8000-000000000001',
        token: 'token',
        deadline: Date.now() + 60_000,
        user: { email: 'admin@trainfyre.test', roles: [role], alertSubscriptions: [] },
    })
}

beforeEach(() => {
    vi.stubGlobal('fetch', fetchMock)
    signInAs('ADMIN')
})

afterEach(() => {
    cleanup()
    logout('')
    fetchMock.mockReset()
    vi.unstubAllGlobals()
})

describe('state of the sources', () => {
    it('says with a word how each source of each provider is, and why', async () => {
        answer([
            source({ provider: 'metro-madrid', kind: 'TIMETABLE', validUntil: '2026-05-27' }),
            source({}),
            source({ kind: 'VEHICLE_POSITIONS', lastReadAt: ago(23), lastErrorAt: ago(0), lastError: 'UNREACHABLE' }),
        ])
        open()

        expect(await screen.findByRole('heading', { name: 'Falla 1 fuente y hay otra por revisar' })).toBeInTheDocument()
        expect(screen.getAllByRole('heading', { level: 3 }).map(heading => heading.textContent)).toEqual(['Renfe Cercanías', 'Metro de Madrid'])

        const [positions, alerts, timetable] = screen.getAllByRole('listitem')
        expect(positions).toHaveTextContent(/Posiciones.*Falla.*Leída hace 23 min.*El proveedor no responde\. Último intento: hoy a las/)
        expect(alerts).toHaveTextContent(/Incidencias.*Al día.*Leída ahora mismo$/)
        expect(timetable).toHaveTextContent(/Mapas y horarios.*Revisar.*Caducó el 27 may/)
    })

    it('requests them with the session and is in the menu of the administration', async () => {
        answer([source({})])
        open()

        expect(await screen.findByRole('heading', { name: 'Todas las fuentes están al día' })).toBeInTheDocument()
        expect(fetchMock.mock.calls[0][0]).toBe('https://api.test/api/v2/sources')
        expect(fetchMock.mock.calls[0][1].headers).toMatchObject({ Authorization: 'Bearer token' })

        const menu = screen.getByRole('navigation', { name: 'Secciones de administración' })
        expect(within(menu).getByRole('link', { name: 'Fuentes' })).toHaveAttribute('aria-current', 'page')
    })

    it('only requests them again if it is asked to', async () => {
        answer([source({})])
        open()
        await screen.findByRole('heading', { name: 'Todas las fuentes están al día' })
        expect(fetchMock).toHaveBeenCalledTimes(1)

        answer([source({ lastReadAt: ago(30) })])
        await userEvent.click(screen.getByRole('button', { name: 'Actualizar' }))

        expect(await screen.findByRole('heading', { name: 'Falla 1 fuente' })).toBeInTheDocument()
    })

    it('offers to retry if they cannot be loaded', async () => {
        fetchMock.mockImplementation(async () => new Response('', { status: 500 }))
        open()

        expect(screen.getByText('Cargando las fuentes…')).toBeInTheDocument()

        const retry = await screen.findByRole('button', { name: 'Volver a cargar' })
        answer([source({})])
        await userEvent.click(retry)

        expect(await screen.findByRole('heading', { name: 'Todas las fuentes están al día' })).toBeInTheDocument()
    })

    it('does not request them for whoever is not an administrator', () => {
        signInAs('USER')
        open()

        expect(screen.queryByRole('heading', { name: 'Fuentes de datos' })).not.toBeInTheDocument()
        expect(fetchMock).not.toHaveBeenCalled()
    })
})
