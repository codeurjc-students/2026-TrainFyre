import { Link } from 'react-router'

import { useAuth } from '../hooks/useAuth'
import styles from './SiteFooter.module.css'

const CURRENT_YEAR = new Date().getFullYear()

/** Al final de una página larga, a dónde ir después sin volver arriba: las secciones y la cuenta. */
export function SiteFooter() {
    const { session } = useAuth()

    return (
        <footer className={styles.footer}>
            <div className={styles.inner}>
                <p className={styles.about}>
                    <strong className={styles.name}>TrainFyre</strong>
                    <span>Información para moverte mejor.</span>
                </p>
                <nav aria-label="Pie de página">
                    <ul className={styles.links}>
                        <li><Link to="/">Mi red</Link></li>
                        <li><Link to="/incidencias">Incidencias</Link></li>
                        <li><Link to="/estadisticas">Estadísticas</Link></li>
                        {session ? (
                            <li><Link to="/cuenta">Tu cuenta</Link></li>
                        ) : (
                            <>
                                <li><Link to="/acceso">Acceder</Link></li>
                                <li><Link to="/registro">Crear cuenta</Link></li>
                            </>
                        )}
                    </ul>
                </nav>
                <span className={styles.legal}>© {CURRENT_YEAR} · Versión de prueba</span>
            </div>
        </footer>
    )
}
