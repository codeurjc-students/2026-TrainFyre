import { addressParams } from './lineAddress'
import { PERIOD_PARAMS } from './statistics'

import type { NetworkLine, TransportMap } from './types'

interface BoxType {
    readonly title: string
    /** What the guide says that it is for. */
    readonly hint: string
    /** What it needs to be seen whole, of a line and of a map: a web cannot know how tall the page of another one is. */
    readonly heights: readonly [number, number]
    /** It is of a period, which the web chooses. */
    readonly ofPeriod?: boolean
    /** It compares the lines of a map, so it cannot be of one of them. */
    readonly ofMapOnly?: boolean
    /** It needs to know how the vehicles arrive, which not every operator publishes. */
    readonly needsArrivals?: boolean
}

/**
 * What other webs can show of TrainFyre. Each one is also in the SpaController and in the SecurityConfiguration of the
 * server, which lets them, and only them, be shown inside another web.
 */
const BOXES = {
    estado: { title: 'Estado', hint: 'Cómo va ahora mismo, con su incidencia más grave.', heights: [370, 480] },
    resumen: { title: 'Resumen', hint: 'Su nota de fiabilidad y las cifras del periodo.', heights: [420, 420], ofPeriod: true },
    incidencias: { title: 'Incidencias', hint: 'Qué días hubo incidencias y por qué.', heights: [500, 480], ofPeriod: true },
    puntualidad: { title: 'Puntualidad', hint: 'Cuántos llegan a tiempo y cuánto se retrasan los demás.', heights: [460, 460], ofPeriod: true, needsArrivals: true },
    comparativa: { title: 'Comparativa', hint: 'Las cinco líneas que peor van de todo el mapa.', heights: [540, 540], ofPeriod: true, ofMapOnly: true },
} as const satisfies Record<string, BoxType>

export type BoxKind = keyof typeof BOXES

const DEFAULT_KIND: BoxKind = 'estado'

const boxKinds = Object.keys(BOXES) as readonly BoxKind[]

export function boxTypeOf(kind: BoxKind): BoxType {
    return BOXES[kind]
}

/** The boxes that have something to show of a line or of a whole map. */
export function offeredKinds({ ofLine, arrivals }: { readonly ofLine: boolean, readonly arrivals: boolean }): BoxKind[] {
    return boxKinds.filter(kind => {
        const { ofMapOnly = false, needsArrivals = false } = boxTypeOf(kind)

        return !(ofMapOnly && ofLine) && (arrivals || !needsArrivals)
    })
}

const THEMES = { claro: 'light', oscuro: 'dark' } as const

/** The theme that a web fixes for its box; without it, the box has the one of each reader. */
export type BoxTheme = (typeof THEMES)[keyof typeof THEMES]

/** A box is never of a fixed date, but of the last of these periods that is over. */
export type BoxPeriod = 'WEEK' | 'MONTH'

const PERIODS: readonly BoxPeriod[] = ['WEEK', 'MONTH']
const DEFAULT_PERIOD: BoxPeriod = 'MONTH'

interface BoxOptions {
    readonly kind: BoxKind
    readonly theme?: BoxTheme
    /** Only for the boxes that are of a period. */
    readonly period?: BoxPeriod
}

/** Which box it is, of what and with which theme. */
export interface BoxChoice extends BoxOptions {
    readonly map: Pick<TransportMap, 'provider' | 'externalId' | 'name'>
    readonly line?: Pick<NetworkLine, 'externalId' | 'shortName'>
}

/** What is enough to know the address of a box. */
type BoxPlace = BoxOptions & { readonly map: Pick<TransportMap, 'provider' | 'externalId'>, readonly line?: Pick<NetworkLine, 'externalId'> }

/** The box of a route, if the route is the one of a box. */
export function boxKindOf(path: string): BoxKind | undefined {
    return boxKinds.find(kind => path === `/insertar/${kind}`)
}

/** What an address chooses, with sensible default values for what it does not say. */
export function readBoxOptions(params: URLSearchParams): BoxOptions & { readonly period: BoxPeriod } {
    return {
        kind: boxKinds.find(kind => kind === params.get('recuadro')) ?? DEFAULT_KIND,
        theme: Object.entries(THEMES).find(([name]) => name === params.get('tema'))?.[1],
        period: PERIODS.find(period => PERIOD_PARAMS[period] === params.get('periodo')) ?? DEFAULT_PERIOD,
    }
}

function paramsOf({ kind, map, line, theme, period = DEFAULT_PERIOD }: BoxPlace): URLSearchParams {
    const params = addressParams(map, line)

    for (const [name, value] of Object.entries(THEMES)) if (value === theme) params.set('tema', name)
    if (boxTypeOf(kind).ofPeriod) params.set('periodo', PERIOD_PARAMS[period])

    return params
}

export function boxAddress(place: BoxPlace): string {
    return `/insertar/${place.kind}?${paramsOf(place)}`
}

/** What the address of the guide says of a box that is chosen in it. */
export function guideParams(place: BoxPlace): URLSearchParams {
    return new URLSearchParams([['recuadro', place.kind], ...paramsOf(place)])
}

/** The address of the guide with a box already chosen. */
export function guideAddress(place: BoxPlace): string {
    return `/insertar?${guideParams(place)}`
}

/** What the box shows, for whoever does not see it. */
export function boxTitle({ kind, map, line }: BoxChoice): string {
    const { title, ofMapOnly } = boxTypeOf(kind)

    if (ofMapOnly) return `${title} de las líneas de ${map.name}`

    return line ? `${title} de la línea ${line.shortName}, ${map.name}` : `${title} de ${map.name}`
}

export function boxHeight({ kind, line }: Pick<BoxChoice, 'kind' | 'line'>): number {
    const [ofLine, ofMap] = BOXES[kind].heights

    return line ? ofLine : ofMap
}

const ENTITIES: Readonly<Record<string, string>> = { '&': '&amp;', '"': '&quot;', '<': '&lt;', '>': '&gt;' }

function attribute(value: string): string {
    return value.replaceAll(/[&"<>]/g, character => ENTITIES[character])
}

/** The HTML that another web pastes. `origin` is the site that gives it, so that the box and its links lead to it. */
export function boxCode(choice: BoxChoice, origin: string): string {
    const src = attribute(origin + boxAddress(choice))
    const title = attribute(boxTitle(choice))

    return `<iframe src="${src}" title="${title}" width="100%" height="${boxHeight(choice)}" style="border:0;border-radius:14px;max-width:440px" loading="lazy"></iframe>`
}
