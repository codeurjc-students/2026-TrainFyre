import { api, notifySuccess } from '../../api'
import { Action } from '../../components/Action'
import { Avatar } from '../../components/Avatar'
import { Field } from '../../components/Field'
import { Form } from '../../components/Form'
import { Notice } from '../../components/Notice'
import { Card } from '../../components/ui/Card'
import { useAvatar } from '../../hooks/useAvatar'
import { AVATAR_MAX_MB, AVATAR_TYPES, avatarFromForm } from '../../model'
import shared from '../../styles/shared.module.css'
import styles from './Account.module.css'

interface AvatarSectionProps {
    readonly id: string
}

const ACCEPTED_TYPES = AVATAR_TYPES.join(',')

export function AvatarSection({ id }: AvatarSectionProps) {
    const { url, error } = useAvatar(id)

    async function upload(data: FormData) {
        await api.uploadAvatar(id, avatarFromForm(data))
        notifySuccess('Foto de perfil actualizada.')
    }

    async function remove() {
        if (!globalThis.confirm('¿Eliminar la foto de perfil?')) return

        await api.deleteAvatar(id)
        notifySuccess('Foto de perfil eliminada.')
    }

    return (
        <Card as="section">
            <h2>Foto de perfil</h2>

            <div className={styles.preview}>
                <Avatar url={url} large />
                <p className={`${shared.muted} ${shared.small}`}>
                    {url ? 'Foto de perfil actual.' : 'Todavía no hay foto de perfil.'}
                </p>
            </div>

            <Notice error>{error}</Notice>

            <Form label="Subir foto" onSubmit={upload}>
                <Field label="Imagen" hint={`PNG, JPEG o WebP. Máximo ${AVATAR_MAX_MB} MB.`}>
                    <input name="file" type="file" accept={ACCEPTED_TYPES} />
                </Field>
            </Form>

            {url && (
                <Action danger onClick={remove}>
                    Eliminar foto
                </Action>
            )}
        </Card>
    )
}
