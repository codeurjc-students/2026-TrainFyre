import styles from './SiteFooter.module.css'

const CURRENT_YEAR = new Date().getFullYear()

export function SiteFooter() {
    return (
        <footer className={styles.footer}>
            <div className={styles.inner}>
                <div>
                    <strong className={styles.name}>TrainFyre</strong>
                    <span>Información para moverte mejor.</span>
                </div>
                <span>© {CURRENT_YEAR} · Versión de prueba</span>
            </div>
        </footer>
    )
}
