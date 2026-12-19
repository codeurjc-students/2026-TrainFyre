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
        await login(text(data, 'username'), text(data, 'password'))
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
    readonly register: boolean
    readonly creating: boolean
}

function AccessFields({ register, creating }: AccessFieldsProps) {
    return (
        <>
        <Field
            label="Usuario"
            hint={register ? 'Entre 3 y 32 caracteres: letras, números, punto, guion o guion bajo.' : undefined}
        >
            <input
                name="username"
                required
                minLength={creating ? 3 : 1}
                maxLength={32}
                autoComplete="username"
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

function AlreadySignedIn({ username }: { readonly username: string }) {
    return (
        <Card narrow>
            <h1>Ya has iniciado sesión</h1>
            <p>Estás conectado como {username}.</p>
            <ButtonLink variant="primary" to="/cuenta">Ir a mi cuenta</ButtonLink>
        </Card>
    )
}

export function Access({ register = false }: AccessProps) {
    const { session } = useAuth()
    const [created, setCreated] = useState(false)
    const creating = register && !created
    const navigate = useNavigate()

    if (session) return <AlreadySignedIn username={session.user.username} />

    async function submit(data: FormData) {
        let justCreated = false

        if (creating) {
            const { username, password } = validateNewCredentials(data)

            await api.register(username, password)
            setCreated(true)
            justCreated = true
        }

        await signIn(data, justCreated, navigate)
    }

    return (
        <section className={styles.layout}>
            <div className={styles.intro}>
                <h1>{register ? 'Tu próximo viaje empieza aquí.' : 'Qué bueno verte de nuevo.'}</h1>
                <p>{register ? 'Crea una cuenta para elegir tus líneas y guardar tus alertas.' : 'Gestiona tu cuenta y tus avisos de incidencias.'}</p>
            </div>

            <Card>
                <h2>{register ? 'Crear una cuenta' : 'Iniciar sesión'}</h2>

                {created && (
                    <Notice>
                        Tu cuenta ya está creada. Puedes volver a intentar el inicio de sesión
                        sin repetir el registro.
                    </Notice>
                )}

                <Form
                    label={creating ? 'Crear cuenta y entrar' : 'Iniciar sesión'}
                    onSubmit={submit}
                >
                    <AccessFields register={register} creating={creating} />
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
