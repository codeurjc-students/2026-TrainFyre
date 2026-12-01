import { Link, NavLink, useNavigate } from 'react-router'

import { logout } from '../api'
import { useAuth, useIsAdmin } from '../hooks/useAuth'
import { useAvatar } from '../hooks/useAvatar'
import { Avatar } from './Avatar'

function HeaderAvatar() {
    const { url } = useAvatar('me')

    return <Avatar url={url} />
}

export function SiteHeader() {
    const navigate = useNavigate()
    const { session } = useAuth()
    const admin = useIsAdmin()

    return (
        <header className="site-header">
            <div className="header-inner">
                <Link className="brand" to="/" aria-label="TrainFyre, inicio">
                    <img src="/logo.jpg" alt="" />
                    <span>Train<span>Fyre</span></span>
                </Link>

                <nav aria-label="Navegación principal">
                    <NavLink to="/" end>Inicio</NavLink>
                    <NavLink to="/incidencias">Incidencias</NavLink>
                    {admin && (
                        <NavLink to="/admin/usuarios">Administración</NavLink>
                    )}
                </nav>

                <div className="account-nav">
                    {session ? (
                        <>
                            {/* La clave reinicia la carga del avatar al cambiar de usuario. */}
                            <HeaderAvatar key={session.id} />
                            <Link className="user-link" to="/cuenta">{session.user.username}</Link>
                            <button className="button secondary compact" onClick={() => {
                                logout()
                                navigate('/')
                            }}>
                                Salir
                            </button>
                        </>
                    ) : (
                        <Link className="button primary compact" to="/acceso">Acceder</Link>
                    )}
                </div>
            </div>
        </header>
    )
}
