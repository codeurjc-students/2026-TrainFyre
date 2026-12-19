// @vitest-environment jsdom
import { cleanup, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'

import { logout } from '../../src/api'
import { publishSession } from '../../src/api/session'
import { SiteFooter } from '../../src/components/SiteFooter'
import { render } from './render'

afterEach(() => {
    cleanup()
    logout('')
})

const links = () => within(screen.getByRole('navigation', { name: 'Pie de página' }))
    .getAllByRole('link')
    .map(link => [link.textContent, link.getAttribute('href')])

describe('pie de página', () => {
    it('a un visitante le ofrece las secciones, acceder y crear cuenta', () => {
        render(<SiteFooter />)

        expect(links()).toEqual([
            ['Mi red', '/'],
            ['Incidencias', '/incidencias'],
            ['Estadísticas', '/estadisticas'],
            ['Acceder', '/acceso'],
            ['Crear cuenta', '/registro'],
        ])
        expect(screen.getByText(/Versión de prueba/)).toBeInTheDocument()
    })

    it('con sesión, en lugar de acceder lleva a la cuenta', () => {
        publishSession({
            id: '00000000-0000-4000-8000-000000000001',
            token: 'token',
            deadline: Date.now() + 60_000,
            user: { username: 'user', roles: ['USER'], alertSubscriptions: [] },
        })
        render(<SiteFooter />)

        expect(links().at(-1)).toEqual(['Tu cuenta', '/cuenta'])
        expect(screen.queryByRole('link', { name: 'Acceder' })).not.toBeInTheDocument()
    })
})
