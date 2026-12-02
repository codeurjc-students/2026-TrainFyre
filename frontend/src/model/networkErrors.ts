/** Qué operación falló: el mismo código HTTP significa cosas distintas según lo que se intentaba. */
export type NetworkOperation =
    | 'create-map'
    | 'update-map'
    | 'delete-map'
    | 'create-line'
    | 'update-line'
    | 'delete-line'

const HTTP_BAD_REQUEST = 400
const HTTP_NOT_FOUND = 404
const HTTP_CONFLICT = 409

const OUTDATED = 'Alguien ha modificado esto mientras lo editabas. Recarga y vuelve a intentarlo.'

/** Pistas del mensaje del servidor (en inglés) para decir qué campo está mal sin enseñar el original. */
const BAD_VALUE_HINTS: ReadonlyArray<readonly [RegExp, string]> = [
    [/time-?zone|zone id|zoneid/i, 'La zona horaria no es válida. Elige una de la lista.'],
    [/website|uri|url|scheme|http/i, 'La web debe ser una dirección que empiece por http:// o https://.'],
    [/country|iso 3166/i, 'El país debe ser un código de dos letras. Elige uno de la lista.'],
    [/color|hex/i, 'Los colores deben tener seis dígitos hexadecimales, por ejemplo 004B8D.'],
    [/provider|external ?id|source/i, 'El proveedor y el identificador no pueden estar vacíos ni llevar barras.'],
    [/name/i, 'Indica al menos el nombre corto o el nombre largo.'],
]

function conflict(operation: NetworkOperation, detail: string): string {
    if (/last update|modified by another|retry/i.test(detail)) return OUTDATED
    if (/already exists/i.test(detail)) {
        return operation.endsWith('line')
            ? 'Ya existe una línea con ese identificador en este mapa.'
            : 'Ya hay un mapa con ese proveedor y ese identificador.'
    }

    return OUTDATED
}

function badRequest(detail: string): string {
    const hint = BAD_VALUE_HINTS.find(([pattern]) => pattern.test(detail))

    return hint ? hint[1] : 'Revisa los datos: el servidor ha rechazado alguno de los valores.'
}

/**
 * Traduce un error de las escrituras de mapas y líneas a un mensaje para quien administra, sin jerga.
 * Devuelve `fallback` cuando el código no tiene una explicación mejor que la genérica.
 */
export function networkErrorMessage(
    operation: NetworkOperation,
    status: number,
    detail: string | undefined,
    fallback: string,
): string {
    if (status === HTTP_CONFLICT) return conflict(operation, detail ?? '')
    if (status === HTTP_NOT_FOUND) return 'Ese mapa o esa línea ya no existe.'
    if (status === HTTP_BAD_REQUEST) return badRequest(detail ?? '')

    return fallback
}
