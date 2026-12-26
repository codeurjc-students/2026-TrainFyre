import { useEffect, useRef, useState } from 'react'
import { useSearchParams } from 'react-router'

import { api } from '../api'
import { ButtonLink } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { useAuth } from '../hooks/useAuth'
import shared from '../styles/shared.module.css'

type Outcome = 'checking' | 'confirmed' | 'failed'

/**
 * The page that the link of the confirmation email leads to. It sends the token only once and removes it from the
 * address bar, so that it does not stay in the history or travel to other pages.
 */
export function ConfirmEmail() {
    const { session } = useAuth()
    const [params, setParams] = useSearchParams()
    const [token] = useState(() => params.get('token'))
    const [outcome, setOutcome] = useState<Outcome>(token ? 'checking' : 'failed')
    const sent = useRef(false)

    useEffect(() => {
        if (!token || sent.current) return
        sent.current = true
        setParams({}, { replace: true })

        api.confirmEmail(token)
            .then(() => setOutcome('confirmed'))
            .catch(() => setOutcome('failed'))
    }, [token, setParams])

    if (outcome === 'checking') {
        return (
            <Card as="section" narrow aria-busy="true">
                <h1>Confirmando tu correo…</h1>
            </Card>
        )
    }

    if (outcome === 'confirmed') {
        return (
            <Card as="section" narrow>
                <h1>Correo confirmado</h1>
                <p>Ya puedes recibir avisos de incidencias en las líneas de tus alertas.</p>
                <div className={shared.actions}>
                    {session
                        ? <ButtonLink variant="primary" to="/cuenta">Ir a mi cuenta</ButtonLink>
                        : <ButtonLink variant="primary" to="/acceso">Iniciar sesión</ButtonLink>}
                </div>
            </Card>
        )
    }

    return (
        <Card as="section" narrow>
            <h1>Este enlace ya no sirve</h1>
            <p>
                Puede que haya caducado (dura 24 horas), que ya lo hayas usado o que pidieras otro después. Si tu
                cuenta era nueva y han pasado más de 24 horas, la hemos borrado: vuelve a registrarte.
            </p>
            <div className={shared.actions}>
                {session
                    ? <ButtonLink variant="primary" to="/cuenta">Pedir otro enlace desde mi cuenta</ButtonLink>
                    : <ButtonLink variant="primary" to="/acceso" state={{ from: '/cuenta' }}>Iniciar sesión para pedir otro</ButtonLink>}
                <ButtonLink to="/registro">Crear una cuenta</ButtonLink>
            </div>
        </Card>
    )
}
