import { describe, expect, it } from 'vitest'

import { pageTitle } from '../../src/model'

describe('title of the tab', () => {
    it.each([
        ['/', 'Estado de la red'],
        ['/acceso', 'Iniciar sesión'],
        ['/registro', 'Crear cuenta'],
        ['/confirmar-correo', 'Confirmar correo'],
        ['/recuperar-contrasena', 'Recuperar contraseña'],
        ['/nueva-contrasena', 'Elegir contraseña nueva'],
        ['/incidencias', 'Incidencias'],
        ['/incidencias/nueva', 'Nueva incidencia'],
        ['/incidencias/6f0c1f1e-0000-4000-8000-000000000001', 'Incidencia'],
        ['/incidencias/6f0c1f1e-0000-4000-8000-000000000001/editar', 'Editar incidencia'],
        ['/estadisticas', 'Estadísticas'],
        ['/cuenta', 'Mi cuenta'],
        ['/admin/usuarios', 'Usuarios'],
        ['/admin/usuarios/6f0c1f1e-0000-4000-8000-000000000001', 'Usuario'],
        ['/admin/mapas', 'Mapas'],
        ['/admin/mapas/nuevo', 'Nuevo mapa'],
        ['/admin/mapas/6f0c1f1e-0000-4000-8000-000000000001', 'Mapa'],
        ['/incidencias/incorrecto', 'Página no encontrada'],
        ['/admin/mapas/abc', 'Página no encontrada'],
        ['/no-existe', 'Página no encontrada'],
        ['/incidencias/a/b/c', 'Página no encontrada'],
    ])('%s is titled «%s»', (path, title) => {
        expect(pageTitle(path)).toBe(title)
    })
})
