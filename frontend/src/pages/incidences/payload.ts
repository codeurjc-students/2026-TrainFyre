import {
    causeLabels,
    durationFromParts,
    durationParts,
    durationSeconds,
    localInput,
    localToIso,
    parseExternalIds,
    text,
} from '../../model'

import type {
    Cause,
    Incidence,
    IncidenceDetails,
    Severity,
} from '../../model'

interface PayloadContext {
    readonly initial?: Incidence
    readonly severity: Severity
    readonly instant: boolean
}

function readCause(data: FormData): Cause {
    const cause = text(data, 'cause')

    if (!Object.hasOwn(causeLabels, cause)) {
        throw new Error('Selecciona una causa válida.')
    }

    return cause as Cause
}

function readTimestamp(data: FormData, initial?: Incidence): string {
    const input = text(data, 'timestamp')
    // The field arrives without seconds when the stored time does not have them.
    const withSeconds = input.length === 16 ? `${input}:00` : input

    return initial && withSeconds === localInput(initial.occurrence.timestamp)
        ? initial.occurrence.timestamp
        : localToIso(input)
}

/**
 * The duration comes from the hours and minutes fields. If it is the same that the incidence already had, the original
 * is saved: this way the days or the seconds that do not fit in those two fields are not lost.
 */
function readDuration(data: FormData, initial?: Incidence): string {
    const hours = Number(text(data, 'durationHours') || 0)
    const minutes = Number(text(data, 'durationMinutes') || 0)

    if (initial && durationSeconds(initial.occurrence.duration) > 0) {
        const before = durationParts(initial.occurrence.duration)

        if (before.hours === hours && before.minutes === minutes) return initial.occurrence.duration
    }

    return durationFromParts(hours, minutes)
}

/** Validates the incidence form and builds the body that the API expects. */
export function buildIncidencePayload(
    data: FormData,
    { initial, severity, instant }: PayloadContext,
): IncidenceDetails {
    const name = text(data, 'name').trim()
    const summary = text(data, 'summary').trim()
    const provider = text(data, 'provider').trim()
    const mapExternalId = text(data, 'mapExternalId').trim()

    if (!name || !summary) {
        throw new Error('El nombre y la descripción son obligatorios.')
    }

    if (!provider || !mapExternalId) {
        throw new Error('El proveedor y el mapa son obligatorios.')
    }

    const duration =
        instant || severity === 'INFORMATIONAL'
            ? 'PT0S'
            : readDuration(data, initial)

    const seconds = durationSeconds(duration)
    const timestamp = readTimestamp(data, initial)

    if (
        initial?.classification.severity === 'INFORMATIONAL' &&
        severity !== 'INFORMATIONAL' &&
        seconds > 0
    ) {
        throw new Error(
            'Primero guarda la nueva gravedad con duración cero; después podrás cambiar su duración.',
        )
    }

    return {
        affectedNetwork: {
            provider,
            mapExternalId,
            lineExternalIds: parseExternalIds(text(data, 'lineExternalIds')),
        },
        occurrence: {
            timestamp,
            duration,
        },
        description: { name, summary },
        classification: {
            severity,
            cause: readCause(data),
        },
    }
}
