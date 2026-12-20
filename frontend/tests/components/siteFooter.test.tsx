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

describe('pie de página', () => {
    it('dice quién hace TrainFyre y en qué marco, con enlace al autor', () => {
        render(<SiteFooter />)

        const about = screen.getByRole('region', { name: 'TrainFyre' })

        expect(about).toHaveTextContent('Trabajo Fin de Grado de Pablo Sainz López en la ETSII, Universidad Rey Juan Carlos.')
        expect(about).toHaveTextContent('Tutora: Natalia Madrueño Sierro.')
        expect(linksOf('TrainFyre')).toEqual([['Pablo Sainz López', 'https://github.com/Escipion48']])
    })

    it('enlaza el código y la licencia y dice la versión, sin repetir las secciones del menú', () => {
        render(<SiteFooter />)

        expect(linksOf('Proyecto')).toEqual([
            ['Código en GitHub', 'https://github.com/codeurjc-students/2026-TrainFyre'],
            ['Licencia Apache 2.0', 'https://github.com/codeurjc-students/2026-TrainFyre/blob/main/LICENSE'],
        ])
        expect(screen.getByText(`Versión ${version} (de prueba)`)).toBeInTheDocument()
        expect(screen.queryByRole('link', { name: 'Incidencias' })).not.toBeInTheDocument()
    })

    it('cita las fuentes de los datos y del mapa', () => {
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
