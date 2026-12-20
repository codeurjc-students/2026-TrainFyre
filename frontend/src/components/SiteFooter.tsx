import { version } from '../../package.json'
import styles from './SiteFooter.module.css'

const CURRENT_YEAR = new Date().getFullYear()
const REPOSITORY = 'https://github.com/codeurjc-students/2026-TrainFyre'

/** De dónde salen los datos que se muestran: las fuentes que lee el backend y el mapa base. */
const SOURCES = [
    { name: 'Renfe Cercanías', href: 'https://www.renfe.com/es/es/cercanias' },
    { name: 'EMT Madrid', href: 'https://www.emtmadrid.es' },
    { name: 'Consorcio Regional de Transportes de Madrid', href: 'https://www.crtm.es' },
    { name: '© OpenStreetMap', href: 'https://www.openstreetmap.org/copyright' },
    { name: 'Protomaps', href: 'https://protomaps.com' },
] as const

/**
 * Lo que no está en el menú: quién hace TrainFyre y en qué marco, dónde está el código y de dónde salen los datos.
 * Las secciones ya están arriba (y abajo en el móvil); repetirlas aquí no aportaba nada.
 */
export function SiteFooter() {
    return (
        <footer className={styles.footer}>
            <div className={styles.inner}>
                <section className={styles.about} aria-labelledby="footer-about">
                    <h2 id="footer-about" className={styles.name}>TrainFyre</h2>
                    <p>Información para moverte mejor.</p>
                    <p>
                        Trabajo Fin de Grado de{' '}
                        <a href="https://github.com/Escipion48">Pablo Sainz López</a>
                        {' '}en la ETSII, Universidad Rey Juan Carlos. Tutora: Natalia Madrueño Sierro.
                    </p>
                </section>

                <section aria-labelledby="footer-project">
                    <h2 id="footer-project" className={styles.title}>Proyecto</h2>
                    <ul className={styles.links}>
                        <li><a href={REPOSITORY}>Código en GitHub</a></li>
                        <li><a href={`${REPOSITORY}/blob/main/LICENSE`}>Licencia Apache 2.0</a></li>
                        <li><span>Versión {version} (de prueba)</span></li>
                    </ul>
                </section>

                <section aria-labelledby="footer-sources">
                    <h2 id="footer-sources" className={styles.title}>Datos</h2>
                    <ul className={styles.links}>
                        {SOURCES.map(source => <li key={source.name}><a href={source.href}>{source.name}</a></li>)}
                    </ul>
                </section>

                <p className={styles.legal}>© {CURRENT_YEAR} Pablo Sainz López</p>
            </div>
        </footer>
    )
}
