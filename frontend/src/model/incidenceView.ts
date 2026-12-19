import { causeLabels, severityLabels } from './labels'

import type { Filters } from './types'

/** Lo que muestra el listado de incidencias: filtros, página y si solo salen las vigentes. */
export interface IncidenceView {
    readonly filters: Filters
    /** Página empezando en cero. */
    readonly page: number
    readonly onlyActive: boolean
}

const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/
const HISTORY = 'historial'

function known(value: string | null, labels: Readonly<Record<string, string>>): string {
    return value && Object.hasOwn(labels, value) ? value : ''
}

function date(value: string | null): string {
    return value && ISO_DATE.test(value) && !Number.isNaN(Date.parse(value)) ? value : ''
}

function pageOf(value: string | null): number {
    const page = Number(value)

    return Number.isInteger(page) && page > 1 ? page - 1 : 0
}

/**
 * Lee el listado de la dirección: al volver de una incidencia, recargar o compartir el enlace se ve lo mismo.
 * Un valor desconocido o mal escrito se ignora en lugar de dejar la lista vacía.
 */
export function readIncidenceView(params: URLSearchParams): IncidenceView {
    const map = params.get('mapa')?.trim() ?? ''

    return {
        filters: {
            text: params.get('texto') ?? '',
            map,
            // Las líneas solo tienen sentido dentro de un mapa.
            line: map ? params.getAll('linea').filter(Boolean) : [],
            severity: known(params.get('gravedad'), severityLabels),
            cause: known(params.get('causa'), causeLabels),
            from: date(params.get('desde')),
            to: date(params.get('hasta')),
        },
        page: pageOf(params.get('pagina')),
        onlyActive: params.get('vista') !== HISTORY,
    }
}

/** Escribe el listado como parámetros de la dirección, sin los valores por defecto: la lista sin filtros queda limpia. */
export function writeIncidenceView({ filters, page, onlyActive }: IncidenceView): URLSearchParams {
    const params = new URLSearchParams()
    const single: [string, string][] = [
        ['texto', filters.text],
        ['mapa', filters.map],
        ['gravedad', filters.severity],
        ['causa', filters.cause],
        ['desde', filters.from],
        ['hasta', filters.to],
    ]

    for (const [key, value] of single) {
        if (value) params.set(key, value)
    }

    for (const line of filters.line) params.append('linea', line)

    if (!onlyActive) params.set('vista', HISTORY)
    if (page > 0) params.set('pagina', String(page + 1))

    return params
}

/** Cuántos filtros hay puestos; varias líneas cuentan como un solo filtro. */
export function activeFilters(filters: Filters): number {
    return Object.values(filters).filter(value => value.length > 0).length
}
