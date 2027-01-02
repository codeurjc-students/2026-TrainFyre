// @vitest-environment jsdom
import { cleanup, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'

import { SiteFooter } from '../../src/components/SiteFooter'
import { version } from '../../package.json'
import { render } from './render'

afterEach(cleanup)

const linksOf = (section: string) => within(screen.getByRole('region', { name: section }))
    .getAllByRole('link')
    .map(link => [link.textContent, link.getAttribute('href')])

describe('page footer', () => {
    it('says who makes TrainFyre and in what context, with a link to the author', () => {
        render(<SiteFooter />)

        const about = screen.getByRole('region', { name: 'TrainFyre' })

        expect(about).toHaveTextContent('Trabajo Fin de Grado de Pablo Sainz López en la ETSII, Universidad Rey Juan Carlos.')
        expect(about).toHaveTextContent('Tutora: Natalia Madrueño Sierro.')
        expect(linksOf('TrainFyre')).toEqual([['Pablo Sainz López', 'https://github.com/Escipion48']])
    })

    it('links the code, the license and the legal pages and says the version, without repeating the sections of the menu', () => {
        render(<SiteFooter />)

        expect(linksOf('Proyecto')).toEqual([
            ['Código en GitHub', 'https://github.com/codeurjc-students/2026-TrainFyre'],
            ['Licencia Apache 2.0', 'https://github.com/codeurjc-students/2026-TrainFyre/blob/main/LICENSE'],
            ['Pon TrainFyre en tu web', '/insertar'],
            ['Privacidad', '/privacidad'],
            ['Aviso legal', '/aviso-legal'],
        ])
        expect(screen.getByText(`Versión ${version} (de prueba)`)).toBeInTheDocument()
        expect(screen.queryByRole('link', { name: 'Incidencias' })).not.toBeInTheDocument()
    })

    it('cites the sources of the data and of the map', () => {
        render(<SiteFooter />)

        expect(linksOf('Datos').map(([name]) => name)).toEqual([
            'Renfe Cercanías',
            'EMT Madrid',
            'Consorcio Regional de Transportes de Madrid',
            '© OpenStreetMap',
            'Protomaps',
        ])
        expect(screen.getByText(/© \d{4} Pablo Sainz López/)).toBeInTheDocument()
    })
})
