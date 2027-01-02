import { Link } from 'react-router'

import { version } from '../../package.json'
import { REPOSITORY } from '../model'
import styles from './SiteFooter.module.css'

const CURRENT_YEAR = new Date().getFullYear()

/** Where the data on screen comes from: the sources that the backend reads and the base map. */
const SOURCES = [
    { name: 'Renfe Cercanías', href: 'https://www.renfe.com/es/es/cercanias' },
    { name: 'EMT Madrid', href: 'https://www.emtmadrid.es' },
    { name: 'Consorcio Regional de Transportes de Madrid', href: 'https://www.crtm.es' },
    { name: '© OpenStreetMap', href: 'https://www.openstreetmap.org/copyright' },
    { name: 'Protomaps', href: 'https://protomaps.com' },
] as const

/**
 * What is not in the menu: who makes TrainFyre and in what context, where the code is, what is done with the data of the
 * accounts and where the one on screen comes from.
 * The sections are already at the top (and at the bottom on phones); repeating them here added nothing.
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
                        <li><Link to="/insertar">Pon TrainFyre en tu web</Link></li>
                        <li><Link to="/privacidad">Privacidad</Link></li>
                        <li><Link to="/aviso-legal">Aviso legal</Link></li>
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
