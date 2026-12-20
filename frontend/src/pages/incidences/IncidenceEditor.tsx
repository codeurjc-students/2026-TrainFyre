import { useId, useState } from 'react'
import { useNavigate } from 'react-router'

import { api, notifySuccess } from '../../api'
import { Field } from '../../components/Field'
import { Form } from '../../components/Form'
import { Notice } from '../../components/Notice'
import { Card } from '../../components/ui/Card'
import { LOCAL_ZONE } from '../../lib/browser'
import {
    causeLabels,
    durationParts,
    durationSeconds,
    isUuid,
    localInput,
    severityLabels,
} from '../../model'
import shared from '../../styles/shared.module.css'
import { NetworkFields } from './NetworkFields'
import { buildIncidencePayload } from './payload'

import type { Incidence, Severity } from '../../model'

interface IncidenceEditorProps {
    readonly initial?: Incidence
}

/** Fecha y hora hasta el minuto; los segundos solo se muestran si la incidencia guardada los tiene. */
function timestampField(initial?: Incidence): { defaultValue: string, step?: number } {
    const value = localInput(initial?.occurrence.timestamp ?? new Date().toISOString())

    return initial && !value.endsWith(':00') ? { defaultValue: value, step: 1 } : { defaultValue: value.slice(0, 16) }
}

function defaultsOf(initial?: Incidence) {
    return {
        name: initial?.description.name ?? '',
        summary: initial?.description.summary ?? '',
        cause: initial?.classification.cause ?? 'OTHER',
        duration: durationParts(initial?.occurrence.duration ?? 'PT15M'),
        timestamp: timestampField(initial),
    }
}

export function IncidenceEditor({ initial }: IncidenceEditorProps) {
    const navigate = useNavigate()
    // Se calculan una sola vez: un renderizado posterior no debe alterar el formulario.
    const [defaults] = useState(() => defaultsOf(initial))
    const [severity, setSeverity] = useState<Severity>(
        initial?.classification.severity ?? 'LOW',
    )
    const [instant, setInstant] = useState(
        initial ? durationSeconds(initial.occurrence.duration) === 0 : false,
    )
    const informational = severity === 'INFORMATIONAL'
    const durationHint = useId()

    async function submit(data: FormData) {
        const payload = buildIncidencePayload(data, { initial, severity, instant })

        if (initial) {
            await api.updateIncidence(initial.id, payload)
            notifySuccess('Incidencia actualizada.')
            navigate(`/incidencias/${initial.id}`)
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
                    <input name="name" required defaultValue={defaults.name} />
                </Field>

                <Field label="Descripción">
                    <textarea name="summary" required rows={5} defaultValue={defaults.summary} />
                </Field>

                <NetworkFields initial={initial?.affectedNetwork} />

                <div className={shared.formGrid}>
                    <Field label="Gravedad">
                        <select
                            value={severity}
                            onChange={event => {
                                const value = event.target.value as Severity

                                setSeverity(value)
                                if (value === 'INFORMATIONAL') setInstant(true)
                            }}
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
                    <Field label="Fecha y hora" hint={`Zona horaria del navegador: ${LOCAL_ZONE}.`}>
                        <input name="timestamp" type="datetime-local" required {...defaults.timestamp} />
                    </Field>
                </div>

                {/* Horas, minutos, «sin retraso» y su explicación van juntos: son una sola respuesta. */}
                <fieldset className={shared.group} aria-describedby={durationHint}>
                    <legend>Duración o retraso</legend>
                    <p id={durationHint} className={shared.groupHint}>
                        Para incidencias pasadas, indica cuánto duraron; para futuras, el retraso previsto.
                    </p>
                    {/* La duración se da en horas y minutos; la app la convierte al formato que guarda el servidor. */}
                    <div className={shared.pair}>
                        <Field label="Horas">
                            <input
                                name="durationHours"
                                type="number"
                                inputMode="numeric"
                                min={0}
                                step={1}
                                required={!instant && !informational}
                                disabled={instant || informational}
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
                                required={!instant && !informational}
                                disabled={instant || informational}
                                defaultValue={defaults.duration.minutes}
                            />
                        </Field>
                    </div>

                    <label className="check">
                        <input
                            type="checkbox"
                            checked={instant}
                            disabled={informational}
                            onChange={event => setInstant(event.target.checked)}
                        />
                        <span>Sin retraso / instantánea</span>
                    </label>

                    {informational && (
                        <Notice>Las incidencias informativas se guardan sin duración.</Notice>
                    )}
                </fieldset>
            </Form>
        </Card>
    )
}
