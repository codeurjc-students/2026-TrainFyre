import { useNavigate } from 'react-router'

import { api, logout, notifySuccess } from '../../api'
import { HoldButton } from '../../components/HoldButton'
import { Card } from '../../components/ui/Card'

interface DeleteAccountProps {
    readonly targetId: string
    readonly own: boolean
}

export function DeleteAccount({ targetId, own }: DeleteAccountProps) {
    const navigate = useNavigate()

    async function remove() {
        await api.deleteUser(targetId)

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
            <HoldButton onConfirm={remove}>
                {own ? 'Eliminar mi cuenta' : 'Eliminar esta cuenta'}
            </HoldButton>
        </Card>
    )
}
