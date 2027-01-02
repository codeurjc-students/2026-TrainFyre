// @vitest-environment jsdom
import { act, cleanup, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Link, useLocation } from 'react-router'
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

/** Shows the current address with its query and fragment, to check that the token disappears. */
function Where() {
    const location = useLocation()

    return <output data-testid="where">{`${location.pathname}${location.search}${location.hash}`}</output>
}

function renderConfirmation(route: string) {
    return render(<><ConfirmEmail /><Where /></>, { route })
}

afterEach(() => {
    cleanup()
    logout('')
    vi.restoreAllMocks()
})

describe('email confirmation page', () => {
    it('confirms the email with the token of the link only once and removes it from the address', async () => {
        const confirm = vi.spyOn(api, 'confirmEmail').mockResolvedValue(undefined)

        renderConfirmation('/confirmar-correo#token=abc_DEF-123')

        expect(await screen.findByRole('heading', { name: 'Correo confirmado' })).toBeInTheDocument()
        expect(confirm).toHaveBeenCalledTimes(1)
        expect(confirm).toHaveBeenCalledWith('abc_DEF-123')
        expect(screen.getByTestId('where')).toHaveTextContent(/^\/confirmar-correo$/)
        expect(screen.getByRole('link', { name: 'Iniciar sesión' })).toHaveAttribute('href', '/acceso')
    })

    it('still opens the links of the emails of earlier versions, which have the token in the query', async () => {
        const confirm = vi.spyOn(api, 'confirmEmail').mockResolvedValue(undefined)

        renderConfirmation('/confirmar-correo?token=abc_DEF-123')

        expect(await screen.findByRole('heading', { name: 'Correo confirmado' })).toBeInTheDocument()
        expect(confirm).toHaveBeenCalledWith('abc_DEF-123')
        expect(screen.getByTestId('where')).toHaveTextContent(/^\/confirmar-correo$/)
    })

    it('opens another link in the same tab, where the browser does not load the page again', async () => {
        const confirm = vi.spyOn(api, 'confirmEmail').mockRejectedValueOnce(new ApiError(400, 'Revisa los datos.')).mockResolvedValue(undefined)
        render(<><ConfirmEmail /><Link to="/confirmar-correo#token=new">another link</Link></>, { route: '/confirmar-correo#token=old' })
        await screen.findByRole('heading', { name: 'Este enlace ya no sirve' })

        await userEvent.click(screen.getByRole('link', { name: 'another link' }))

        expect(await screen.findByRole('heading', { name: 'Correo confirmado' })).toBeInTheDocument()
        expect(confirm.mock.calls).toEqual([['old'], ['new']])
    })

    it('does not mix the answer of the first link with the one of the second', async () => {
        let rejectFirst: (reason: Error) => void = () => {}
        vi.spyOn(api, 'confirmEmail')
            .mockReturnValueOnce(new Promise((_, reject) => { rejectFirst = reject }))
            .mockResolvedValue(undefined)
        render(<><ConfirmEmail /><Link to="/confirmar-correo#token=new">another link</Link></>, { route: '/confirmar-correo#token=old' })
        await userEvent.click(screen.getByRole('link', { name: 'another link' }))
        await screen.findByRole('heading', { name: 'Correo confirmado' })

        await act(async () => rejectFirst(new ApiError(400, 'Revisa los datos.')))

        expect(screen.getByRole('heading', { name: 'Correo confirmado' })).toBeInTheDocument()
    })

    it('while it checks the link it says so and is busy', () => {
        vi.spyOn(api, 'confirmEmail').mockReturnValue(new Promise(() => {}))

        renderConfirmation('/confirmar-correo#token=abc')

        expect(screen.getByRole('heading', { name: 'Confirmando tu correo…' }).closest('section'))
            .toHaveAttribute('aria-busy', 'true')
    })

    it('with a session it leads to the account after confirming', async () => {
        publishSession({ id, token: 'token', deadline: Date.now() + 60_000, user: confirmed })
        vi.spyOn(api, 'confirmEmail').mockResolvedValue(undefined)

        renderConfirmation('/confirmar-correo#token=abc')

        expect(await screen.findByRole('link', { name: 'Ir a mi cuenta' })).toHaveAttribute('href', '/cuenta')
    })

    it.each([
        ['without a session', false, 'Iniciar sesión para pedir otro', '/acceso'],
        ['with a session', true, 'Pedir otro enlace desde mi cuenta', '/cuenta'],
    ])('explains a link that no longer works %s and offers to request another one', async (_case, signedIn, label, href) => {
        if (signedIn) publishSession({ id, token: 'token', deadline: Date.now() + 60_000, user: confirmed })
        vi.spyOn(api, 'confirmEmail').mockRejectedValue(new ApiError(400, 'Revisa los datos e inténtalo de nuevo.'))

        renderConfirmation('/confirmar-correo#token=caducado')

        expect(await screen.findByRole('heading', { name: 'Este enlace ya no sirve' })).toBeInTheDocument()
        expect(screen.getByText(/dura 24 horas/)).toBeInTheDocument()
        expect(screen.getByRole('link', { name: label })).toHaveAttribute('href', href)
        expect(screen.getByRole('link', { name: 'Crear una cuenta' })).toHaveAttribute('href', '/registro')
    })

    it('without a token it does not call the server and says that the link does not work', () => {
        const confirm = vi.spyOn(api, 'confirmEmail')

        renderConfirmation('/confirmar-correo')

        expect(screen.getByRole('heading', { name: 'Este enlace ya no sirve' })).toBeInTheDocument()
        expect(confirm).not.toHaveBeenCalled()
    })
})

