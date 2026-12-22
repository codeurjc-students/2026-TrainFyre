import { useNavigate } from 'react-router'

import { api, notifySuccess } from '../api'
import { Field } from '../components/Field'
import { Form } from '../components/Form'
import { Heading } from '../components/Heading'
import { Notice } from '../components/Notice'
import { Card } from '../components/ui/Card'
import { isUuid, text, validateNewCredentials } from '../model'
import shared from '../styles/shared.module.css'
import { AdminNav } from './admin/AdminNav'

export function AdminUsers() {
    const navigate = useNavigate()

    return (
        <>
            <AdminNav />

            <Heading title="Administrar usuarios">
                Busca una cuenta por UUID o crea una nueva.
            </Heading>

            <Notice>
                Por ahora solo el propietario de una cuenta puede cambiarla o borrarla.
                La gestión de cuentas ajenas desde aquí todavía no está habilitada.
            </Notice>

            <div className={shared.detailGrid}>
                <Card as="section">
                    <h2>Buscar por UUID</h2>
                    <Form label="Abrir cuenta" onSubmit={async data => {
                        const id = text(data, 'id').trim()

                        if (!isUuid(id)) throw new Error('Introduce un UUID válido.')

                        navigate(`/admin/usuarios/${id}`)
                    }}>
                        <Field label="UUID del usuario">
                            <input name="id" required placeholder="xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx" />
                        </Field>
                    </Form>
                    <p className={`${shared.muted} ${shared.small}`}>No existe un endpoint para listar todos los usuarios.</p>
                </Card>

                <Card as="section">
                    <h2>Crear usuario</h2>
                    <Form label="Crear usuario" onSubmit={async data => {
                        const { email, password } = validateNewCredentials(data)
                        const id = await api.register(email, password)

                        const suffix = isUuid(id) ? `: ${id}` : ''

                        notifySuccess(`Usuario creado${suffix}. Se mantiene tu sesión de administrador.`)

                        if (isUuid(id)) navigate(`/admin/usuarios/${id}`)
                    }}>
                        <Field label="Correo electrónico">
                            <input name="email" type="email" required maxLength={254} autoComplete="off" />
                        </Field>
                        <Field label="Contraseña">
                            <input name="password" required type="password" minLength={12} maxLength={128} autoComplete="new-password" />
                        </Field>
                        <Field label="Repetir contraseña">
                            <input name="confirmation" required type="password" minLength={12} maxLength={128} autoComplete="new-password" />
                        </Field>
                    </Form>
                    <p className={`${shared.muted} ${shared.small}`}>Las cuentas nuevas se crean como usuario, sin permisos de administración.</p>
                </Card>
            </div>
        </>
    )
}
