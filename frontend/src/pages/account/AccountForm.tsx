import { useNavigate } from 'react-router'

import { api, logout, notifySuccess } from '../../api'
import { Field } from '../../components/Field'
import { Form } from '../../components/Form'
import { PasswordField } from '../../components/PasswordField'
import {
    text,
    validatePassword,
    validateEmail,
} from '../../model'

import type { UpdateUser, UserDetails } from '../../model'

interface AccountFormProps {
    readonly id: string
    readonly own: boolean
    readonly user: UserDetails
    readonly onSaved: () => void
}

export function AccountForm({ id, own, user, onSaved }: AccountFormProps) {
    const navigate = useNavigate()

    async function submit(data: FormData) {
        const email = validateEmail(text(data, 'email'))
        const password = text(data, 'password')
        const changes: UpdateUser = {}

        if (email !== user.email) changes.email = email
        if (password) changes.password = validatePassword(password)

        if (Object.keys(changes).length === 0) {
            throw new Error('No hay cambios que guardar.')
        }

        await api.updateUser(id, { ...changes, currentPassword: text(data, 'currentPassword') })

        if (own && password) {
            logout('Contraseña actualizada. Vuelve a iniciar sesión.')
            navigate('/acceso', { state: { from: '/cuenta' } })
            return
        }

        notifySuccess(changes.email
            ? `Te hemos enviado un enlace a ${changes.email} para confirmarlo. Hasta entonces seguimos usando tu correo actual.`
            : 'Datos de la cuenta actualizados.')
        onSaved()
    }

    return (
        <Form onSubmit={submit}>
            <Field label="Correo electrónico">
                <input name="email" type="email" required maxLength={254} defaultValue={user.email} autoComplete="email" />
            </Field>
            <PasswordField
                label="Nueva contraseña"
                hint="Déjala vacía para conservarla. Si la cambias: entre 12 y 128 caracteres."
                name="password"
                minLength={12}
                maxLength={128}
                autoComplete="new-password"
                enterKeyHint="next"
                progress="typing"
            />
            <PasswordField
                label="Contraseña actual"
                hint="Para comprobar que eres tú quien cambia el correo o la contraseña."
                name="currentPassword"
                required
                maxLength={128}
                autoComplete="current-password"
                enterKeyHint="go"
            />
        </Form>
    )
}
