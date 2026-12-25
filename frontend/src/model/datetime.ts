const SECONDS_PER_MINUTE = 60
const MINUTES_PER_HOUR = 60
const SECONDS_PER_HOUR = 3600
const SECONDS_PER_DAY = 86_400
const DEFAULT_EXPIRATION_MS = 30 * 24 * 60 * 60 * 1000

// java.time.Duration: days, hours, minutes and seconds; no months or years.
const DURATION_DATE_PART = /^(?:(\d+)D)?$/
const DURATION_TIME_PART = /^(?:(\d+)H)?(?:(\d+)M)?(?:(\d+(?:\.\d{1,9})?)S)?$/
const INVALID_DURATION = 'Duración no válida. Ejemplos: PT0S, PT15M, PT1H30M o P1D.'

function splitDuration(value: string): [datePart: string, timePart: string] {
    if (!value.startsWith('P')) throw new Error(INVALID_DURATION)

    const body = value.slice(1)
    const separator = body.indexOf('T')

    if (separator === -1) return [body, '']

    const timePart = body.slice(separator + 1)

    // "PT" and "P1DT" are not valid durations.
    if (!timePart) throw new Error(INVALID_DURATION)

    return [body.slice(0, separator), timePart]
}

export function durationSeconds(value: string): number {
    const [datePart, timePart] = splitDuration(value)
    const date = DURATION_DATE_PART.exec(datePart)
    const time = DURATION_TIME_PART.exec(timePart)

    if (!date || !time) throw new Error(INVALID_DURATION)

    const [days, hours, minutes, seconds] = [date[1], time[1], time[2], time[3]]

    if (![days, hours, minutes, seconds].some(Boolean)) {
        throw new Error(INVALID_DURATION)
    }

    const total =
        Number(days || 0) * SECONDS_PER_DAY +
        Number(hours || 0) * SECONDS_PER_HOUR +
        Number(minutes || 0) * SECONDS_PER_MINUTE +
        Number(seconds || 0)

    if (!Number.isFinite(total)) {
        throw new TypeError('Duración fuera de rango.')
    }

    return total
}

/** A duration in hours and minutes, to edit it in two fields; loose seconds are rounded to the minute. */
export function durationParts(value: string): { readonly hours: number, readonly minutes: number } {
    const minutes = Math.round(durationSeconds(value) / SECONDS_PER_MINUTE)

    return { hours: Math.floor(minutes / MINUTES_PER_HOUR), minutes: minutes % MINUTES_PER_HOUR }
}

/** The ISO 8601 duration of some hours and minutes (`PT1H30M`, `PT45M`, `PT2H`), without anyone having to write it. */
export function durationFromParts(hours: number, minutes: number): string {
    const valid = Number.isInteger(hours) && Number.isInteger(minutes) && hours >= 0 && minutes >= 0 && minutes < MINUTES_PER_HOUR

    if (!valid) throw new Error('Indica las horas y los minutos con números enteros; los minutos, de 0 a 59.')
    if (hours === 0 && minutes === 0) throw new Error('Indica cuánto dura (al menos 1 minuto) o marca «Sin retraso».')

    const hoursPart = hours ? `${hours}H` : ''
    const minutesPart = minutes ? `${minutes}M` : ''

    return `PT${hoursPart}${minutesPart}`
}

/** From here on a duration is said in days: «13375 h 9 min» cannot be read, «557 d» can. */
const LONG_DURATION = 2 * SECONDS_PER_DAY

/** The days and, while they are few, the hours left over; with many days the hours no longer matter. */
function daysLabel(seconds: number): string {
    const days = Math.floor(seconds / SECONDS_PER_DAY)
    const hours = Math.floor((seconds % SECONDS_PER_DAY) / SECONDS_PER_HOUR)

    return days < DAYS_WITH_HOURS && hours ? `${days} d ${hours} h` : `${days} d`
}

const DAYS_WITH_HOURS = 10

