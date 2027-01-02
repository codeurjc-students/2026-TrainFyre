import {
    clock,
    defaultExpiration,
    localInput,
    localToIso,
    localZone,
    normalizeClock,
    stripZone,
} from './datetime'
import { dayLabels } from './labels'
import { parseIds, text } from './validation'

import type { Day, Subscription, UpdateUser } from './types'

/** How many alerts an account can have, as the server requires. */
export const MAX_ALERTS = 20

/** The time as it arrived if it has not changed (`07:00` and `07:00:00` are the same time), or the new one. */
function keepTime(time: string, original?: string): string {
    return original && clock(original) === time ? original : time
}

function resolveExpiration(input: string, original?: Subscription): string {
    if (original && input === localInput(original.expiration)) {
        return original.expiration
    }

    return input ? localToIso(input) : defaultExpiration()
}

function readDays(data: FormData): Day[] {
    const days = data.getAll('days').map(String) as Day[]

    if (!days.length || days.some(day => !Object.hasOwn(dayLabels, day))) {
        throw new Error('Selecciona al menos un día válido.')
    }

    return [...new Set(days)]
}

export function makeSubscription(
    data: FormData,
    original?: Subscription,
): Subscription {
    const start = normalizeClock(text(data, 'startTime'))
    const end = normalizeClock(text(data, 'endTime'))

    if (end <= start) {
        throw new Error(
            'La hora de fin tiene que ser posterior a la de inicio. Para cubrir la medianoche, crea dos alertas.',
        )
    }

    const days = readDays(data)
    const expiration = resolveExpiration(text(data, 'expiration'), original)

    if (new Date(stripZone(expiration)).getTime() <= Date.now()) {
        throw new Error('La fecha para dejar de avisarte tiene que estar en el futuro.')
    }

    return {
        lines: parseIds(data.getAll('lines').map(String).join(',')),
        startTime: keepTime(start, original?.startTime),
        endTime: keepTime(end, original?.endTime),
        // A new alert uses the time zone of whoever creates it; when edited it keeps its own.
        zone: original?.zone ?? localZone(),
        daysOfTheWeek: days,
        expiration,
    }
}

function canonical(value: Subscription): Subscription {
    return {
        ...value,
        lines: [...value.lines].sort((x, y) => x - y),
        startTime: clock(value.startTime),
        endTime: clock(value.endTime),
        daysOfTheWeek: [...value.daysOfTheWeek].sort((x, y) => x.localeCompare(y)),
        // The same instant can be written with or without milliseconds.
        expiration: String(new Date(stripZone(value.expiration)).getTime()),
    }
}

export function sameSubscription(a: Subscription, b: Subscription): boolean {
    return JSON.stringify(canonical(a)) === JSON.stringify(canonical(b))
}

/** Stable and comparable key of a subscription (independent of the order). */
export function subscriptionKey(value: Subscription): string {
    return JSON.stringify(canonical(value))
}

export function subscriptionPatch(
    original: Subscription | undefined,
    next: Subscription,
): UpdateUser | null {
    if (original && sameSubscription(original, next)) return null

    return {
        alertSubscriptionListToAdd: [next],
        ...(original ? { alertSubscriptionListToDelete: [original] } : {}),
    }
}
