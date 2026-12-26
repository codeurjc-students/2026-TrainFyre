const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i
// The same form that the backend accepts: words separated by dots, an @ and a domain with an extension.
const EMAIL_PATTERN = /^[a-z0-9_%+-]+(?:\.[a-z0-9_%+-]+)*@(?:[a-z0-9-]+\.)+[a-z]{2,}$/
const EMAIL_MAX_LENGTH = 254
const INTEGER_PATTERN = /^-?\d+$/

export const PASSWORD_MISMATCH = 'Las contraseñas no coinciden.'

export function messageOf(error: unknown): string {
    return error instanceof Error ? error.message : 'Ha ocurrido un error inesperado.'
}

export function text(data: FormData, name: string): string {
    const value = data.get(name)

    return typeof value === 'string' ? value : ''
}

export function isUuid(value: string): boolean {
    return UUID_PATTERN.test(value)
}

export function parseId(value: string): number {
    if (!INTEGER_PATTERN.test(value.trim())) {
        throw new Error('Los IDs deben ser números enteros.')
    }

    const number = Number(value)

    if (!Number.isSafeInteger(number)) {
        throw new TypeError('El ID excede el rango de enteros seguro del navegador.')
    }

    return number
}

export function parseIds(value: string): number[] {
    if (!value.trim()) {
        throw new Error('Indica al menos una línea.')
    }

    return [...new Set(value.split(',').map(item => parseId(item)))]
}

export function parseExternalIds(value: string): string[] {
    const ids = value.split(',').map(item => item.trim()).filter(Boolean)

    if (!ids.length) {
        throw new Error('Indica al menos una línea.')
    }

    return [...new Set(ids)]
}

/** The email as the backend stores it: without surrounding spaces and in lowercase. */
export function validateEmail(value: string): string {
    const email = value.trim().toLowerCase()

    if (email.length > EMAIL_MAX_LENGTH || !EMAIL_PATTERN.test(email)) {
        throw new Error('Escribe un correo electrónico válido, por ejemplo nombre@dominio.es.')
    }

    return email
}

export function validatePassword(value: string): string {
    if (!value.trim() || value.length < 12 || value.length > 128) {
        throw new Error(
            'La contraseña debe tener entre 12 y 128 caracteres y no puede contener solo espacios.',
        )
    }

    return value
}

/** The password chosen in a form that asks for it twice. */
export function validateNewPassword(data: FormData): string {
    const password = validatePassword(text(data, 'password'))

    if (password !== text(data, 'confirmation')) {
        throw new Error(PASSWORD_MISMATCH)
    }

    return password
}

export function validateNewCredentials(data: FormData): { email: string; password: string } {
    return { email: validateEmail(text(data, 'email')), password: validateNewPassword(data) }
}
