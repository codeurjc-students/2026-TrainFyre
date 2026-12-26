import { useState } from 'react'
import { Link } from 'react-router'

import { api } from '../api'
import { Field } from '../components/Field'
import { Form } from '../components/Form'
import { Notice } from '../components/Notice'
import { Card } from '../components/ui/Card'
import { text, validateEmail } from '../model'

/**
 * Asks for the link that lets whoever forgot the password choose another. It never tells whether the address has an
 * account, and the form stays: a typo in the address is the usual reason for the link not to arrive.
 */
export function RecoverPassword() {
    const [sentTo, setSentTo] = useState('')

    async function submit(data: FormData) {
        const email = validateEmail(text(data, 'email'))

        setSentTo('')
        await api.requestPasswordRecovery(email)
        setSentTo(email)
    }

    return (
        <Card as="section" narrow>
            <h1>Recupera tu contraseña</h1>
            <p>Escribe el correo de tu cuenta y te enviaremos un enlace para elegir otra.</p>

            <Form label={sentTo ? 'Enviar otro enlace' : 'Enviar enlace'} onSubmit={submit}>
                <Field label="Correo electrónico">
                    <input
                        name="email"
                        type="email"
                        required
                        maxLength={254}
                        autoComplete="email"
                        autoCapitalize="none"
                        spellCheck={false}
                        enterKeyHint="send"
                    />
                </Field>
            </Form>

            {sentTo && (
                <Notice>
                    Si hay una cuenta con {sentTo}, te hemos enviado un enlace. Dura 30 minutos y sirve una sola vez.
                    Si no lo ves, mira en el correo no deseado.
                </Notice>
            )}

            <p><Link to="/acceso">Volver a iniciar sesión</Link></p>
        </Card>
    )
}
