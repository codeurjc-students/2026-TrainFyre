import { API_BASE_URL } from './config'
import { checkSession, getAuthState, logout } from './session'

const REQUEST_TIMEOUT_MS = 25_000
const HTTP_UNAUTHORIZED = 401
const HTTP_TOO_MANY_REQUESTS = 429
const HTTP_SERVER_ERROR = 500
const HTTP_UNAVAILABLE = 503
const SECONDS_PER_MINUTE = 60

const HTTP_MESSAGES = new Map<number, string>([
    [400, 'Revisa los datos e inténtalo de nuevo.'],
    [401, 'Las credenciales son incorrectas o la sesión ya no es válida.'],
    [403, 'Tu cuenta no tiene permiso para hacer esto.'],
    [404, 'No se ha encontrado el recurso.'],
    [409, 'Eso ya existe. Revisa los datos e inténtalo de nuevo.'],
    [413, 'El archivo es demasiado grande.'],
    [415, 'Ese formato de archivo no se admite.'],
    [429, 'Demasiados intentos. Espera un rato antes de volver a probar.'],
])

export class ApiError extends Error {
    readonly status: number
    /** The technical text that the server sends, if any: it is used to explain the error, not to show it. */
    readonly detail?: string

    constructor(status: number, message: string, detail?: string) {
        super(message)
        this.name = 'ApiError'
        this.status = status
        this.detail = detail
    }
}

/** What to say when the server tells in how many seconds to try again, with the header Retry-After. */
function waitMessage(status: number, seconds: number): string | undefined {
    if (Number.isNaN(seconds) || seconds <= 0) return undefined
    if (status === HTTP_UNAVAILABLE) return 'Hay mucha gente entrando ahora mismo. Vuelve a probar en unos segundos.'
    if (status !== HTTP_TOO_MANY_REQUESTS) return undefined

    // The server adds a second so as not to fall short: a whole hour is 60 minutes and not 61.
    const minutes = Math.ceil((seconds - 1) / SECONDS_PER_MINUTE)

    const wait = minutes > 1 ? `${minutes} minutos` : 'un minuto'

    return `Demasiados intentos. Vuelve a probar en ${wait}.`
}

function httpMessage(status: number): string {
    const known = HTTP_MESSAGES.get(status)

    if (known) return known

    return status >= HTTP_SERVER_ERROR
        ? 'Algo ha fallado de nuestro lado. Inténtalo de nuevo en unos minutos.'
        : `Algo ha salido mal (código ${status}). Inténtalo de nuevo.`
}

export interface RequestOptions {
    method?: string
    body?: unknown
    signal?: AbortSignal
    public?: boolean
    token?: string
    /** `blob` to download binary files (JSON by default). */
    responseType?: 'json' | 'blob'
    /** The type accepted as a response; JSON by default. */
    accept?: string
    /** The browser keeps the answer and asks each time whether it has changed; by default it keeps nothing. */
    revalidate?: boolean
}

function resolveToken(options: RequestOptions): string | undefined {
    if (options.public) return undefined

    const token = options.token ?? getAuthState().session?.token

    if (!token) {
        throw new ApiError(HTTP_UNAUTHORIZED, 'Inicia sesión para realizar esta operación.')
    }

    return token
}

/** Joins the cancellation of the caller with a maximum waiting time. */
function withTimeout(external?: AbortSignal) {
    const controller = new AbortController()
    const abort = () => controller.abort()

    if (external?.aborted) controller.abort()
    external?.addEventListener('abort', abort, { once: true })

    const timeout = setTimeout(abort, REQUEST_TIMEOUT_MS)

    return {
        signal: controller.signal,
        dispose() {
            clearTimeout(timeout)
            external?.removeEventListener('abort', abort)
        },
    }
}

/**
 * A `FormData` is sent as it is: the browser sets the multipart `Content-Type` with its boundary. Any other body is
 * serialized as JSON.
 */
function encodeBody(body: unknown, headers: Record<string, string>): BodyInit | undefined {
    if (body === undefined) return undefined
    if (body instanceof FormData) return body

    headers['Content-Type'] = 'application/json'

    return JSON.stringify(body)
}

async function readBody(response: Response, responseType: RequestOptions['responseType']): Promise<unknown> {
    if (responseType === 'blob') return response.blob()

    const raw = await response.text()

    if (!raw) return undefined

    try {
        return JSON.parse(raw)
    } catch {
        return raw
    }
}

function detailOf(data: unknown): string | undefined {
    if (typeof data !== 'object' || data === null || !('detail' in data)) return undefined

    return typeof data.detail === 'string' ? data.detail : undefined
}

function failure({ status, headers }: Response, token: string | undefined, data: unknown): ApiError {
    if (
        status === HTTP_UNAUTHORIZED &&
        token &&
        getAuthState().session?.token === token
    ) {
        logout('Tu sesión ya no es válida. Vuelve a iniciar sesión.')
    }

    return new ApiError(status, waitMessage(status, Number(headers.get('Retry-After'))) ?? httpMessage(status), detailOf(data))
}

function networkFailure(timedOut: boolean): ApiError {
    return new ApiError(
        0,
        timedOut
            ? 'Ha tardado demasiado en responder. Si era un cambio, comprueba si se guardó antes de repetirlo.'
            : 'No se pudo conectar. Comprueba tu conexión e inténtalo de nuevo.',
    )
}

export async function request<T>(
    path: string,
    options: RequestOptions = {},
): Promise<T> {
    checkSession()

    const token = resolveToken(options)
    const { signal, dispose } = withTimeout(options.signal)
    const headers: Record<string, string> = {
        Accept: options.accept ?? (options.responseType === 'blob' ? '*/*' : 'application/json'),
    }

    if (token) headers.Authorization = `Bearer ${token}`

    const body = encodeBody(options.body, headers)

    try {
        const response = await fetch(`${API_BASE_URL}${path}`, {
            method: options.method ?? 'GET',
            headers,
            body,
            signal,
            credentials: 'omit',
            cache: options.revalidate ? 'no-cache' : 'no-store',
        })

        const data = await readBody(response, options.responseType)

        if (!response.ok) throw failure(response, token, data)

        return data as T
    } catch (error) {
        if (error instanceof ApiError) throw error
        if (options.signal?.aborted) throw error

        throw networkFailure(signal.aborted)
    } finally {
        dispose()
    }
}
