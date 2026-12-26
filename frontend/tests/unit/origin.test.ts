import { describe, expect, it } from 'vitest'

import { FROM_APP, cameFromApp, destinationOf, originOf } from '../../src/model'

describe('where signing in comes from', () => {
    it.each([
        ['a page', '/estadisticas', '', '/estadisticas'],
        ['a page with its filters', '/incidencias', '?linea=C4', '/incidencias?linea=C4'],
        ['the sign-in page', '/acceso', '', '/'],
        ['the sign-up page', '/registro', '', '/'],
        ['a link of an email that was already used', '/confirmar-correo', '', '/'],
        ['the page that asks for the recovery link', '/recuperar-contrasena', '', '/'],
        ['the page that chooses another password', '/nueva-contrasena', '', '/'],
    ])('%s', (_name, pathname, search, from) => {
        expect(originOf({ pathname, search })).toEqual({ from })
    })

    it.each([
        ['the page it came from', { from: '/estadisticas' }, '/estadisticas'],
        ['the home page if it came from nowhere', null, '/'],
        ['the home page if the state is of something else', { from: 3 }, '/'],
        ['the home page if the state has no origin', {}, '/'],
    ])('goes back to %s', (_name, state, destination) => {
        expect(destinationOf(state)).toBe(destination)
    })
})

describe('where a page was opened from', () => {
    it('is another page of the app when its link says so', () => {
        expect(cameFromApp(FROM_APP)).toBe(true)
    })

    it.each([
        ['a shared link', null],
        ['the sign-in page', { from: '/incidencias' }],
        ['a state that is not ours', 'from-app'],
    ])('is not known when it was opened from %s', (_case, state) => {
        expect(cameFromApp(state)).toBe(false)
    })
})
