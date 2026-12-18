import { Link, NavLink, useLocation, useNavigate } from 'react-router'

import { logout } from '../api'
import { useAuth, useIsAdmin } from '../hooks/useAuth'
import { useAvatar } from '../hooks/useAvatar'
import { Avatar } from './Avatar'
import { LogoMark } from './Logo'
import { Button, ButtonLink } from './ui/Button'
import styles from './SiteHeader.module.css'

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

    return (
        <header className={styles.header}>
            <div className={styles.inner}>
                <Link className={styles.brand} to="/" aria-label="TrainFyre, inicio">
                    <LogoMark />
                    <span>Train<b>Fyre</b></span>
                </Link>

                <nav className={styles.nav} aria-label="Navegación principal">
                    <NavLink to="/" end>Mi red</NavLink>
                    <NavLink to="/incidencias">Incidencias</NavLink>
                    <NavLink to="/estadisticas">Estadísticas</NavLink>
                    {admin && <Link to="/admin/usuarios" aria-current={inAdmin ? 'page' : undefined}>Administración</Link>}
                </nav>

                <div className={styles.account}>
                    {session ? (
                        <>
                            {/* La clave reinicia la carga del avatar al cambiar de usuario. */}
                            <HeaderAvatar key={session.id} />
                            <Link className={styles.user} to="/cuenta">{session.user.username}</Link>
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
