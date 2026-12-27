// @vitest-environment jsdom
import { cleanup, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'

import { AppRoutes } from '../../src/Routes'
import { render } from './render'

afterEach(cleanup)

const section = (name: string) => screen.getByRole('region', { name })
const linksOf = (name: string) => within(section(name)).getAllByRole('link').map(link => [link.textContent, link.getAttribute('href')])

const CONTACT = ['privacidad@trainfyre.live', 'mailto:privacidad@trainfyre.live']

describe('privacy page', () => {
    it('tells first, in short, what is done with the data and how to delete it', () => {
        render(<AppRoutes />, { route: '/privacidad' })

        expect(screen.getByRole('heading', { level: 1, name: 'Privacidad' })).toBeInTheDocument()
        expect(screen.getAllByRole('heading', { level: 2 }).map(heading => heading.textContent)).toEqual([
            'En resumen',
            'Quién es el responsable',
            'Qué datos guardamos y para qué',
            'Cuánto tiempo los guardamos',
            'Lo que se guarda en tu navegador',
            'Quién más interviene',
            'Tus derechos',
            'Edad mínima',
            'Cambios',
        ])
        expect(section('En resumen')).toHaveTextContent('No hay publicidad, ni cookies, ni herramientas que sigan lo que haces.')
        expect(linksOf('En resumen')).toEqual([['Mi cuenta', '/cuenta']])
    })

    it('says who answers for the data, how long they are kept and who else receives them', () => {
        render(<AppRoutes />, { route: '/privacidad' })

        expect(section('Quién es el responsable')).toHaveTextContent('Pablo Sainz López')
        expect(linksOf('Quién es el responsable')).toEqual([CONTACT])
        expect(section('Cuánto tiempo los guardamos')).toHaveTextContent('Una cuenta sin confirmar: se borra a las 24 horas.')
        expect(section('Cuánto tiempo los guardamos')).toHaveTextContent('conservamos las cinco últimas')
        expect(section('Quién más interviene')).toHaveTextContent('Hostinger, donde está el servidor, en Francia.')
        expect(section('Quién más interviene')).toHaveTextContent('Brevo, que envía los correos.')
    })

    it('tells the rights, where to claim, the minimum age and since when it is so', () => {
        render(<AppRoutes />, { route: '/privacidad' })

        expect(section('Tus derechos')).toHaveTextContent('Al borrar la cuenta se borra todo lo que guardamos de ti')
        expect(linksOf('Tus derechos')).toEqual([['Mi cuenta', '/cuenta'], CONTACT, ['www.aepd.es', 'https://www.aepd.es']])
        expect(section('Edad mínima')).toHaveTextContent('al menos 14 años')
        expect(section('Cambios')).toHaveTextContent(/Última actualización: \d+ de \w+ de \d{4}\./)
    })
})

describe('legal notice', () => {
    it('says who makes TrainFyre, that it is not an official channel and that it has no guarantees', () => {
        render(<AppRoutes />, { route: '/aviso-legal' })

        expect(screen.getByRole('heading', { level: 1, name: 'Aviso legal' })).toBeInTheDocument()
        expect(screen.getAllByRole('heading', { level: 2 }).map(heading => heading.textContent)).toEqual([
            'Quién la hace',
            'No es un canal oficial',
            'Sin garantías',
            'Uso de la web',
            'Código y datos',
            'Tus datos',
        ])
        expect(section('Quién la hace')).toHaveTextContent('sin publicidad y sin fines comerciales')
        expect(section('Sin garantías')).toHaveTextContent('Hasta donde permite la ley, el autor no responde')
        expect(linksOf('Quién la hace')).toEqual([CONTACT])
        expect(linksOf('Código y datos')).toEqual([['GitHub', 'https://github.com/codeurjc-students/2026-TrainFyre']])
        expect(linksOf('Tus datos')).toEqual([['Privacidad', '/privacidad']])
    })
})

describe('where the privacy page is offered', () => {
    it('is linked from the sign-up, before giving the email, and not from the sign-in', () => {
        const { unmount } = render(<AppRoutes />, { route: '/registro' })

        expect(screen.getByText(/Usamos tu correo para tu cuenta y tus alertas\./)).toHaveTextContent('Más en Privacidad.')
        expect(screen.getByRole('link', { name: 'Privacidad' })).toHaveAttribute('href', '/privacidad')

        unmount()
        render(<AppRoutes />, { route: '/acceso' })

        expect(screen.queryByRole('link', { name: 'Privacidad' })).not.toBeInTheDocument()
    })
})
