import { addressParams } from './lineAddress'

import type { NetworkLine, TransportMap } from './types'

/** What other webs can show of TrainFyre. Each one is also a route of the SpaController, which lets them be shown apart. */
const BOXES = {
    estado: { title: 'Estado', lineHeight: 370, mapHeight: 480 },
} as const

export type BoxKind = keyof typeof BOXES

const THEMES = { claro: 'light', oscuro: 'dark' } as const

/** The theme that a web fixes for its box; without it, the box has the one of each reader. */
export type BoxTheme = (typeof THEMES)[keyof typeof THEMES]

/** Which box it is, of what and with which theme. */
export interface BoxChoice {
    readonly kind: BoxKind
    readonly map: Pick<TransportMap, 'provider' | 'externalId' | 'name'>
    readonly line?: Pick<NetworkLine, 'externalId' | 'shortName'>
    readonly theme?: BoxTheme
}

/** The box of a route, if the route is the one of a box. */
export function boxKindOf(path: string): BoxKind | undefined {
    return (Object.keys(BOXES) as BoxKind[]).find(kind => path === `/insertar/${kind}`)
}

export function themeOf(params: URLSearchParams): BoxTheme | undefined {
    return Object.entries(THEMES).find(([name]) => name === params.get('tema'))?.[1]
}

export function boxAddress({ kind, map, line, theme }: Omit<BoxChoice, 'map'> & { readonly map: Pick<TransportMap, 'provider' | 'externalId'> }): string {
    const params = addressParams(map, line)

    for (const [name, value] of Object.entries(THEMES)) if (value === theme) params.set('tema', name)

    return `/insertar/${kind}?${params}`
}

/** What the box shows, for whoever does not see it. */
export function boxTitle({ kind, map, line }: BoxChoice): string {
    const { title } = BOXES[kind]

    return line ? `${title} de la línea ${line.shortName}, ${map.name}` : `${title} de ${map.name}`
}

/** What the box needs to be seen whole: a web cannot know how tall the page of another one is. */
export function boxHeight({ kind, line }: Pick<BoxChoice, 'kind' | 'line'>): number {
    return line ? BOXES[kind].lineHeight : BOXES[kind].mapHeight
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
