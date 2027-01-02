/** The sample accounts of the development version; their passwords are public (see docs/EXECUTION.md). */
export const ADMIN = { email: 'admin@trainfyre.test', password: 'admin123456789' }

export const signal = () => AbortSignal.timeout(20_000)

/** So that a test can run twice against the same server. */
export const unique = (name: string) => `${name}-${crypto.randomUUID()}`
