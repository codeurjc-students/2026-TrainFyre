import { Link } from 'react-router'

import { REPOSITORY } from '../../model'
import { ContactLink, LegalPage, LegalSection } from './LegalPage'

export function LegalNotice() {
    return (
        <LegalPage title="Aviso legal" summary="Quién está detrás de TrainFyre y qué puedes esperar de la web.">
            <LegalSection title="Quién la hace">
                <p>
                    TrainFyre es el Trabajo Fin de Grado de Pablo Sainz López en la Escuela Técnica Superior de Ingeniería
                    Informática de la Universidad Rey Juan Carlos. Es un proyecto académico en pruebas, gratuito, sin
                    publicidad y sin fines comerciales. Contacto: <ContactLink />.
                </p>
            </LegalSection>

            <LegalSection title="No es un canal oficial">
                <p>
                    TrainFyre no pertenece a ninguna empresa de transporte ni la representa. Los nombres y marcas de las
                    redes son de sus dueños y solo se usan para identificarlas.
                </p>
            </LegalSection>

            <LegalSection title="Sin garantías">
                <p>
                    Las incidencias vienen de los datos públicos de cada red y pueden llegar tarde, incompletas o con
                    errores. Antes de un viaje importante, consulta también el canal oficial de tu transporte. TrainFyre
                    se ofrece tal cual: puede fallar, cambiar o cerrarse en cualquier momento, y un aviso puede no llegar.
                </p>
                <p>
                    Hasta donde permite la ley, el autor no responde de los perjuicios que cause usar esta información o
                    que la web no funcione, como perder un tren o llegar tarde.
                </p>
            </LegalSection>

            <LegalSection title="Uso de la web">
                <p>
                    Puedes usarla libremente para consultar el estado del transporte. No está permitido intentar entrar en
                    cuentas de otras personas ni sobrecargar el servicio.
                </p>
            </LegalSection>

            <LegalSection title="Código y datos">
                <p>
                    El código es abierto, con licencia Apache 2.0, y está en <a href={REPOSITORY}>GitHub</a>. Los datos de
                    las redes y del mapa son de sus fuentes, que aparecen al pie de cada página, con sus propias
                    condiciones.
                </p>
            </LegalSection>

            <LegalSection title="Tus datos">
                <p>Lo que hacemos con ellos está en <Link to="/privacidad">Privacidad</Link>.</p>
            </LegalSection>
        </LegalPage>
    )
}
