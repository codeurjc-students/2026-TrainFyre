// @vitest-environment jsdom
import { cleanup, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { Link, useLocation } from 'react-router'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { api, ApiError, getAuthState, logout } from '../../src/api'
import { publishSession } from '../../src/api/session'
import { AppRoutes } from '../../src/Routes'
import { render } from './render'

const LINK = '/nueva-contrasena#token=abc_DEF-123'
const PASSWORD = 'trenes-puntuales-2026'

/** Shows the current address with its query and fragment, to check that the token disappears. */
function Where() {
    const location = useLocation()

    return <output data-testid="where">{`${location.pathname}${location.search}${location.hash}`}</output>
}

/** Mounts the pages again in the same entry of the history, as the browser does on reloading. */
function Reloadable() {
    const [times, setTimes] = useState(0)

    return <><AppRoutes key={times} /><button onClick={() => setTimes(times + 1)}>reload</button></>
}

function open(route: string) {
    render(<><AppRoutes /><Where /></>, { route })

    return userEvent.setup()
}

async function choose(user: ReturnType<typeof userEvent.setup>, password = PASSWORD, repeated = password) {
    await user.type(screen.getByLabelText('Nueva contraseña'), password)
    await user.type(screen.getByLabelText('Repetir contraseña'), repeated)
    await user.click(screen.getByRole('button', { name: 'Cambiar contraseña' }))
}

afterEach(() => {
    cleanup()
    logout('')
    vi.restoreAllMocks()
})

describe('forgotten password', () => {
    it('is recovered from the sign-in page, and not from the sign-up', async () => {
        const user = open('/registro')
        expect(screen.queryByRole('link', { name: '¿Has olvidado tu contraseña?' })).not.toBeInTheDocument()

        await user.click(screen.getByRole('link', { name: 'Inicia sesión' }))
        await user.click(screen.getByRole('link', { name: '¿Has olvidado tu contraseña?' }))

        expect(screen.getByRole('heading', { level: 1, name: 'Recupera tu contraseña' })).toBeInTheDocument()
    })

    it('opens another link in the same tab, where the browser does not load the page again', async () => {
        const reset = vi.spyOn(api, 'resetPassword').mockRejectedValueOnce(new ApiError(400, 'Revisa los datos.')).mockResolvedValue(undefined)
        render(<><AppRoutes /><Link to="/nueva-contrasena#token=new">another link</Link></>, { route: '/nueva-contrasena?token=old' })
        const user = userEvent.setup()
        await choose(user)
        await screen.findByRole('heading', { name: 'Este enlace ya no sirve' })

        await user.click(screen.getByRole('link', { name: 'another link' }))
        await choose(user)

        await waitFor(() => expect(reset.mock.calls).toEqual([['old', PASSWORD], ['new', PASSWORD]]))
    })

    it('sends the link without telling whether the account exists, and lets one correct the address', async () => {
        const request = vi.spyOn(api, 'requestPasswordRecovery').mockResolvedValue(undefined)
        const user = open('/recuperar-contrasena')

        await user.type(screen.getByLabelText('Correo electrónico'), ' Pablo@trainfyre.test')
        await user.click(screen.getByRole('button', { name: 'Enviar enlace' }))

        expect(await screen.findByText(/Si hay una cuenta con pablo@trainfyre\.test, te hemos enviado un enlace\. Dura 30 minutos y sirve una sola vez\./)).toHaveAttribute('role', 'status')
        expect(request).toHaveBeenCalledWith('pablo@trainfyre.test')
        expect(screen.getByRole('button', { name: 'Enviar otro enlace' })).toBeEnabled()
        expect(screen.getByLabelText('Correo electrónico')).toBeEnabled()
    })

    it('says that the link could not be sent', async () => {
        vi.spyOn(api, 'requestPasswordRecovery').mockRejectedValue(new Error('Sin conexión.'))
        const user = open('/recuperar-contrasena')

        await user.type(screen.getByLabelText('Correo electrónico'), 'pablo@trainfyre.test')
        await user.click(screen.getByRole('button', { name: 'Enviar enlace' }))

        expect(await screen.findByRole('alert')).toHaveTextContent('Sin conexión.')
        expect(screen.queryByText(/te hemos enviado un enlace/)).not.toBeInTheDocument()
    })
})

describe('link of the recovery email', () => {
    it('changes the password, takes the token out of the address and leads to sign in', async () => {
        const reset = vi.spyOn(api, 'resetPassword').mockResolvedValue(undefined)
        const user = open(LINK)
        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(/^\/nueva-contrasena$/))

        await choose(user)

        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(/^\/acceso$/))
        expect(reset).toHaveBeenCalledWith('abc_DEF-123', PASSWORD)
        expect(getAuthState()).toMatchObject({ notice: 'Contraseña cambiada. Ya puedes iniciar sesión con ella.', success: true })
    })

    it('ends the session that was open in the tab, which the change leaves without use', async () => {
        vi.spyOn(api, 'resetPassword').mockResolvedValue(undefined)
        publishSession({ id: '1', token: 'token', deadline: Date.now() + 60_000, user: { email: 'pablo@trainfyre.test', alertSubscriptions: [] } })
        const user = open(LINK)

        await choose(user)

        await waitFor(() => expect(getAuthState().session).toBeNull())
    })

    it('asks for the same password twice', async () => {
        const reset = vi.spyOn(api, 'resetPassword')
        const user = open(LINK)

        await choose(user, PASSWORD, 'trenes-impuntuales-2026')

        expect(await screen.findByRole('alert')).toHaveTextContent('Las contraseñas no coinciden.')
        expect(reset).not.toHaveBeenCalled()
    })

    it('explains that it is no longer valid and offers another one', async () => {
        vi.spyOn(api, 'resetPassword').mockRejectedValue(new ApiError(400, 'x'))
        const user = open(LINK)

        await choose(user)

        expect(await screen.findByRole('heading', { name: 'Este enlace ya no sirve' })).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Pedir otro enlace' })).toHaveAttribute('href', '/recuperar-contrasena')
    })

    it('keeps the form when the failure is another one, to try again', async () => {
        vi.spyOn(api, 'resetPassword').mockRejectedValue(new ApiError(500, 'Algo ha fallado.'))
        const user = open(LINK)

        await choose(user)

        expect(await screen.findByRole('alert')).toHaveTextContent('Algo ha fallado.')
        expect(screen.getByLabelText('Nueva contraseña')).toHaveValue(PASSWORD)
    })

    it('goes on after reloading the page, although the token is no longer in the address', async () => {
        const reset = vi.spyOn(api, 'resetPassword').mockResolvedValue(undefined)
        const user = userEvent.setup()
        render(<><Reloadable /><Where /></>, { route: LINK })
        await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent(/^\/nueva-contrasena$/))

        await user.click(screen.getByRole('button', { name: 'reload' }))
        await choose(user)

        await waitFor(() => expect(reset).toHaveBeenCalledWith('abc_DEF-123', PASSWORD))
    })

    it('without a token is not valid either', () => {
        open('/nueva-contrasena')

        expect(screen.getByRole('heading', { name: 'Este enlace ya no sirve' })).toBeInTheDocument()
    })
})
