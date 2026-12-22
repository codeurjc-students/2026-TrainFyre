import { NavLink } from 'react-router'

import styles from './Admin.module.css'

/** The two sections of Administration. */
export function AdminNav() {
    return (
        <nav className={styles.subnav} aria-label="Secciones de administración">
            <NavLink to="/admin/usuarios">Usuarios</NavLink>
            <NavLink to="/admin/mapas">Mapas</NavLink>
        </nav>
    )
}
