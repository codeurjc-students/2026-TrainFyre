// @vitest-environment jsdom
import { cleanup, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useLocation } from 'react-router'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { api, getAuthState, logout } from '../../src/api'
import { ApiError } from '../../src/api/http'
import { publishSession } from '../../src/api/session'
import { ConfirmEmail } from '../../src/pages/ConfirmEmail'
import { AccountForm } from '../../src/pages/account/AccountForm'
import { EmailStatus } from '../../src/pages/account/EmailStatus'
import { render } from './render'

import type { UserDetails } from '../../src/model'

const id = '00000000-0000-4000-8000-000000000001'
const confirmed: UserDetails = { email: 'pablo@trainfyre.test', roles: ['USER'], alertSubscriptions: [], emailConfirmed: true, pendingEmail: null }

/** Muestra la dirección actual con su consulta, para comprobar que el token desaparece. */
function Where() {
    const location = useLocation()

    return <output data-testid="where">{`${location.pathname}${location.search}`}</output>
}

function renderConfirmation(route: string) {
    return render(<><ConfirmEmail /><Where /></>, { route })
}

afterEach(() => {
    cleanup()
    logout('')
    vi.restoreAllMocks()
})

describe('página de confirmación del correo', () => {
    it('confirma el correo con el token del enlace una sola vez y lo quita de la dirección', async () => {
        const confirm = vi.spyOn(api, 'confirmEmail').mockResolvedValue(undefined)

        renderConfirmation('/confirmar-correo?token=abc_DEF-123')

        expect(await screen.findByRole('heading', { name: 'Correo confirmado' })).toBeInTheDocument()
        expect(confirm).toHaveBeenCalledTimes(1)
        expect(confirm).toHaveBeenCalledWith('abc_DEF-123')
        expect(screen.getByTestId('where')).toHaveTextContent(/^\/confirmar-correo$/)
        expect(screen.getByRole('link', { name: 'Iniciar sesión' })).toHaveAttribute('href', '/acceso')
    })

    it('mientras comprueba el enlace lo dice y queda ocupada', () => {
        vi.spyOn(api, 'confirmEmail').mockReturnValue(new Promise(() => {}))

        renderConfirmation('/confirmar-correo?token=abc')

        expect(screen.getByRole('heading', { name: 'Confirmando tu correo…' }).closest('section'))
            .toHaveAttribute('aria-busy', 'true')
    })

    it('con sesión lleva a la cuenta tras confirmar', async () => {
        publishSession({ id, token: 'token', deadline: Date.now() + 60_000, user: confirmed })
        vi.spyOn(api, 'confirmEmail').mockResolvedValue(undefined)

        renderConfirmation('/confirmar-correo?token=abc')

        expect(await screen.findByRole('link', { name: 'Ir a mi cuenta' })).toHaveAttribute('href', '/cuenta')
    })

    it.each([
        ['sin sesión', false, 'Iniciar sesión para pedir otro', '/acceso'],
        ['con sesión', true, 'Pedir otro enlace desde mi cuenta', '/cuenta'],
    ])('explica un enlace que ya no sirve %s y ofrece pedir otro', async (_case, signedIn, label, href) => {
        if (signedIn) publishSession({ id, token: 'token', deadline: Date.now() + 60_000, user: confirmed })
        vi.spyOn(api, 'confirmEmail').mockRejectedValue(new ApiError(400, 'Revisa los datos e inténtalo de nuevo.'))

        renderConfirmation('/confirmar-correo?token=caducado')

        expect(await screen.findByRole('heading', { name: 'Este enlace ya no sirve' })).toBeInTheDocument()
        expect(screen.getByText(/dura 24 horas/)).toBeInTheDocument()
        expect(screen.getByRole('link', { name: label })).toHaveAttribute('href', href)
        expect(screen.getByRole('link', { name: 'Crear una cuenta' })).toHaveAttribute('href', '/registro')
    })

    it('sin token no llama al servidor y dice que el enlace no sirve', () => {
        const confirm = vi.spyOn(api, 'confirmEmail')

        renderConfirmation('/confirmar-correo')

        expect(screen.getByRole('heading', { name: 'Este enlace ya no sirve' })).toBeInTheDocument()
        expect(confirm).not.toHaveBeenCalled()
    })
})

