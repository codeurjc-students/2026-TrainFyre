import { describe, expect, it } from 'vitest'

import { incidenceTitle, pageTitle } from '../../src/model'

describe('title of the tab', () => {
    it.each([
        ['/', 'Incidencias del transporte público hoy'],
        ['/acceso', 'Iniciar sesión'],
        ['/registro', 'Crear cuenta'],
        ['/confirmar-correo', 'Confirmar correo'],
        ['/recuperar-contrasena', 'Recuperar contraseña'],
        ['/nueva-contrasena', 'Elegir contraseña nueva'],
        ['/incidencias', 'Lista de incidencias del transporte público'],
        ['/incidencias/nueva', 'Nueva incidencia'],
        ['/incidencias/6f0c1f1e-0000-4000-8000-000000000001', 'Incidencia'],
        ['/incidencias/6f0c1f1e-0000-4000-8000-000000000001/editar', 'Editar incidencia'],
        ['/estadisticas', 'Estadísticas de incidencias del transporte público'],
        ['/insertar', 'Pon TrainFyre en tu web'],
        ['/privacidad', 'Privacidad'],
        ['/aviso-legal', 'Aviso legal'],
        ['/cuenta', 'Mi cuenta'],
        ['/admin/usuarios', 'Usuarios'],
        ['/admin/usuarios/6f0c1f1e-0000-4000-8000-000000000001', 'Usuario'],
        ['/admin/mapas', 'Mapas'],
        ['/admin/mapas/nuevo', 'Nuevo mapa'],
        ['/admin/mapas/6f0c1f1e-0000-4000-8000-000000000001', 'Mapa'],
        ['/admin/fuentes', 'Fuentes de datos'],
        ['/incidencias/incorrecto', 'Página no encontrada'],
        ['/admin/mapas/abc', 'Página no encontrada'],
        ['/no-existe', 'Página no encontrada'],
        ['/incidencias/a/b/c', 'Página no encontrada'],
    ])('%s is titled «%s»', (path, title) => {
        expect(pageTitle(path)).toBe(title)
    })

    it.each([
        [['27'], '27: Desvío por obras'],
        [['1', '2', '3', '4', '5'], '1, 2, 3, 4, 5: Desvío por obras'],
        [['1', '2', '3', '4', '5', '6'], '6 líneas: Desvío por obras'],
    ])('an incidence of the lines %j is titled «%s», as the server does', (lines, title) => {
        expect(incidenceTitle(lines, 'Desvío por obras')).toBe(title)
    })
})
