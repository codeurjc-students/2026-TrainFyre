import { Link } from 'react-router'

import { ContactLink, LegalPage, LegalSection } from './LegalPage'

/** The day of the last change of these texts: it has to change with them. */
const UPDATED = '27 de diciembre de 2026'

/**
 * What the application does with the data of a person. Each sentence is something that the code does, so whatever
 * stores another data, keeps it longer or sends it to someone else has to change this page too.
 */
export function Privacy() {
    return (
        <LegalPage title="Privacidad" summary="Qué datos tuyos usa TrainFyre, para qué y cómo borrarlos.">
            <LegalSection title="En resumen">
                <ul>
                    <li>Puedes consultar mapas, incidencias y estadísticas sin cuenta y sin dar ningún dato.</li>
                    <li>Si creas una cuenta, usamos tu correo para que entres y para enviarte los avisos que elijas.</li>
                    <li>
                        No hay publicidad, ni cookies, ni herramientas que sigan lo que haces. No vendemos tus datos.
                    </li>
                    <li>Puedes borrar tu cuenta cuando quieras desde «<Link to="/cuenta">Mi cuenta</Link>».</li>
                </ul>
            </LegalSection>

            <LegalSection title="Quién es el responsable">
                <p>
                    Pablo Sainz López, autor de TrainFyre, que es su Trabajo Fin de Grado en la Universidad Rey Juan
                    Carlos. Para cualquier duda sobre tus datos, escribe a <ContactLink />.
                </p>
            </LegalSection>

            <LegalSection title="Qué datos guardamos y para qué">
                <ul>
                    <li>
                        Tu correo y tu contraseña, para que puedas entrar. La contraseña se guarda de forma que nadie
                        puede leerla, tampoco nosotros.
                    </li>
                    <li>
                        La fecha de registro y si has confirmado el correo, para no enviar avisos a direcciones de otras
                        personas.
                    </li>
                    <li>
                        Tus alertas (líneas, días, horas y fecha de fin) y los avisos que ya te hemos enviado, para
                        avisarte solo de lo que te interesa y no repetir correos.
                    </li>
                    <li>Tu foto de perfil, solo si la subes.</li>
                </ul>
                <p>
                    Usamos estos datos para darte el servicio que pides al crear la cuenta. No tomamos decisiones
                    automáticas sobre ti ni hacemos perfiles.
                </p>
                <p>
                    Para frenar a quien intenta adivinar contraseñas, contamos los intentos por correo y por dirección de
                    red. Lo hacemos por nuestro interés en proteger las cuentas; esos contadores duran como mucho una
                    hora y no se guardan en la base de datos.
                </p>
            </LegalSection>

            <LegalSection title="Cuánto tiempo los guardamos">
                <ul>
                    <li>Tu cuenta, tu foto y los avisos enviados: hasta que borres la cuenta.</li>
                    <li>Una cuenta sin confirmar: se borra a las 24 horas.</li>
                    <li>Una alerta: se borra cuando llega su fecha de fin.</li>
                    <li>
                        Copias de seguridad: antes de cada actualización guardamos una copia de la base de datos y
                        conservamos las cinco últimas. Una cuenta borrada puede seguir en ellas hasta que se renueven.
                        Solo sirven para recuperar el servicio si algo falla. La foto no está en estas copias.
                    </li>
                </ul>
            </LegalSection>

            <LegalSection title="Lo que se guarda en tu navegador">
                <p>
                    Tu sesión, hasta que cierras la pestaña, y el último mapa que elegiste, para abrirlo la próxima vez.
                    Son necesarios para que la web funcione como esperas y no sirven para seguirte.
                </p>
            </LegalSection>

            <LegalSection title="Quién más interviene">
                <ul>
                    <li>Hostinger, donde está el servidor, en Francia.</li>
                    <li>
                        Brevo, que envía los correos. Recibe tu dirección y el contenido de cada correo, y puede conservar
                        un tiempo su propio registro de envíos.
                    </li>
                    <li>
                        Si nos escribes a privacidad@trainfyre.live, tu mensaje pasa por name.com y llega a un buzón de
                        Gmail, empresas de Estados Unidos.
                    </li>
                </ul>
                <p>No damos tus datos a nadie más, salvo que una ley nos obligue.</p>
            </LegalSection>

            <LegalSection title="Tus derechos">
                <p>
                    Desde «<Link to="/cuenta">Mi cuenta</Link>» puedes ver y cambiar tus datos, quitar la foto y las
                    alertas o borrar la cuenta. Al borrar la cuenta se borra todo lo que guardamos de ti, salvo lo que
                    quede un tiempo en las copias de seguridad. También puedes pedirnos una copia de tus datos,
                    corregirlos, borrarlos, limitar su uso u oponerte a él escribiendo a <ContactLink />. Es gratis.
                </p>
                <p>
                    Si crees que no hemos tratado bien tus datos, puedes reclamar ante la Agencia Española de Protección
                    de Datos (<a href="https://www.aepd.es">www.aepd.es</a>).
                </p>
            </LegalSection>

            <LegalSection title="Edad mínima">
                <p>Para crear una cuenta debes tener al menos 14 años.</p>
            </LegalSection>

            <LegalSection title="Cambios">
                <p>
                    TrainFyre está en desarrollo y esta página cambiará con él. Si una función nueva usa otros datos o los
                    usa para otra cosa, lo explicaremos aquí antes de activarla. Última actualización: {UPDATED}.
                </p>
            </LegalSection>
        </LegalPage>
    )
}
