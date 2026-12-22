import { Link, matchPath, NavLink, useLocation, useNavigate } from 'react-router'

import { logout } from '../api'
import { useAuth, useIsAdmin } from '../hooks/useAuth'
import { useAvatar } from '../hooks/useAvatar'
import { useScrollHidden } from '../hooks/useScrollHidden'
import { Avatar } from './Avatar'
import { LogoMark } from './Logo'
import { NavIcon } from './NavIcon'
import { Button, ButtonLink } from './ui/Button'
import styles from './SiteHeader.module.css'

import type { CSSProperties } from 'react'

const SECTIONS = [
    { to: '/', end: true },
    { to: '/incidencias', end: false },
    { to: '/estadisticas', end: false },
] as const

const ADMIN_SECTION = { to: '/admin', end: false } as const

function HeaderAvatar() {
    const { url } = useAvatar('me')

    return <Avatar url={url} />
}

export function SiteHeader() {
    const navigate = useNavigate()
    const { session } = useAuth()
    const admin = useIsAdmin()
    const { pathname } = useLocation()
    const inAdmin = pathname.startsWith('/admin')
    // En la propia página de acceso el botón de acceder llevaría a donde ya se está.
    const onAccess = pathname === '/acceso' || pathname === '/registro'
    // Las secciones de la barra y cuál está activa: el bloque de «estás aquí» de la barra inferior se desliza hasta ella.
    const sections = admin ? [...SECTIONS, ADMIN_SECTION] : SECTIONS
    const activeIndex = sections.findIndex(section => matchPath({ path: section.to, end: section.end }, pathname))
    const hidden = useScrollHidden()

    return (
        <header className={styles.header}>
            <div className={styles.inner}>
                <Link className={styles.brand} to="/" aria-label="TrainFyre, inicio">
                    <LogoMark />
                    <span>Train<b>Fyre</b></span>
                </Link>

                <nav
                    className={styles.nav}
                    aria-label="Navegación principal"
                    data-hidden={hidden}
                    data-active={activeIndex >= 0}
                    style={{ '--count': sections.length, '--index': Math.max(activeIndex, 0) } as CSSProperties}
                >
                    <NavLink to="/" end><NavIcon name="network" /><span>Mi red</span></NavLink>
                    <NavLink to="/incidencias"><NavIcon name="incidences" /><span>Incidencias</span></NavLink>
                    <NavLink to="/estadisticas"><NavIcon name="statistics" /><span>Estadísticas</span></NavLink>
                    {admin && (
                        <Link to="/admin/usuarios" aria-current={inAdmin ? 'page' : undefined}>
                            <NavIcon name="admin" /><span>Administración</span>
                        </Link>
                    )}
                </nav>

                <div className={styles.account}>
                    {session ? (
                        <>
                            {/* La clave reinicia la carga del avatar al cambiar de usuario. */}
                            <HeaderAvatar key={session.id} />
                            <Link className={styles.user} to="/cuenta" title={session.user.email}>{session.user.email.split('@')[0]}</Link>
                            <Button onClick={() => {
                                logout()
                                navigate('/')
                            }}>
                                Salir
                            </Button>
                        </>
                    ) : (
                        !onAccess && <ButtonLink variant="primary" to="/acceso">Acceder</ButtonLink>
                    )}
                </div>
            </div>
        </header>
    )
}
