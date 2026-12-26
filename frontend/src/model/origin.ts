export interface Origin {
    readonly from: string
}

/** The page to go back to after signing in from `location`. */
export function originOf({ pathname }: { readonly pathname: string, readonly search: string }): Origin {
    return { from: pathname }
}

/** Where to go after signing in, with the state that the link to the sign-in page carried. */
export function destinationOf(_state: unknown): string {
    return '/cuenta'
}
