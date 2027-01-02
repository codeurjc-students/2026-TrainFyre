import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router'

import { api, ApiError, logout, notifySuccess } from '../api'
import { Form } from '../components/Form'
import { PasswordField } from '../components/PasswordField'
import { ButtonLink } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { linkToken, validateNewPassword } from '../model'
import shared from '../styles/shared.module.css'

const HTTP_BAD_REQUEST = 400

/**
 * The page that the link of the recovery email leads to: it chooses another password. The token goes from the
 * address bar to the state of the page: it does not travel to other pages, and it is still there after a reload, which
 * phones do on their own when one comes back from the password manager.
 */
export function ResetPassword() {
    const navigate = useNavigate()
    const location = useLocation()
    const inAddress = linkToken(location)
    const token = inAddress ?? (location.state as { token?: string } | null)?.token
    const [rejected, setRejected] = useState<string>()

    useEffect(() => {
        if (inAddress) navigate({ search: '', hash: '' }, { replace: true, state: { token: inAddress } })
    }, [inAddress, navigate])

    if (!token || token === rejected) {
        return (
            <Card as="section" narrow>
                <h1>Este enlace ya no sirve</h1>
                <p>Puede que haya caducado (dura 30 minutos), que ya lo hayas usado o que pidieras otro después.</p>
                <div className={shared.actions}>
                    <ButtonLink variant="primary" to="/recuperar-contrasena">Pedir otro enlace</ButtonLink>
                </div>
            </Card>
        )
    }

    const validToken = token

    async function submit(data: FormData) {
        const password = validateNewPassword(data)

        try {
            await api.resetPassword(validToken, password)
        } catch (error) {
            // The password has already been checked here, so what is not valid is the link.
            if (error instanceof ApiError && error.status === HTTP_BAD_REQUEST) {
                setRejected(validToken)
                return
            }

            throw error
        }

        // The change ends every session of the account, also the one that this tab could have.
        logout('')
        notifySuccess('Contraseña cambiada. Ya puedes iniciar sesión con ella.')
        navigate('/acceso', { replace: true })
    }

    return (
        <Card as="section" narrow>
            <h1>Elige una contraseña nueva</h1>
            <p>Al cambiarla se cerrarán las sesiones que tengas abiertas.</p>

            <Form label="Cambiar contraseña" onSubmit={submit}>
                <PasswordField
                    label="Nueva contraseña"
                    hint="Como máximo 128 caracteres."
                    name="password"
                    required
                    minLength={12}
                    maxLength={128}
                    autoComplete="new-password"
                    enterKeyHint="next"
                    progress="always"
                />
                <PasswordField
                    label="Repetir contraseña"
                    subject="repetición de la contraseña"
                    name="confirmation"
                    required
                    minLength={12}
                    maxLength={128}
                    autoComplete="new-password"
                    enterKeyHint="go"
                />
            </Form>
        </Card>
    )
}
