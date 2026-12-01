import { Link, NavLink, useNavigate } from 'react-router'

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
                    {admin && <NavLink to="/admin/usuarios">Administración</NavLink>}
                </nav>

                <div className={styles.account}>
                    {session ? (
                        <>
                            {/* La clave reinicia la carga del avatar al cambiar de usuario. */}
                            <HeaderAvatar key={session.id} />
                            <Link className={styles.user} to="/cuenta">{session.user.username}</Link>
                            <Button compact onClick={() => {
                                logout()
                                navigate('/')
                            }}>
                                Salir
                            </Button>
                        </>
                    ) : (
                        <ButtonLink variant="primary" compact to="/acceso">Acceder</ButtonLink>
                    )}
                </div>
            </div>
        </header>
    )
}
