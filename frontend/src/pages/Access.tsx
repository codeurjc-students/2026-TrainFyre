import { useState } from 'react'
import { Link, useNavigate } from 'react-router'

import type { NavigateFunction } from 'react-router'

import { api, login } from '../api'
import { Field } from '../components/Field'
import { Form } from '../components/Form'
import { Notice } from '../components/Notice'
import { PasswordField } from '../components/PasswordField'
import { ButtonLink } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { useAuth } from '../hooks/useAuth'
import { messageOf, text, validateNewCredentials } from '../model'
import shared from '../styles/shared.module.css'
import styles from './Access.module.css'

interface AccessProps {
    readonly register?: boolean
}

async function signIn(data: FormData, justCreated: boolean, navigate: NavigateFunction) {
    try {
        await login(text(data, 'email'), text(data, 'password'))
        navigate('/cuenta')
    } catch (error) {
        throw justCreated
            ? new Error(
                `Cuenta creada, pero no se pudo iniciar sesión. ${messageOf(error)}`,
                { cause: error },
            )
            : error
    }
}

interface AccessFieldsProps {
    readonly creating: boolean
}

function AccessFields({ creating }: AccessFieldsProps) {
    return (
        <>
        <Field label="Correo electrónico">
            <input
                name="email"
                type="email"
                required
                maxLength={254}
                autoComplete="email"
                autoCapitalize="none"
                spellCheck={false}
                enterKeyHint="next"
            />
        </Field>

        <PasswordField
            label="Contraseña"
            hint={creating ? 'Como máximo 128 caracteres.' : undefined}
            name="password"
            required
            minLength={creating ? 12 : 1}
            maxLength={128}
            autoComplete={creating ? 'new-password' : 'current-password'}
            enterKeyHint={creating ? 'next' : 'go'}
            progress={creating ? 'always' : undefined}
        />

        {creating && (
            <PasswordField
                label="Repetir contraseña"
                subject="repetición de la contraseña"
                name="confirmation"
                required
                minLength={12}
                maxLength={128}
                autoComplete="new-password"
                enterKeyHint="go"
            />
        )}
        </>
    )
}

function AlreadySignedIn({ email }: { readonly email: string }) {
    return (
        <Card narrow>
            <h1>Ya has iniciado sesión</h1>
            <p>Estás conectado como {email}.</p>
            <ButtonLink variant="primary" to="/cuenta">Ir a mi cuenta</ButtonLink>
        </Card>
    )
}

export function Access({ register = false }: AccessProps) {
    const { session } = useAuth()
    const [created, setCreated] = useState(false)
    const creating = register && !created
    const navigate = useNavigate()

    if (session) return <AlreadySignedIn email={session.user.email} />

    async function submit(data: FormData) {
        let justCreated = false

        if (creating) {
            const { email, password } = validateNewCredentials(data)

            await api.register(email, password)
            setCreated(true)
            justCreated = true
        }

        await signIn(data, justCreated, navigate)
    }

    return (
        <section className={styles.layout}>
            <div className={styles.intro}>
                <h1>{register ? 'Tu próximo viaje empieza aquí.' : 'Qué bueno verte de nuevo.'}</h1>
                <p>{register ? 'Crea una cuenta para elegir tus líneas y recibir avisos por correo cuando les afecte una incidencia.' : 'Gestiona tu cuenta y tus avisos de incidencias.'}</p>
            </div>

            <Card>
                <h2>{register ? 'Crear una cuenta' : 'Iniciar sesión'}</h2>

                {created && (
                    <Notice>
                        Tu cuenta ya está creada y te hemos enviado un enlace para confirmar tu correo. Puedes
                        volver a intentar el inicio de sesión sin repetir el registro.
                    </Notice>
                )}

                <Form
                    label={creating ? 'Crear cuenta y entrar' : 'Iniciar sesión'}
                    onSubmit={submit}
                >
                    <AccessFields creating={creating} />
                </Form>

                <p className={shared.muted}>
                    {register ? '¿Ya tienes una cuenta? ' : '¿Todavía no tienes cuenta? '}
                    <Link to={register ? '/acceso' : '/registro'}>
                        {register ? 'Inicia sesión' : 'Regístrate'}
                    </Link>
                </p>
                <p className={`${shared.muted} ${shared.small}`}>Tu sesión se cierra al cerrar esta pestaña o pasado un rato.</p>
            </Card>
        </section>
    )
}
