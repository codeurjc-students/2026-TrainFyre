import { useState } from 'react'

import { api, notify, notifySuccess } from '../../api'
import { Notice } from '../../components/Notice'
import { Button } from '../../components/ui/Button'
import { messageOf } from '../../model'
import shared from '../../styles/shared.module.css'

import type { UserDetails } from '../../model'

interface EmailStatusProps {
    readonly id: string
    readonly own: boolean
    readonly user: UserDetails
}

/** What is left to confirm of the email of the account, and the button to request another link. With nothing pending, it is not seen. */
export function EmailStatus({ id, own, user }: EmailStatusProps) {
    const [sending, setSending] = useState(false)
    const unconfirmed = user.emailConfirmed === false
    const waiting = unconfirmed ? user.email : user.pendingEmail

    if (!waiting) return null

    async function resend() {
        setSending(true)
        try {
            await api.resendConfirmationEmail(id)
            notifySuccess(`Te hemos enviado un enlace nuevo a ${waiting}.`)
        } catch (error) {
            notify(messageOf(error))
        } finally {
            setSending(false)
        }
    }

    return (
        <Notice>
            <p>{describe(own, unconfirmed, user)}</p>
            <div className={shared.actions}>
                <Button compact onClick={resend} disabled={sending}>
                    {sending ? 'Enviando…' : 'Reenviar enlace'}
                </Button>
            </div>
        </Notice>
    )
}

function describe(own: boolean, unconfirmed: boolean, user: UserDetails): string {
    if (unconfirmed) {
        return own
            ? `Confirma tu correo con el enlace que te enviamos a ${user.email}. Hasta entonces no recibirás avisos, ` +
              'y si no lo confirmas en 24 horas desde el registro, borraremos la cuenta.'
            : 'Esta cuenta aún no ha confirmado su correo: no recibe avisos y se borrará si no lo confirma a tiempo.'
    }

    return `Hemos enviado un enlace a ${user.pendingEmail} para confirmarlo. Hasta entonces, los avisos siguen ` +
        `llegando a ${user.email}.`
}
