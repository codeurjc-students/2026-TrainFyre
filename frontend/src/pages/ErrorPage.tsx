import shared from '../styles/shared.module.css'
import { Button } from '../components/ui/Button'
import { buttonClasses } from '../components/ui/buttonClasses'
import { Card } from '../components/ui/Card'

/**
 * Se muestra también fuera del enrutador (errores de arranque), así que el enlace al inicio
 * es un `<a>` normal que recarga la aplicación.
 */
export function ErrorPage() {
    return (
        <Card as="section" narrow role="alert">
            <h1>Algo no ha salido bien</h1>
            <p>Se ha producido un error inesperado. Vuelve al inicio o recarga la página para intentarlo de nuevo.</p>
            <div className={shared.actions}>
                <a className={buttonClasses({ variant: 'primary' })} href="/">Volver al inicio</a>
                <Button onClick={() => globalThis.location.reload()}>Recargar página</Button>
            </div>
        </Card>
    )
}
