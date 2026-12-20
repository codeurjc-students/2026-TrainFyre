import { api, notifySuccess } from '../../api'
import { HoldButton } from '../../components/HoldButton'
import { Avatar } from '../../components/Avatar'
import { Field } from '../../components/Field'
import { FilePicker } from '../../components/FilePicker'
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

            {/* Subir y eliminar en la misma fila, cada una en un extremo: la acción que borra queda lejos de la principal. */}
            <Form
                label="Subir foto"
                onSubmit={upload}
                actionsClassName={styles.avatarActions}
                secondary={url ? <HoldButton onConfirm={remove}>Eliminar foto</HoldButton> : undefined}
            >
                <Field label="Imagen" hint={`PNG, JPEG o WebP. Máximo ${AVATAR_MAX_MB} MB.`}>
                    <FilePicker name="file" accept={ACCEPTED_TYPES} noun="imagen" />
                </Field>
            </Form>
        </Card>
    )
}
