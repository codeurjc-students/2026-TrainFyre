import { ButtonLink } from '../components/ui/Button'
import { Card } from '../components/ui/Card'

export function NotFound() {
    return (
        <Card as="section" narrow>
            <h1>Página no encontrada</h1>
            <p>La dirección no existe o contiene un identificador no válido.</p>
            <ButtonLink variant="primary" to="/">Volver al inicio</ButtonLink>
        </Card>
    )
}
