/** What leaves a stop of a line next. Pure logic. */
import { dayPhrase, timeLabel } from './datetime'
import { wayOf } from './lineWay'
import { delayLabel } from './runningTrains'

import type { LineItinerary } from './lineStops'
import type { Departure } from './types'

/** A departure in the direction on screen. */
export interface LineDeparture extends Pick<Departure, 'plannedAt' | 'expectedAt' | 'status'> {
    readonly id: string
    /** Its last stop, if it is not the one of the route. */
    readonly destination?: string
}

/** The cancelled ones do not count: whoever waits needs the ones that leave. */
const SHOWN = 4

/** The next ones that go the way of a route, and the cancelled ones between them. They come in order. */
export function departuresOf(departures: readonly Departure[], itinerary: LineItinerary, routeIndex: number): LineDeparture[] {
    const all = departures.flatMap(({ tripExternalId, stopExternalIds, plannedAt, expectedAt, status }) => {
        const way = wayOf(stopExternalIds, itinerary, routeIndex)

        return way ? [{ id: tripExternalId, plannedAt, expectedAt, status, destination: way.destination }] : []
    })
    const last = all.filter(({ status }) => status !== 'CANCELLED')[SHOWN - 1]

    return last ? all.slice(0, all.indexOf(last) + 1) : all
}

const MINUTE_MS = 60_000
/** From here on, the hour says more than the minutes left. */
const MINUTES_SAID = 60

const NOTES = { CANCELLED: 'Cancelado', UNCONFIRMED: 'Sin confirmar', SCHEDULED: 'Según horario' } as const

function noteOf({ status, plannedAt, expectedAt }: LineDeparture): string {
    return status === 'EXPECTED' ? delayLabel((Date.parse(expectedAt) - Date.parse(plannedAt)) / 1000) : NOTES[status]
}

/** What is said of a departure; what there is no need to say is empty. */
export interface DepartureTexts {
    /** Only if it is not today. */
    readonly day: string
    readonly time: string
    /** How long is left, in the next hour. */
    readonly wait: string
    readonly note: string
}

export function departureTexts(departure: LineDeparture, now: number, zone?: string): DepartureTexts {
    const at = new Date(departure.expectedAt)
    const minutes = Math.floor((at.getTime() - now) / MINUTE_MS)
    const soon = minutes < MINUTES_SAID
    const day = soon ? 'hoy' : dayPhrase(at, new Date(now), zone)
    const wait = minutes < 1 ? 'Ahora' : `en ${minutes} min`

    return {
        day: day === 'hoy' ? '' : day.charAt(0).toUpperCase() + day.slice(1),
        time: timeLabel(at, zone),
        wait: soon && departure.status !== 'CANCELLED' ? wait : '',
        note: noteOf(departure),
    }
}
