import { useAuth } from '../hooks/useAuth'
import { ButtonLink } from './ui/Button'
import { Card } from './ui/Card'

import type { ReactNode } from 'react'

interface RequireProps {
    readonly children: ReactNode
    readonly admin?: boolean
}

/**
 * Guarda de interfaz. La autorización real la aplica siempre el backend;
 * esto solo evita mostrar pantallas que el usuario no podría usar.
 */
export function Require({ children, admin = false }: RequireProps) {
    const { session } = useAuth()

    if (!session) {
        return (
            <Card narrow>
                <h1>Inicia sesión</h1>
                <p>Necesitas una cuenta para acceder a esta sección.</p>
                <ButtonLink variant="primary" to="/acceso">Iniciar sesión</ButtonLink>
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
