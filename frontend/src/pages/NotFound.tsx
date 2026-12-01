import { Link } from 'react-router'

export function NotFound() {
    return (
        <section className="card narrow error-page">
            <p className="eyebrow">ERROR 404</p>
            <h1>Página no encontrada</h1>
            <p>La dirección no existe o contiene un identificador no válido.</p>
            <Link className="button primary" to="/">Volver al inicio</Link>
        </section>
    )
}
