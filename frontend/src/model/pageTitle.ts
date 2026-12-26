/** An identifier of the address: the ones that are not lead to the page that does not exist, and so does their title. */
const ID = '[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}'

const TITLES: readonly (readonly [RegExp, string])[] = [
    [/^\/$/, 'Estado de la red'],
    [/^\/acceso$/, 'Iniciar sesión'],
    [/^\/registro$/, 'Crear cuenta'],
    [/^\/confirmar-correo$/, 'Confirmar correo'],
    [/^\/recuperar-contrasena$/, 'Recuperar contraseña'],
    [/^\/nueva-contrasena$/, 'Elegir contraseña nueva'],
    [/^\/incidencias$/, 'Incidencias'],
    [/^\/incidencias\/nueva$/, 'Nueva incidencia'],
    [new RegExp(`^/incidencias/${ID}/editar$`), 'Editar incidencia'],
    [new RegExp(`^/incidencias/${ID}$`), 'Incidencia'],
    [/^\/estadisticas$/, 'Estadísticas'],
    [/^\/cuenta$/, 'Mi cuenta'],
    [/^\/admin\/usuarios$/, 'Usuarios'],
    [new RegExp(`^/admin/usuarios/${ID}$`), 'Usuario'],
    [/^\/admin\/mapas$/, 'Mapas'],
    [/^\/admin\/mapas\/nuevo$/, 'Nuevo mapa'],
    [new RegExp(`^/admin/mapas/${ID}$`), 'Mapa'],
]

/** The title of the tab for a route: it describes the screen, not the address (WCAG 2.4.2). What is unknown is a page that does not exist. */
export function pageTitle(path: string): string {
    return TITLES.find(([pattern]) => pattern.test(path))?.[1] ?? 'Página no encontrada'
}
