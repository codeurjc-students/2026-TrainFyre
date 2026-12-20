import { ButtonLink } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import styles from './NotFound.module.css'

export function NotFound() {
    return (
        <Card as="section" narrow>
            <h1>Página no encontrada</h1>
            <p>No encontramos esta página. Puede que la dirección esté mal escrita o que ya no exista.</p>
            <div className={styles.links}>
                <ButtonLink variant="primary" to="/">Ver el estado de la red</ButtonLink>
                <ButtonLink to="/incidencias">Incidencias</ButtonLink>
                <ButtonLink to="/estadisticas">Estadísticas</ButtonLink>
            </div>
        </Card>
    )
}
