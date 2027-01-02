import type { UserDetails } from '../model'

export interface Session {
    id: string
    token: string
    deadline: number
    user: UserDetails
}

interface AuthState {
    session: Session | null
    notice: string
    /** The notice confirms a completed action; App shows it with a mark that is drawn. */
    success: boolean
}

const SESSION_STORAGE_KEY = 'trainfyre.session'

function storedSession(): Session | null {
    try {
        const value = globalThis.sessionStorage.getItem(SESSION_STORAGE_KEY)
        if (!value) return null

        const session = JSON.parse(value) as Session
        return session.deadline > Date.now() ? session : null
    } catch {
        return null
    }
}

function storeSession(session: Session | null) {
    try {
        if (session) {
            globalThis.sessionStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(session))
        } else {
            globalThis.sessionStorage.removeItem(SESSION_STORAGE_KEY)
        }
    } catch {
        // The session in memory still works if the browser blocks the storage.
    }
}

let state: AuthState = { session: storedSession(), notice: '', success: false }
let authGeneration = 0

const listeners = new Set<() => void>()

export const getAuthState = () => state

export function subscribeAuth(listener: () => void) {
    listeners.add(listener)

    return () => {
        listeners.delete(listener)
    }
}

function emit(next: AuthState) {
    state = next

    for (const listener of listeners) listener()
}

export function notify(notice: string) {
    emit({ ...state, notice, success: false })
}

/** Notice of a completed action (save, create, delete). */
export function notifySuccess(notice: string) {
    emit({ ...state, notice, success: true })
}

export function logout(notice = 'Has cerrado la sesión.') {
    authGeneration++
    storeSession(null)
    emit({ session: null, notice, success: false })
}

/** The tabs of the browser tell each other here which account has signed out. */
const signOuts = typeof BroadcastChannel === 'undefined' ? null : new BroadcastChannel('trainfyre.sign-out')

signOuts?.addEventListener('message', ({ data: accountId }: MessageEvent<string>) => {
    if (state.session?.id === accountId) logout()
})

/** Closes the session because the user asks for it, also in the other tabs, which have their own copy. */
export function signOut() {
    const accountId = state.session?.id
    logout()
    if (accountId) signOuts?.postMessage(accountId)
}

export function checkSession() {
    if (state.session && Date.now() >= state.session.deadline) {
        logout('Tu sesión ha caducado. Vuelve a iniciar sesión.')
    }
}

/** Marks the start of a login. Any later logout invalidates the attempt. */
export function beginLogin(): number {
    return ++authGeneration
}

export function isCurrentLogin(attempt: number): boolean {
    return attempt === authGeneration
}

export function publishSession(session: Session) {
    storeSession(session)
    emit({ notice: '', success: false, session })
}

/** Changes the session in use, also the copy that is read after reloading the page. */
function replaceSession(session: Session) {
    storeSession(session)
    emit({ ...state, session })
}

/** Gives its new token to the session that had `previous`, unless it has been closed or changed meanwhile. */
export function replaceToken(previous: string, token: string, deadline: number) {
    if (state.session?.token !== previous) return

    replaceSession({ ...state.session, token, deadline })
}

export function updateCurrentUser(id: string, user: UserDetails) {
    const current = state.session

    if (current?.id !== id) return

    replaceSession({ ...current, user: { ...user, roles: user.roles ?? current.user.roles } })
}
