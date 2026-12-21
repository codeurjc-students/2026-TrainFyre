/** Un identificador de la dirección: los que no lo son llevan a la página que no existe, y su título también. */
const ID = '[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}'

const TITLES: readonly (readonly [RegExp, string])[] = [
    [/^\/$/, 'Estado de la red'],
    [/^\/acceso$/, 'Iniciar sesión'],
    [/^\/registro$/, 'Crear cuenta'],
    [/^\/confirmar-correo$/, 'Confirmar correo'],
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

/** El título de la pestaña para una ruta: describe la pantalla, no la dirección (WCAG 2.4.2). Lo desconocido es una página que no existe. */
export function pageTitle(path: string): string {
    return TITLES.find(([pattern]) => pattern.test(path))?.[1] ?? 'Página no encontrada'
}
