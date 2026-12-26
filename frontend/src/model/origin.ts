export interface Origin {
    readonly from: string
}

const HOME = '/'
/** The pages that only serve to enter an account: once inside, going back to them would make no sense. */
const ACCESS_PAGES = new Set(['/acceso', '/registro', '/confirmar-correo', '/recuperar-contrasena', '/nueva-contrasena'])

/**
 * The page to go back to after signing in from `location`. It travels in the state of the link and not in the address,
 * so nobody can prepare a link that leads somewhere else after signing in.
 */
export function originOf({ pathname, search }: { readonly pathname: string, readonly search: string }): Origin {
    return { from: ACCESS_PAGES.has(pathname) ? HOME : pathname + search }
}

/** Where to go after signing in, with the state that the link to the sign-in page carried. */
export function destinationOf(state: unknown): string {
    const from = (state as Partial<Origin> | null)?.from

    return typeof from === 'string' ? from : HOME
}

/** What a link carries when the page it opens can go back to the one it is in. */
export const FROM_APP = { fromApp: true } as const

/** Whether the page was opened with a link of the app: if so, the previous page of the history is one of ours. */
export function cameFromApp(state: unknown): boolean {
    return (state as Partial<typeof FROM_APP> | null)?.fromApp === true
}
