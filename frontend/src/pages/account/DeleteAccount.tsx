import { useNavigate } from 'react-router'

import { api, logout, notify } from '../../api'
import { Action } from '../../components/Action'
import { Card } from '../../components/ui/Card'

interface DeleteAccountProps {
    readonly username: string
    readonly targetId: string
    readonly own: boolean
}

export function DeleteAccount({ username, targetId, own }: DeleteAccountProps) {
    const navigate = useNavigate()

    async function remove() {
        if (!globalThis.confirm(`¿Eliminar permanentemente la cuenta "${username}"?`)) return

        await api.deleteUser(targetId)

        if (own) {
            logout('Tu cuenta se ha eliminado.')
            navigate('/')
        } else {
            notify('Cuenta eliminada.')
            navigate('/admin/usuarios')
        }
    }

    return (
        <Card as="section" danger>
            <h2>Eliminar cuenta</h2>
            <p>
                Se eliminará la cuenta y sus suscripciones. Esta acción no se puede deshacer.
            </p>
            <Action danger onClick={remove}>
                {own ? 'Eliminar mi cuenta' : 'Eliminar esta cuenta'}
            </Action>
        </Card>
    )
}
