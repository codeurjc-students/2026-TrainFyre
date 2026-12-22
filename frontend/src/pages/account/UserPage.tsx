import { api, updateCurrentUser } from '../../api'
import { Heading } from '../../components/Heading'
import { Retry } from '../../components/Retry'
import { AccountSkeleton, Loading } from '../../components/ui/Skeleton'
import { Card } from '../../components/ui/Card'
import { useAuth } from '../../hooks/useAuth'
import { useResource } from '../../hooks/useResource'
import { roleLabels } from '../../model'
import { AccountForm } from './AccountForm'
import { AvatarSection } from './AvatarSection'
import { DeleteAccount } from './DeleteAccount'
import { EmailStatus } from './EmailStatus'
import { SubscriptionsSection } from './SubscriptionsSection'

import shared from '../../styles/shared.module.css'

import type { Role, UserDetails } from '../../model'

interface UserPageProps {
    readonly id?: string
}

/** The type of account in words («Usuario», «Administrador»); if it does not arrive, it is said without jargon. */
function accountType(user: UserDetails, own: boolean, ownRoles?: readonly Role[]): string {
    // The accounts of others may arrive without a type; the own one is completed by the session.
    const fallback = own ? ownRoles : undefined
    const roles = user.roles?.length ? user.roles : fallback

    return roles?.length ? roles.map(role => roleLabels[role]).join(', ') : 'Sin datos'
}

/** How alerts arrive: by email, to the address of the account, when an incidence touches an alert within its hours. */
function EmailAlertsNote({ own, email }: { readonly own: boolean, readonly email: string }) {
    return (
        <Card as="aside">
            <h2>Avisos por correo</h2>
            <p>
                {own
                    ? `Cuando una incidencia afecte a una de tus alertas en su horario, te escribimos a ${email}: al publicarse y cada vez que cambie.`
                    : `Cuando una incidencia afecte a una de sus alertas en su horario, se avisa a ${email}: al publicarse y cada vez que cambie.`}
            </p>
            <p className={`${shared.muted} ${shared.small}`}>El tipo de cuenta no se puede cambiar desde aquí.</p>
        </Card>
    )
}

export function UserPage({ id = 'me' }: UserPageProps) {
    const { session } = useAuth()
    const own = id === 'me' || id === session?.id
    const targetId = id === 'me' ? session?.id ?? '' : id

    const resource = useResource(
        `user:${id}:${session?.id}`,
        async signal => {
            const user = await api.user(id, signal)

            if (!signal.aborted && own) updateCurrentUser(targetId, user)

            return user
        },
    )

    if (resource.loading) {
        return (
            <Loading label="Cargando cuenta…">
                <AccountSkeleton />
            </Loading>
        )
    }

    if (resource.error) {
        // An account of someone else that does not exist (a badly copied identifier) leads back to the user search.
        return <Retry error={resource.error} retry={resource.reload} missing={!own && resource.missing} back={{ to: '/admin/usuarios', label: 'Volver a usuarios' }} />
    }
    if (!resource.data) return null

    const user = resource.data

    return (
        <div className={shared.stack}>
            <Heading title={own ? 'Mi cuenta' : `Cuenta de ${user.email}`}>
                Gestiona los datos de acceso y las suscripciones.
            </Heading>

            <div className={shared.detailGrid}>
                <Card as="section">
                    <h2>Datos de acceso</h2>
                    {/* The identifier is only useful to whoever manages another account; it tells the rider nothing. */}
                    {!own && <p className={`${shared.muted} ${shared.small}`}>Identificador: {targetId}</p>}
                    <p className={`${shared.muted} ${shared.small}`}>
                        Tipo de cuenta: {accountType(user, own, session?.user.roles)}
                    </p>

                    <EmailStatus id={id} own={own} user={user} />

                    <AccountForm id={id} own={own} user={user} onSaved={resource.reload} />
                </Card>

                <EmailAlertsNote own={own} email={user.email} />
            </div>

            <AvatarSection id={id} />

            <SubscriptionsSection id={id} user={user} onChanged={resource.reload} />

            <DeleteAccount targetId={targetId} own={own} />
        </div>
    )
}