describe('estado del correo en la cuenta', () => {
    it('no muestra nada si el correo está confirmado y no espera ningún cambio', () => {
        const { container } = render(<EmailStatus id="me" own user={confirmed} />)

        expect(container).toBeEmptyDOMElement()
    })

    it('pide confirmar una cuenta nueva y reenvía el enlace a su correo', async () => {
        const resend = vi.spyOn(api, 'resendConfirmationEmail').mockResolvedValue(undefined)
        const user = userEvent.setup()

        render(<EmailStatus id="me" own user={{ ...confirmed, emailConfirmed: false }} />)

        expect(screen.getByText(/no recibirás avisos/)).toHaveTextContent(/borraremos la cuenta/)
        await user.click(screen.getByRole('button', { name: 'Reenviar enlace' }))

        expect(resend).toHaveBeenCalledWith('me')
        await waitFor(() => expect(getAuthState().notice).toBe('Te hemos enviado un enlace nuevo a pablo@trainfyre.test.'))
        expect(screen.getByRole('button', { name: 'Reenviar enlace' })).toBeEnabled()
    })

    it('dice que los avisos siguen llegando al correo actual mientras el nuevo espera confirmación', async () => {
        vi.spyOn(api, 'resendConfirmationEmail').mockResolvedValue(undefined)
        const user = userEvent.setup()

        render(<EmailStatus id="me" own user={{ ...confirmed, pendingEmail: 'nuevo@trainfyre.test' }} />)

        expect(screen.getByText(/nuevo@trainfyre\.test/)).toHaveTextContent(/siguen llegando a pablo@trainfyre\.test/)
        await user.click(screen.getByRole('button', { name: 'Reenviar enlace' }))
        await waitFor(() => expect(getAuthState().notice).toBe('Te hemos enviado un enlace nuevo a nuevo@trainfyre.test.'))
    })

    it('a quien administra otra cuenta le habla de esa cuenta', () => {
        render(<EmailStatus id={id} own={false} user={{ ...confirmed, emailConfirmed: false }} />)

        expect(screen.getByText(/Esta cuenta aún no ha confirmado su correo/)).toBeInTheDocument()
    })

    it('avisa si no se pudo reenviar el enlace y deja volver a intentarlo', async () => {
        vi.spyOn(api, 'resendConfirmationEmail').mockRejectedValue(new ApiError(400, 'Revisa los datos e inténtalo de nuevo.'))
        const user = userEvent.setup()

        render(<EmailStatus id="me" own user={{ ...confirmed, emailConfirmed: false }} />)
        await user.click(screen.getByRole('button', { name: 'Reenviar enlace' }))

        await waitFor(() => expect(getAuthState().notice).toBe('Revisa los datos e inténtalo de nuevo.'))
        expect(getAuthState().success).toBe(false)
        expect(screen.getByRole('button', { name: 'Reenviar enlace' })).toBeEnabled()
    })
})

describe('cambio de correo desde la cuenta', () => {
    it.each([
        ['un correo nuevo', 'nuevo@trainfyre.test', 'Te hemos enviado un enlace a nuevo@trainfyre.test para confirmarlo. Hasta entonces seguimos usando tu correo actual.'],
        ['solo la contraseña', 'pablo@trainfyre.test', 'Datos de la cuenta actualizados.'],
    ])('al guardar %s lo dice', async (_case, email, notice) => {
        vi.spyOn(api, 'updateUser').mockResolvedValue(undefined)
        const user = userEvent.setup()
        render(<AccountForm id={id} own={false} user={confirmed} onSaved={vi.fn()} />)

        const field = screen.getByRole('textbox', { name: 'Correo electrónico' })
        await user.clear(field)
        await user.type(field, email)
        if (email === confirmed.email) await user.type(screen.getByLabelText('Nueva contraseña'), 'una-contraseña-larga')
        await user.click(screen.getByRole('button', { name: 'Guardar cambios' }))

        await waitFor(() => expect(getAuthState().notice).toBe(notice))
    })
})
