interface Address {
    search: string
    hash: string
}

/**
 * The token that the link of an email has in its address. It goes after `#`, which the browser does not send to the server; the
 * emails of the versions before 1.0.0 have it after `?`.
 */
export function linkToken({ search, hash }: Address): string | null {
    return new URLSearchParams(hash.slice(1)).get('token') ?? new URLSearchParams(search).get('token')
}
