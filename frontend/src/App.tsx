import { useEffect, useRef } from 'react'
import { NavigationType, useLocation, useNavigationType } from 'react-router'

import { checkSession, notify } from './api'
import { CloseIcon } from './components/CloseIcon'
import { ErrorBoundary } from './components/ErrorBoundary'
import { Notice } from './components/Notice'
import { SiteFooter } from './components/SiteFooter'
import { SiteHeader } from './components/SiteHeader'
import { useAuth } from './hooks/useAuth'
import { useScrollMemory } from './hooks/useScrollMemory'
import { pageTitle } from './model'
import styles from './App.module.css'
import { AppRoutes } from './Routes'

/** Revalida la sesión cuando la pestaña recupera el foco o vuelve a ser visible. */
function useSessionWatch() {
    useEffect(() => {
        const check = () => checkSession()

        globalThis.addEventListener('focus', check)
        document.addEventListener('visibilitychange', check)

        return () => {
            globalThis.removeEventListener('focus', check)
            document.removeEventListener('visibilitychange', check)
        }
    }, [])
}

export default function App() {
    const { pathname: path, key } = useLocation()
    const back = useNavigationType() === NavigationType.Pop
    const { session, notice, success } = useAuth()
    const main = useRef<HTMLElement>(null)

    useSessionWatch()
    useScrollMemory(path, key, back)

    useEffect(() => {
        // El foco va al contenido para los lectores de pantalla, pero sin desplazar la página: se queda arriba.
        main.current?.focus({ preventScroll: true })
        document.title = `${pageTitle(path)} · TrainFyre`
    }, [path])

    return (
        <div className={styles.app}>
            <a className="skip-link" href="#main" onClick={event => {
                event.preventDefault()
                main.current?.focus()
            }}>
                Saltar al contenido
            </a>

            <SiteHeader />

            <main id="main" ref={main} className={styles.main} tabIndex={-1}>
                {notice && (
                    <div key={notice} className={styles.notice}>
                        <Notice success={success}>{notice}</Notice>
                        <button className={styles.dismiss} aria-label="Cerrar aviso" onClick={() => notify('')}><CloseIcon /></button>
                    </div>
                )}
                <ErrorBoundary key={`${path}:${session?.id ?? 'guest'}`}>
                    <AppRoutes />
                </ErrorBoundary>
            </main>

            <SiteFooter />
        </div>
    )
}
