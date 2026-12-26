import { useId, useState } from 'react'
import { useNavigate } from 'react-router'

import { api, notifySuccess } from '../../api'
import { Field } from '../../components/Field'
import { Form } from '../../components/Form'
import { Card } from '../../components/ui/Card'
import { useGoBack } from '../../hooks/useGoBack'
import { useNetworksOf } from '../../hooks/useMapCatalog'
import { LOCAL_ZONE } from '../../lib/browser'
import {
    causeLabels,
    durationParts,
    durationSeconds,
    incidenceZone,
    isUuid,
    localInput,
    severityLabels,
} from '../../model'
import shared from '../../styles/shared.module.css'
import { NetworkFields } from './NetworkFields'
import { buildIncidencePayload } from './payload'

import type { Incidence, Severity, TransportMapSummary } from '../../model'

interface IncidenceEditorProps {
    readonly initial?: Incidence
}

/** Date and time up to the minute; the seconds are only shown if the stored incidence has them. */
function timestampField(start: string, initial: Incidence | undefined, zone: string | undefined): { value: string, step?: number } {
    const value = localInput(start, zone)

    return initial && !value.endsWith(':00') ? { value, step: 1 } : { value: value.slice(0, 16) }
}

function defaultsOf(initial?: Incidence) {
    return {
        name: initial?.description.name ?? '',
        summary: initial?.description.summary ?? '',
        cause: initial?.classification.cause ?? 'OTHER',
        duration: durationParts(initial?.occurrence.duration ?? 'PT15M'),
        start: initial?.occurrence.timestamp ?? new Date().toISOString(),
    }
}

export function IncidenceEditor({ initial }: IncidenceEditorProps) {
    const navigate = useNavigate()
    const { goBack } = useGoBack()
    // They are calculated only once: a later render must not alter the form.
    const [defaults] = useState(() => defaultsOf(initial))
    const [severity, setSeverity] = useState<Severity>(
        initial?.classification.severity ?? 'LOW',
    )
    const [instant, setInstant] = useState(
        initial ? durationSeconds(initial.occurrence.duration) === 0 : false,
    )
    const durationHint = useId()
    // The time is the one of the clocks of the network: until someone types it, it follows the zone of the chosen map.
    const [typedTime, setTypedTime] = useState<string>()
    const [choice, setChoice] = useState<{ readonly map?: TransportMapSummary }>()
    const stored = useNetworksOf(initial ? [initial.affectedNetwork] : [])
    const map = choice ? choice.map : stored.data?.[0]
    const zone = initial ? incidenceZone(initial, map) : map?.timezone
    const time = timestampField(defaults.start, initial, zone)

    async function submit(data: FormData) {
        const payload = buildIncidencePayload(data, { initial, severity, instant, zone })

        if (initial) {
            await api.updateIncidence(initial.id, payload)
            notifySuccess('Incidencia actualizada.')
            goBack(`/incidencias/${initial.id}`)
            return
        }

        const id = await api.createIncidence(payload)

        notifySuccess('Incidencia creada.')
        navigate(isUuid(id) ? `/incidencias/${id}` : '/incidencias')
    }

    return (
        <Card>
            <Form label={initial ? 'Guardar incidencia' : 'Crear incidencia'} onSubmit={submit}>
                <Field label="Nombre">
                    <input name="name" required maxLength={255} defaultValue={defaults.name} />
                </Field>

                <Field label="Descripción">
                    <textarea name="summary" required rows={5} maxLength={2000} defaultValue={defaults.summary} />
                </Field>

                <NetworkFields initial={initial?.affectedNetwork} onMap={chosen => setChoice({ map: chosen })} />

                <div className={shared.formGrid}>
                    <Field label="Gravedad">
                        <select
                            value={severity}
                            onChange={event => setSeverity(event.target.value as Severity)}
                        >
                            {Object.entries(severityLabels).map(([value, label]) => (
                                <option key={value} value={value}>{label}</option>
                            ))}
                        </select>
                    </Field>
                    <Field label="Causa">
                        <select name="cause" defaultValue={defaults.cause}>
                            {Object.entries(causeLabels).map(([value, label]) => (
                                <option key={value} value={value}>{label}</option>
                            ))}
                        </select>
                    </Field>
                    <Field label="Fecha y hora" hint={zone ? `Zona horaria del mapa: ${zone}.` : `Zona horaria de tu dispositivo: ${LOCAL_ZONE}.`}>
                        <input
                            name="timestamp"
                            type="datetime-local"
                            required
                            step={time.step}
                            value={typedTime ?? time.value}
                            onChange={event => setTypedTime(event.target.value)}
                        />
                    </Field>
                </div>

                {/* Hours, minutes, «sin retraso» and their explanation go together: they are a single answer. */}
                <fieldset className={shared.group} aria-describedby={durationHint}>
                    <legend>Duración o retraso</legend>
                    <p id={durationHint} className={shared.groupHint}>
                        Para incidencias pasadas, indica cuánto duraron; para futuras, el retraso previsto.
                    </p>
                    {/* The duration is given in hours and minutes; the app converts it to the format that the server stores. */}
                    <div className={shared.pair}>
                        <Field label="Horas">
                            <input
                                name="durationHours"
                                type="number"
                                inputMode="numeric"
                                min={0}
                                step={1}
                                required={!instant}
                                disabled={instant}
                                defaultValue={defaults.duration.hours}
                            />
                        </Field>
                        <Field label="Minutos" hint="De 0 a 59.">
                            <input
                                name="durationMinutes"
                                type="number"
                                inputMode="numeric"
                                min={0}
                                max={59}
                                step={1}
                                required={!instant}
                                disabled={instant}
                                defaultValue={defaults.duration.minutes}
                            />
                        </Field>
                    </div>

                    <label className="check">
                        <input
                            type="checkbox"
                            checked={instant}
                            onChange={event => setInstant(event.target.checked)}
                        />
                        <span>Sin retraso / instantánea</span>
                    </label>
                </fieldset>
            </Form>
        </Card>
    )
}