export function durationLabel(value: string): string {
    try {
        const seconds = durationSeconds(value)

        if (seconds === 0) return 'Sin retraso'
        if (seconds >= LONG_DURATION) return daysLabel(seconds)

        const hours = Math.floor(seconds / SECONDS_PER_HOUR)
        const minutes = Math.floor((seconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE)
        const rest = Number((seconds % SECONDS_PER_MINUTE).toFixed(9))

        return [
            hours ? `${hours} h` : '',
            minutes ? `${minutes} min` : '',
            rest ? `${rest} s` : '',
        ].filter(Boolean).join(' ')
    } catch {
        return value
    }
}

/**
 * Removes the region suffix `[Europe/Madrid]` of a Java ZonedDateTime. A regular expression with backtracking is
 * avoided so that the cost is linear.
 */
export function stripZone(value: string): string {
    const close = value.length - 1

    if (value[close] !== ']') return value

    const open = value.indexOf('[', value.lastIndexOf(']', close - 1) + 1)

    return open !== -1 && open < close - 1 ? value.slice(0, open) : value
}

const wallClocks = new Map<string, Intl.DateTimeFormat>()

/** The clock of a zone. It is kept, because creating one is slow and a list needs hundreds of dates. */
function wallClockOf(zone: string): Intl.DateTimeFormat {
    const known = wallClocks.get(zone)

    if (known) return known

    const created = new Intl.DateTimeFormat('en-US', {
        timeZone: zone,
        hourCycle: 'h23',
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit',
    })

    wallClocks.set(zone, created)
    return created
}

/** Whether the browser knows a time zone: a name such as `Europe/Madrid` or, in the recent ones, an offset. */
export function isKnownZone(zone: string | undefined): zone is string {
    if (!zone) return false

    try {
        wallClockOf(zone)
        return true
    } catch {
        return false
    }
}

/**
 * A date as the clocks of a zone show it (the ones of the device if none is given), in the format of a form field:
 * `2026-12-25T10:00:00`.
 */
export function localInput(value: string, zone = localZone()): string {
    const date = new Date(stripZone(value))

    if (Number.isNaN(date.getTime())) return ''

    const parts = Object.fromEntries(wallClockOf(zone).formatToParts(date).map(part => [part.type, part.value]))

    return `${parts.year}-${parts.month}-${parts.day}T${parts.hour}:${parts.minute}:${parts.second}`
}

/** How far the clocks of a zone are from UTC at an instant, in milliseconds. */
function offsetAt(instant: number, zone: string): number {
    return Date.parse(`${localInput(new Date(instant).toISOString(), zone)}Z`) - instant
}

/**
 * The instant of a date and time typed in a form, read in the clocks of a zone (the ones of the device if none is
 * given). In the hour that happens twice when the clocks go back, it is the first one.
 */
export function localToIso(value: string, zone = localZone()): string {
    // As if it were UTC: the instant is this one minus the offset of the zone, which can only change that day.
    const asUtc = Date.parse(`${value}Z`)

    if (!value || Number.isNaN(asUtc)) {
        throw new Error('Introduce una fecha y hora válidas.')
    }

    const typed = value.length === 16 ? `${value}:00` : value
    const found = [offsetAt(asUtc - DAY, zone), offsetAt(asUtc + DAY, zone)]
        .map(offset => new Date(asUtc - offset).toISOString())
        .sort((a, b) => a.localeCompare(b))
        .find(candidate => localInput(candidate, zone) === typed)

    // The clocks skip some times when they go forward.
    if (!found) {
        throw new Error(
            'Esta fecha u hora local no es válida, posiblemente por el cambio horario.',
        )
    }

    return found
}

export function displayDate(value: string, zone?: string): string {
    const date = new Date(stripZone(value))

    if (Number.isNaN(date.getTime())) return value

    // The hour with two digits, as on the station boards («00:05», not «0:05»): a single way of writing it in the whole
    // app.
    return `${date.toLocaleDateString('es-ES', { day: 'numeric', month: 'short', year: 'numeric', timeZone: zone })}, ${timeLabel(date, zone)}`
}

export function defaultExpiration(now = new Date()): string {
    return new Date(now.getTime() + DEFAULT_EXPIRATION_MS).toISOString()
}

/** A time of day (`07:00` or `07:00:30`) always with seconds: `07:00:00`. */
export function clock(value: string): string {
    const match = /^(\d{2}:\d{2})(:\d{2})?/.exec(value)

    return match ? `${match[1]}${match[2] ?? ':00'}` : '00:00:00'
}

/** A time of day to be read: `07:00`, with seconds only if it has them (`07:00:30`). */
export function clockLabel(value: string): string {
    const time = clock(value)

    return time.endsWith(':00') ? time.slice(0, 5) : time
}

export function normalizeClock(value: string): string {
    const result = value.length === 5 ? `${value}:00` : value
    const invalid = 'Introduce una hora válida.'

    if (!/^\d{2}:\d{2}:\d{2}$/.test(result)) {
        throw new Error(invalid)
    }

    const [hour, minute, second] = result.split(':').map(Number)

    if (hour > 23 || minute > 59 || second > 59) {
        throw new Error(invalid)
    }

    return result
}

/** Identifier of the time zone of the browser, e.g. `Europe/Madrid`. */
export function localZone(): string {
    return Intl.DateTimeFormat().resolvedOptions().timeZone
}

const MINUTE = 60_000
const HOUR = 60 * MINUTE
const DAY = 24 * HOUR

/** How long ago something was, to read it at a glance: «ahora mismo», «hace 3 min», «hace 2 h», «hace 4 d». */
export function ageLabel(milliseconds: number): string {
    if (milliseconds < MINUTE) return 'ahora mismo'
    if (milliseconds < HOUR) return `hace ${Math.floor(milliseconds / MINUTE)} min`
    if (milliseconds < DAY) return `hace ${Math.floor(milliseconds / HOUR)} h`

    return `hace ${Math.floor(milliseconds / DAY)} d`
}

/** Time in 24 h format, e.g. `10:30`, in a zone or in the one of the device. */
export function timeLabel(value: Date | string, zone?: string): string {
    const date = typeof value === 'string' ? new Date(stripZone(value)) : value

    return date.toLocaleTimeString('es-ES', { hour: '2-digit', minute: '2-digit', hourCycle: 'h23', timeZone: zone })
}

/** The day of a date in a zone, counted from 1970, and its year. */
function calendarDay(date: Date, zone?: string): { readonly number: number, readonly year: string } {
    const day = localInput(date.toISOString(), zone).slice(0, 10)

    return { number: Date.parse(day) / DAY, year: day.slice(0, 4) }
}

/** How many days have started since a date, in the calendar of a zone: 0 if it is today, negative if it is to come. */
export function daysSince(date: Date, now: Date, zone?: string): number {
    return calendarDay(now, zone).number - calendarDay(date, zone).number
}

/** The day of a date in words relative to now: «hoy», «mañana», «ayer», «el 24 dic» or, in another year, «el 24 dic 2027». */
export function dayPhrase(date: Date, now = new Date(), zone?: string): string {
    const day = calendarDay(date, zone)
    const today = calendarDay(now, zone)

    switch (day.number - today.number) {
        case 0: return 'hoy'
        case 1: return 'mañana'
        case -1: return 'ayer'
    }

    const year = day.year === today.year ? undefined : 'numeric'

    return `el ${date.toLocaleDateString('es-ES', { day: 'numeric', month: 'short', year, timeZone: zone }).replace('.', '')}`
}

/** Until when something in progress lasts, with the day whenever it is not today: «Hasta mañana a las 08:45». */
export function endLabel(end: Date, now = new Date(), zone?: string): string {
    const day = dayPhrase(end, now, zone)

    return day === 'hoy' ? `Hasta las ${timeLabel(end, zone)}` : `Hasta ${day} a las ${timeLabel(end, zone)}`
}

/**
 * Whose hour it is, to put it after a time of a place: nothing if the clocks of the device show the same one, and the
 * device itself if nobody knows the zone of the place.
 */
export function zoneNote(instant: Date, zone: string | undefined): string {
    if (!zone) return ' (hora de tu dispositivo)'

    const value = instant.toISOString()

    if (localInput(value, zone) === localInput(value)) return ''

    // «Europe/Madrid» is named by its city; an offset has no name.
    const city = zone.includes('/') ? zone.slice(zone.lastIndexOf('/') + 1).replaceAll('_', ' ') : ''

    return city ? ` (hora de ${city})` : ' (hora del lugar)'
}
