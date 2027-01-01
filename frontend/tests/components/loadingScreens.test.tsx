// @vitest-environment jsdom
import { cleanup, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { logout } from '../../src/api'
import { publishSession } from '../../src/api/session'
import { useResource } from '../../src/hooks/useResource'
import { IncidencePage } from '../../src/pages/incidences/IncidencePage'
import { UserPage } from '../../src/pages/account/UserPage'
import { render } from './render'

import type { Incidence } from '../../src/model'

vi.mock('../../src/hooks/useResource', () => ({ useResource: vi.fn() }))

const resource = vi.mocked(useResource)
const id = '00000000-0000-4000-8000-000000000001'

const incidence: Incidence = {
    id,
    affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['101', '102'] },
    occurrence: { timestamp: '2026-11-03T12:00:00Z', duration: 'PT2H' },
    description: { name: 'Mantenimiento', summary: 'Trabajos programados' },
    classification: { severity: 'LOW', cause: 'MAINTENANCE' },
}

afterEach(() => {
    cleanup()
    logout('')
    resource.mockReset()
})

describe('incidence detail while it loads', () => {
    it('shows a skeleton of the panel and of the card with a loading notice', () => {
        resource.mockReturnValue({ data: undefined, error: '', loading: true, reload: vi.fn() })

        render(<IncidencePage id={id} />)

        expect(screen.getByText('Cargando incidencia…')).toBeInTheDocument()
        expect(screen.queryByRole('heading', { name: 'Qué está ocurriendo' })).not.toBeInTheDocument()
    })

    it('with the incidence already loaded, leaves placeholders for the name of the map, its affected part and the lines until they arrive', () => {
        resource.mockImplementation(((key: string) => ({
            data: key.startsWith('network') ? undefined : incidence,
            error: '',
            loading: key.startsWith('network'),
            reload: vi.fn(),
        })) as typeof useResource)

        const { container } = render(<IncidencePage id={id} />)

        expect(screen.getByRole('heading', { name: /Mantenimiento/ })).toBeInTheDocument()
        expect(screen.queryByText('Mapa 1')).not.toBeInTheDocument()
        expect(screen.queryByText(/Línea 101/)).not.toBeInTheDocument()
        expect(container.querySelectorAll('[class*="reserved"]')).toHaveLength(4)
    })

    it('when the names arrive, they take the place of the placeholders', () => {
        resource.mockImplementation(((key: string) => ({
            data: key.startsWith('network') ? [] : incidence,
            error: '',
            loading: false,
            reload: vi.fn(),
        })) as typeof useResource)

        const { container } = render(<IncidencePage id={id} />)

        expect(screen.getByText('Mapa 1')).toBeInTheDocument()
        expect(container.querySelectorAll('[class*="reserved"]')).toHaveLength(0)
    })
})

describe('account while it loads', () => {
    it('shows a skeleton with a loading notice', () => {
        publishSession({
            id,
            token: 'token',
            deadline: Date.now() + 60_000,
            user: { email: 'pablo@trainfyre.test', roles: ['USER'], alertSubscriptions: [] },
        })
        resource.mockReturnValue({ data: undefined, error: '', loading: true, reload: vi.fn() })

        render(<UserPage />)

        expect(screen.getByText('Cargando cuenta…')).toBeInTheDocument()
        expect(screen.queryByRole('heading', { name: 'Mi cuenta' })).not.toBeInTheDocument()
    })
})
