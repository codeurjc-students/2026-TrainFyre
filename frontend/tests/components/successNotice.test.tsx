// @vitest-environment jsdom
import { act, cleanup, screen } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'

import App from '../../src/App'
import { Notice } from '../../src/components/Notice'
import { getAuthState, logout, notify, notifySuccess } from '../../src/api'
import { render } from './render'

const check = (container: HTMLElement) => container.querySelector('svg')

describe('notice of a completed action', () => {
    afterEach(() => {
        cleanup()
        act(() => notify(''))
    })

    it('draws a decorative mark next to the text and is still announced as a status', () => {
        const { container } = render(<Notice success>Mapa creado.</Notice>)

        expect(screen.getByRole('status')).toHaveTextContent('Mapa creado.')
        expect(check(container)).toHaveAttribute('aria-hidden', 'true')
        expect(container.querySelector('path')).toHaveAttribute('pathLength', '1')
    })

    it.each([
        ['an informational notice', <Notice key="info">La alerta no tiene cambios.</Notice>],
        ['an error, even if marked as success', <Notice key="error" error success>No se pudo guardar.</Notice>],
    ])('has no mark in %s', (_case, notice) => {
        const { container } = render(notice)

        expect(check(container)).toBeNull()
    })

    it('the session tells success notices from informational ones and from signing out', () => {
        notifySuccess('Alerta guardada.')
        expect(getAuthState()).toMatchObject({ notice: 'Alerta guardada.', success: true })

        notify('La alerta no tiene cambios.')
        expect(getAuthState()).toMatchObject({ notice: 'La alerta no tiene cambios.', success: false })

        notifySuccess('Cuenta eliminada.')
        logout()
        expect(getAuthState()).toMatchObject({ notice: 'Has cerrado la sesión.', success: false })
    })

    it('the application marks the global success notice and removes the mark if an informational one arrives', () => {
        const { container } = render(<App />)

        act(() => notifySuccess('Incidencia creada.'))
        expect(screen.getByText('Incidencia creada.')).toBeInTheDocument()
        // The success mark is the stroke that is drawn (pathLength 1); the closing cross does not count.
        expect(container.querySelector('main svg path[pathLength="1"]')).not.toBeNull()

        act(() => notify('Tu sesión ha caducado. Vuelve a iniciar sesión.'))
        expect(screen.getByText(/Tu sesión ha caducado/)).toBeInTheDocument()
        expect(container.querySelector('main svg path[pathLength="1"]')).toBeNull()
    })
})
