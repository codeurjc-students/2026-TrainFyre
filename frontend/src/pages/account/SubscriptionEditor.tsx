import { useId } from 'react'

import { Field } from '../../components/Field'
import { Form } from '../../components/Form'
import { LinePicker } from '../../components/LinePicker'
import { LOCAL_ZONE } from '../../lib/browser'
import {
    clock,
    dayLabels,
    localInput,
    makeSubscription,
} from '../../model'
import shared from '../../styles/shared.module.css'
import styles from './Account.module.css'

import type { Day, Subscription } from '../../model'

interface SubscriptionEditorProps {
    readonly initial?: Subscription
    readonly onSave: (next: Subscription) => Promise<void>
}

/**
 * What a time field shows: hours and minutes, which is what matters to a rider. The seconds are only shown if the
 * stored alert has them, so as not to lose them when it is saved again.
 */
function timeField(value: string | undefined, fallback: string): { defaultValue: string, step?: number } {
    if (!value) return { defaultValue: fallback }

    const time = clock(value)

    return time.endsWith(':00') ? { defaultValue: time.slice(0, 5) } : { defaultValue: time, step: 1 }
}

function isChecked(day: Day, initial?: Subscription): boolean {
    return initial
        ? initial.daysOfTheWeek.includes(day)
        : day !== 'SATURDAY' && day !== 'SUNDAY'
}

export function SubscriptionEditor({ initial, onSave }: SubscriptionEditorProps) {
    const rangeHint = useId()

    return (
        <Form
            label={initial ? 'Guardar alerta' : 'Añadir alerta'}
            onSubmit={async data => onSave(makeSubscription(data, initial))}
        >
            <LinePicker selected={initial?.lines ?? []} />

            {/* From and to are a single answer: they go together, with their explanation next to the title. */}
            <fieldset className={shared.group} aria-describedby={rangeHint}>
                <legend>Franja horaria</legend>
                <p id={rangeHint} className={shared.groupHint}>
                    {initial && initial.zone !== LOCAL_ZONE
                        ? `Horas de la zona horaria de esta alerta (${initial.zone}).`
                        : `Horas de tu zona horaria (${LOCAL_ZONE}).`}
                    {' '}Para una franja nocturna, crea dos alertas: una hasta las 23:59 y otra, el día
                    siguiente, desde las 00:00.
                </p>
                <div className={shared.pair}>
                    <Field label="Desde las">
                        <input name="startTime" type="time" required {...timeField(initial?.startTime, '07:00')} />
                    </Field>
                    <Field label="Hasta las">
                        <input name="endTime" type="time" required {...timeField(initial?.endTime, '09:00')} />
                    </Field>
                </div>
            </fieldset>

            <fieldset className={styles.days}>
                <legend>Días de la semana</legend>
                {(Object.entries(dayLabels) as [Day, string][]).map(([day, label]) => (
                    <label className="check" key={day}>
                        <input
                            name="days"
                            type="checkbox"
                            value={day}
                            defaultChecked={isChecked(day, initial)}
                        />
                        {label}
                    </label>
                ))}
            </fieldset>

            <Field
                label="Dejar de avisarme el (opcional)"
                hint={`Si no eliges fecha, te avisaremos durante 30 días. Después, la alerta se borra. Hora de ${LOCAL_ZONE}.`}
            >
                <input
                    name="expiration"
                    type="datetime-local"
                    step="1"
                    defaultValue={initial ? localInput(initial.expiration) : ''}
                />
            </Field>
        </Form>
    )
}
