const PAD_LENGTH = 2
const SECONDS_PER_MINUTE = 60
const MINUTES_PER_HOUR = 60
const SECONDS_PER_HOUR = 3600
const SECONDS_PER_DAY = 86_400
const DEFAULT_EXPIRATION_MS = 30 * 24 * 60 * 60 * 1000

// java.time.Duration: días, horas, minutos y segundos; no meses o años.
const DURATION_DATE_PART = /^(?:(\d+)D)?$/
const DURATION_TIME_PART = /^(?:(\d+)H)?(?:(\d+)M)?(?:(\d+(?:\.\d{1,9})?)S)?$/
const INVALID_DURATION = 'Duración no válida. Ejemplos: PT0S, PT15M, PT1H30M o P1D.'

function pad(number: number): string {
    return String(number).padStart(PAD_LENGTH, '0')
}

function splitDuration(value: string): [datePart: string, timePart: string] {
    if (!value.startsWith('P')) throw new Error(INVALID_DURATION)

    const body = value.slice(1)
    const separator = body.indexOf('T')

    if (separator === -1) return [body, '']

    const timePart = body.slice(separator + 1)

    // "PT" y "P1DT" no son duraciones válidas.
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

/** Una duración en horas y minutos, para editarla en dos campos; los segundos sueltos se redondean al minuto. */
export function durationParts(value: string): { readonly hours: number, readonly minutes: number } {
    const minutes = Math.round(durationSeconds(value) / SECONDS_PER_MINUTE)

    return { hours: Math.floor(minutes / MINUTES_PER_HOUR), minutes: minutes % MINUTES_PER_HOUR }
}

/** La duración ISO 8601 de unas horas y minutos (`PT1H30M`, `PT45M`, `PT2H`), sin que nadie tenga que escribirla. */
export function durationFromParts(hours: number, minutes: number): string {
    const valid = Number.isInteger(hours) && Number.isInteger(minutes) && hours >= 0 && minutes >= 0 && minutes < MINUTES_PER_HOUR

    if (!valid) throw new Error('Indica las horas y los minutos con números enteros; los minutos, de 0 a 59.')
    if (hours === 0 && minutes === 0) throw new Error('Indica cuánto dura (al menos 1 minuto) o marca «Sin retraso».')

    const hoursPart = hours ? `${hours}H` : ''
    const minutesPart = minutes ? `${minutes}M` : ''

    return `PT${hoursPart}${minutesPart}`
}

/** Desde aquí una duración se dice en días: «13375 h 9 min» no se lee, «557 d» sí. */
const LONG_DURATION = 2 * SECONDS_PER_DAY

/** Los días y, mientras sean pocos, las horas que sobran; con muchos días las horas ya no importan. */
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
 * Elimina el sufijo de región `[Europe/Madrid]` de un ZonedDateTime de Java.
 * Se evita una expresión regular con retroceso para que el coste sea lineal.
 */
export function stripZone(value: string): string {
    const close = value.length - 1

    if (value[close] !== ']') return value

    const open = value.indexOf('[', value.lastIndexOf(']', close - 1) + 1)

    return open !== -1 && open < close - 1 ? value.slice(0, open) : value
}

export function localInput(value: string): string {
    const date = new Date(stripZone(value))

    if (Number.isNaN(date.getTime())) return ''

    return (
        `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}` +
        `T${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
    )
}

export function localToIso(value: string): string {
    const date = new Date(value)

    if (!value || Number.isNaN(date.getTime())) {
        throw new Error('Introduce una fecha y hora válidas.')
    }

    // Detecta horas inexistentes durante el cambio al horario de verano.
    const normalizedInput = value.length === 16 ? `${value}:00` : value

    if (localInput(date.toISOString()) !== normalizedInput) {
        throw new Error(
            'Esta fecha u hora local no es válida, posiblemente por el cambio horario.',
        )
    }

    return date.toISOString()
}

export function displayDate(value: string): string {
    const date = new Date(stripZone(value))

    if (Number.isNaN(date.getTime())) return value

    // La hora con dos cifras, como en los paneles («00:05», no «0:05»): una sola forma de escribirla en toda la app.
    return `${date.toLocaleDateString('es-ES', { day: 'numeric', month: 'short', year: 'numeric' })}, ${timeLabel(date)}`
}

export function defaultExpiration(now = new Date()): string {
    return new Date(now.getTime() + DEFAULT_EXPIRATION_MS).toISOString()
}

/** Una hora del día (`07:00` o `07:00:30`) siempre con segundos: `07:00:00`. */
export function clock(value: string): string {
    const match = /^(\d{2}:\d{2})(:\d{2})?/.exec(value)

    return match ? `${match[1]}${match[2] ?? ':00'}` : '00:00:00'
}

/** Una hora del día para leerla: `07:00`, con segundos solo si los tiene (`07:00:30`). */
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

/** Identificador de la zona horaria del navegador, p. ej. `Europe/Madrid`. */
export function localZone(): string {
    return Intl.DateTimeFormat().resolvedOptions().timeZone
}

const MINUTE = 60_000
const HOUR = 60 * MINUTE
const DAY = 24 * HOUR

/** Cuánto hace de algo, para leerlo de un vistazo: «ahora mismo», «hace 3 min», «hace 2 h», «hace 4 d». */
export function ageLabel(milliseconds: number): string {
    if (milliseconds < MINUTE) return 'ahora mismo'
    if (milliseconds < HOUR) return `hace ${Math.floor(milliseconds / MINUTE)} min`
    if (milliseconds < DAY) return `hace ${Math.floor(milliseconds / HOUR)} h`

    return `hace ${Math.floor(milliseconds / DAY)} d`
}

/** Hora local en formato 24 h, p. ej. `10:30`. */
export function timeLabel(value: Date | string): string {
    const date = typeof value === 'string' ? new Date(stripZone(value)) : value

    return date.toLocaleTimeString('es-ES', { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' })
}

function startOfDay(date: Date, offsetDays = 0): number {
    return new Date(date.getFullYear(), date.getMonth(), date.getDate() + offsetDays).getTime()
}

/** El día de una fecha en palabras respecto a ahora: «hoy», «mañana», «ayer» o «el 24 dic». */
export function dayPhrase(date: Date, now = new Date()): string {
    const day = startOfDay(date)

    if (day === startOfDay(now)) return 'hoy'
    if (day === startOfDay(now, 1)) return 'mañana'
    if (day === startOfDay(now, -1)) return 'ayer'

    return `el ${date.toLocaleDateString('es-ES', { day: 'numeric', month: 'short' }).replace('.', '')}`
}

/** Hasta cuándo dura algo que está en marcha, con el día siempre que no sea hoy: «Hasta mañana a las 08:45». */
export function endLabel(end: Date, now = new Date()): string {
    const day = dayPhrase(end, now)

    return day === 'hoy' ? `Hasta las ${timeLabel(end)}` : `Hasta ${day} a las ${timeLabel(end)}`
}
