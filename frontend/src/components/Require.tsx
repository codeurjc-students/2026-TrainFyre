import { useLocation } from 'react-router'

import { useAuth } from '../hooks/useAuth'
import { originOf } from '../model'
import { ButtonLink } from './ui/Button'
import { Card } from './ui/Card'

import type { ReactNode } from 'react'

interface RequireProps {
    readonly children: ReactNode
    readonly admin?: boolean
}

/**
 * Interface guard. The real authorization is always enforced by the backend; this only avoids showing screens that the
 * user could not use.
 */
export function Require({ children, admin = false }: RequireProps) {
    const { session } = useAuth()
    const location = useLocation()

    if (!session) {
        return (
            <Card narrow>
                <h1>Inicia sesión</h1>
                <p>Necesitas una cuenta para acceder a esta sección.</p>
                <ButtonLink variant="primary" to="/acceso" state={originOf(location)}>Iniciar sesión</ButtonLink>
            </Card>
        )
    }

    if (admin && !session.user.roles?.includes('ADMIN')) {
        return (
            <Card narrow>
                <h1>Acceso restringido</h1>
                <p>Esta sección requiere el rol de administrador.</p>
                <ButtonLink to="/">Volver al inicio</ButtonLink>
            </Card>
        )
    }

    return children
}
