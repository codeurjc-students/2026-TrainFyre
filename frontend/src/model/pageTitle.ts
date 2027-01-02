/** An identifier of the address: the ones that are not lead to the page that does not exist, and so does their title. */
const ID = '[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}'

/** The ones of the public pages are also in SpaController, which writes them for search engines and shared links. */
const TITLES: readonly (readonly [RegExp, string])[] = [
    [/^\/$/, 'Incidencias del transporte público hoy'],
    [/^\/acceso$/, 'Iniciar sesión'],
    [/^\/registro$/, 'Crear cuenta'],
    [/^\/confirmar-correo$/, 'Confirmar correo'],
    [/^\/recuperar-contrasena$/, 'Recuperar contraseña'],
    [/^\/nueva-contrasena$/, 'Elegir contraseña nueva'],
    [/^\/incidencias$/, 'Lista de incidencias del transporte público'],
    [/^\/incidencias\/nueva$/, 'Nueva incidencia'],
    [new RegExp(`^/incidencias/${ID}/editar$`), 'Editar incidencia'],
    [new RegExp(`^/incidencias/${ID}$`), 'Incidencia'],
    [/^\/estadisticas$/, 'Estadísticas de incidencias del transporte público'],
    [/^\/insertar$/, 'Pon TrainFyre en tu web'],
    [/^\/privacidad$/, 'Privacidad'],
    [/^\/aviso-legal$/, 'Aviso legal'],
    [/^\/cuenta$/, 'Mi cuenta'],
    [/^\/admin\/usuarios$/, 'Usuarios'],
    [new RegExp(`^/admin/usuarios/${ID}$`), 'Usuario'],
    [/^\/admin\/mapas$/, 'Mapas'],
    [/^\/admin\/mapas\/nuevo$/, 'Nuevo mapa'],
    [new RegExp(`^/admin/mapas/${ID}$`), 'Mapa'],
    [/^\/admin\/fuentes$/, 'Fuentes de datos'],
]

/** The title of the tab for a route: it describes the screen, not the address (WCAG 2.4.2). What is unknown is a page that does not exist. */
export function pageTitle(path: string): string {
    return TITLES.find(([pattern]) => pattern.test(path))?.[1] ?? 'Página no encontrada'
}

/** The same limit as the emails: with more lines the title only counts them. */
const NAMED_LINES = 5

/** The title of the page of an incidence, the same one that IncidencePageController writes. */
export function incidenceTitle(lines: readonly string[], name: string): string {
    const affected = lines.length > NAMED_LINES ? `${lines.length} líneas` : lines.join(', ')

    return `${affected}: ${name}`
}
