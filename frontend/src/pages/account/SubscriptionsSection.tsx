import { useRef, useState } from 'react'

import { api, notify, notifySuccess } from '../../api'
import { HoldButton } from '../../components/HoldButton'
import { Button } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { useLineLabels } from '../../hooks/useMapCatalog'
import { LOCAL_ZONE } from '../../lib/browser'
import {
    clockLabel,
    dayLabels,
    displayDate,
    MAX_ALERTS,
    sameSubscription,
    subscriptionKey,
    subscriptionPatch,
} from '../../model'
import shared from '../../styles/shared.module.css'
import styles from './Account.module.css'
import { SubscriptionEditor } from './SubscriptionEditor'

import type { Subscription, UserDetails } from '../../model'

interface SubscriptionsSectionProps {
    readonly id: string
    readonly user: UserDetails
    readonly onChanged: () => void
}

/** Assigns unique and stable keys even if the backend returns repeated subscriptions. */
function withKeys(subscriptions: Subscription[]) {
    const counts = new Map<string, number>()

    return subscriptions.map(subscription => {
        const base = subscriptionKey(subscription)
        const occurrence = counts.get(base) ?? 0

        counts.set(base, occurrence + 1)

        return { key: `${base}#${occurrence}`, subscription }
    })
}

export function SubscriptionsSection({ id, user, onChanged }: SubscriptionsSectionProps) {
    const [editing, setEditing] = useState<Subscription>()
    /** How many alerts have been saved: after each one, the form of a new one starts again. */
    const [saves, setSaves] = useState(0)
    const editor = useRef<HTMLDivElement>(null)
    const keyed = withKeys(user.alertSubscriptions)
    const full = keyed.length >= MAX_ALERTS
    const lineOf = useLineLabels(user.alertSubscriptions.flatMap(subscription => subscription.lines))

    function edit(subscription: Subscription) {
        setEditing(subscription)
        editor.current?.scrollIntoView({ behavior: 'smooth' })
    }

    async function remove(subscription: Subscription) {
        await api.updateUser(id, {
            // Exactly the received object is returned.
            alertSubscriptionListToDelete: [subscription],
        })

        setEditing(current => (current && sameSubscription(current, subscription) ? undefined : current))
        notifySuccess('Alerta eliminada.')
        onChanged()
    }

    async function save(next: Subscription) {
        const changes = subscriptionPatch(editing, next)

        if (!changes) {
            notify('La alerta no tiene cambios.')
            return
        }

        if (user.alertSubscriptions.some(
            item => item !== editing && sameSubscription(item, next),
        )) {
            throw new Error('Ya tienes una alerta igual.')
        }

        // Edition in a single request: add the new value and delete the original.
        await api.updateUser(id, changes)
        setEditing(undefined)
        setSaves(saves + 1)
        notifySuccess(user.emailConfirmed === false
            ? 'Alerta guardada. Confirma tu correo para recibir sus avisos.'
            : 'Alerta guardada. Te escribiremos si una incidencia le afecta en su horario.')
        onChanged()
    }

    return (
        <Card as="section">
            <div className={shared.split}>
                <h2>Alertas ({user.alertSubscriptions.length})</h2>
                {editing && (
                    <Button onClick={() => setEditing(undefined)}>Cancelar edición</Button>
                )}
            </div>

            {user.alertSubscriptions.length === 0 && (
                <p className={shared.muted}>Todavía no hay alertas configuradas.</p>
            )}

            <div className={styles.subscriptions}>
                {keyed.map(({ key, subscription }) => (
                    <article className={styles.subscription} key={key}>
                        <h3 className="sr-only">Alerta de {subscription.lines.length === 1 ? '1 línea' : `${subscription.lines.length} líneas`}</h3>
                        <div className={styles.tags}>
                            {subscription.lines.map(lineId => {
                                const line = lineOf(lineId)

                                return line ? (
                                    <span
                                        key={lineId}
                                        className={styles.tag}
                                        style={{ background: `#${line.color}`, color: `#${line.textColor}` }}
                                    >
                                        {line.shortName}
                                    </span>
                                ) : (
                                    <span key={lineId} className={styles.tag}>Línea {lineId}</span>
                                )
                            })}
                        </div>
                        <p>
                            {clockLabel(subscription.startTime)} – {clockLabel(subscription.endTime)}
                            {subscription.zone !== LOCAL_ZONE && ` (hora de ${subscription.zone})`}
                        </p>
                        <p>{subscription.daysOfTheWeek.map(day => dayLabels[day]).join(', ')}</p>
                        <p className={`${shared.muted} ${shared.small}`}>Avisa hasta el {displayDate(subscription.expiration)}</p>
                        <div className={shared.actions}>
                            <Button onClick={() => edit(subscription)}>Editar</Button>
                            <HoldButton onConfirm={() => remove(subscription)}>
                                Eliminar
                            </HoldButton>
                        </div>
                    </article>
                ))}
            </div>

            <div className={styles.editor} id="alert-editor" ref={editor}>
                <h2>{editing ? 'Editar alerta' : 'Nueva alerta'}</h2>
                {full && !editing
                    ? <p className={shared.muted}>Ya tienes {MAX_ALERTS} alertas, el máximo de una cuenta. Para añadir otra, elimina antes una.</p>
                    : (
                        <SubscriptionEditor
                            key={editing ? subscriptionKey(editing) : `new${saves}`}
                            initial={editing}
                            onSave={save}
                        />
                    )}
            </div>
        </Card>
    )
}
