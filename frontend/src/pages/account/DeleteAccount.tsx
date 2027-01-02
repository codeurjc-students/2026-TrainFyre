import { useRef } from 'react'
import { useNavigate } from 'react-router'

import { api, logout, notifySuccess } from '../../api'
import { HoldButton } from '../../components/HoldButton'
import { PasswordField } from '../../components/PasswordField'
import { Card } from '../../components/ui/Card'
import { text } from '../../model'

interface DeleteAccountProps {
    readonly targetId: string
    readonly own: boolean
}

export function DeleteAccount({ targetId, own }: DeleteAccountProps) {
    const navigate = useNavigate()
    const form = useRef<HTMLFormElement>(null)

    async function remove() {
        if (!form.current?.checkValidity()) return

        await api.deleteUser(targetId, text(new FormData(form.current), 'currentPassword'))

        if (own) {
            logout('Tu cuenta se ha eliminado.')
            navigate('/')
        } else {
            notifySuccess('Cuenta eliminada.')
            navigate('/admin/usuarios')
        }
    }

    return (
        <Card as="section" danger>
            <h2>Eliminar cuenta</h2>
            <p>
                Se eliminarán la cuenta, sus alertas y su foto. Esta acción no se puede deshacer.
            </p>
            {/* Enter does not send it: the only way to confirm is the button. */}
            <form
                ref={form}
                onSubmit={event => event.preventDefault()}
                onInvalidCapture={event => (event.target as HTMLElement).focus()}
            >
                <PasswordField
                    label="Tu contraseña"
                    hint="Para comprobar que eres tú quien elimina la cuenta."
                    name="currentPassword"
                    required
                    maxLength={128}
                    autoComplete="current-password"
                />
                <HoldButton onConfirm={remove}>
                    {own ? 'Eliminar mi cuenta' : 'Eliminar esta cuenta'}
                </HoldButton>
            </form>
        </Card>
    )
}
