// @vitest-environment jsdom
import { act, cleanup, screen } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'

import App from '../../src/App'
import { Notice } from '../../src/components/Notice'
import { getAuthState, logout, notify, notifySuccess } from '../../src/api'
import { render } from './render'

const check = (container: HTMLElement) => container.querySelector('svg')

describe('aviso de acción completada', () => {
    afterEach(() => {
        cleanup()
        act(() => notify(''))
    })

    it('traza una marca decorativa junto al texto y sigue anunciándose como estado', () => {
        const { container } = render(<Notice success>Mapa creado.</Notice>)

        expect(screen.getByRole('status')).toHaveTextContent('Mapa creado.')
        expect(check(container)).toHaveAttribute('aria-hidden', 'true')
        expect(container.querySelector('path')).toHaveAttribute('pathLength', '1')
    })

    it.each([
        ['un aviso informativo', <Notice key="info">La alerta no tiene cambios.</Notice>],
        ['un error, aunque se marque como éxito', <Notice key="error" error success>No se pudo guardar.</Notice>],
    ])('no lleva marca en %s', (_case, notice) => {
        const { container } = render(notice)

        expect(check(container)).toBeNull()
    })

    it('la sesión distingue los avisos de éxito de los informativos y del cierre de sesión', () => {
        notifySuccess('Alerta guardada.')
        expect(getAuthState()).toMatchObject({ notice: 'Alerta guardada.', success: true })

        notify('La alerta no tiene cambios.')
        expect(getAuthState()).toMatchObject({ notice: 'La alerta no tiene cambios.', success: false })

        notifySuccess('Cuenta eliminada.')
        logout()
        expect(getAuthState()).toMatchObject({ notice: 'Has cerrado la sesión.', success: false })
    })

    it('la aplicación marca el aviso global de éxito y lo quita si llega uno informativo', () => {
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