describe('status of the email in the account', () => {
    it('shows nothing if the email is confirmed and waits for no change', () => {
        const { container } = render(<EmailStatus id="me" own user={confirmed} />)

        expect(container).toBeEmptyDOMElement()
    })

    it('asks to confirm a new account and sends the link to its email again', async () => {
        const resend = vi.spyOn(api, 'resendConfirmationEmail').mockResolvedValue(undefined)
        const user = userEvent.setup()

        render(<EmailStatus id="me" own user={{ ...confirmed, emailConfirmed: false }} />)

        expect(screen.getByText(/no recibirás avisos/)).toHaveTextContent(/borraremos la cuenta/)
        await user.click(screen.getByRole('button', { name: 'Reenviar enlace' }))

        expect(resend).toHaveBeenCalledWith('me')
        await waitFor(() => expect(getAuthState().notice).toBe('Te hemos enviado un enlace nuevo a pablo@trainfyre.test.'))
        expect(screen.getByRole('button', { name: 'Reenviar enlace' })).toBeEnabled()
    })

    it('says that alerts still go to the current email while the new one waits for confirmation', async () => {
        vi.spyOn(api, 'resendConfirmationEmail').mockResolvedValue(undefined)
        const user = userEvent.setup()

        render(<EmailStatus id="me" own user={{ ...confirmed, pendingEmail: 'nuevo@trainfyre.test' }} />)

        expect(screen.getByText(/nuevo@trainfyre\.test/)).toHaveTextContent(/siguen llegando a pablo@trainfyre\.test/)
        await user.click(screen.getByRole('button', { name: 'Reenviar enlace' }))
        await waitFor(() => expect(getAuthState().notice).toBe('Te hemos enviado un enlace nuevo a nuevo@trainfyre.test.'))
    })

    it('talks about that account to whoever manages another account', () => {
        render(<EmailStatus id={id} own={false} user={{ ...confirmed, emailConfirmed: false }} />)

        expect(screen.getByText(/Esta cuenta aún no ha confirmado su correo/)).toBeInTheDocument()
    })

    it('says that the link could not be sent again and lets it be tried again', async () => {
        vi.spyOn(api, 'resendConfirmationEmail').mockRejectedValue(new ApiError(400, 'Revisa los datos e inténtalo de nuevo.'))
        const user = userEvent.setup()

        render(<EmailStatus id="me" own user={{ ...confirmed, emailConfirmed: false }} />)
        await user.click(screen.getByRole('button', { name: 'Reenviar enlace' }))

        await waitFor(() => expect(getAuthState().notice).toBe('Revisa los datos e inténtalo de nuevo.'))
        expect(getAuthState().success).toBe(false)
        expect(screen.getByRole('button', { name: 'Reenviar enlace' })).toBeEnabled()
    })
})

describe('change of email from the account', () => {
    it('is not sent without the current password', async () => {
        const update = vi.spyOn(api, 'updateUser')
        const user = userEvent.setup()
        render(<AccountForm id={id} own user={confirmed} onSaved={vi.fn()} />)

        await user.type(screen.getByLabelText('Nueva contraseña'), 'una-contraseña-larga')
        await user.click(screen.getByRole('button', { name: 'Guardar cambios' }))

        expect(screen.getByLabelText('Contraseña actual')).toBeInvalid()
        expect(update).not.toHaveBeenCalled()
    })

    it.each([
        ['a new email', 'nuevo@trainfyre.test', { email: 'nuevo@trainfyre.test' }, 'Te hemos enviado un enlace a nuevo@trainfyre.test para confirmarlo. Hasta entonces seguimos usando tu correo actual.'],
        ['only the password', 'pablo@trainfyre.test', { password: 'una-contraseña-larga' }, 'Datos de la cuenta actualizados.'],
    ])('on saving %s it sends the current password too and says so', async (_case, email, changes, notice) => {
        const update = vi.spyOn(api, 'updateUser').mockResolvedValue(undefined)
        const user = userEvent.setup()
        render(<AccountForm id={id} own={false} user={confirmed} onSaved={vi.fn()} />)

        const field = screen.getByRole('textbox', { name: 'Correo electrónico' })
        await user.clear(field)
        await user.type(field, email)
        if (email === confirmed.email) await user.type(screen.getByLabelText('Nueva contraseña'), 'una-contraseña-larga')
        await user.type(screen.getByLabelText('Contraseña actual'), 'la-de-siempre')
        await user.click(screen.getByRole('button', { name: 'Guardar cambios' }))

        await waitFor(() => expect(getAuthState().notice).toBe(notice))
        expect(update).toHaveBeenCalledWith(id, { ...changes, currentPassword: 'la-de-siempre' })
    })
})
