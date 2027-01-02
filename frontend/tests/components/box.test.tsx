// @vitest-environment jsdom
import { cleanup, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { clearMapCache } from '../../src/api'
import { loadIncidences, loadMapBySource } from '../../src/api/client'
import Box from '../../src/Box'
import { render } from './render'

import type { Incidence, NetworkLine, Severity, TransportMap } from '../../src/model'

vi.mock('../../src/api/client', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/client')>(),
    loadIncidences: vi.fn(),
    loadMapBySource: vi.fn(),
}))

function line(id: number, shortName: string): NetworkLine {
    return { id, externalId: shortName, shortName, longName: `Línea ${shortName}: Norte - Sur`, type: 'RAIL', color: '952585', textColor: 'FFFFFF' }
}

function network(lines: NetworkLine[]): TransportMap {
    return {
        id: '22222222-2222-4222-8222-222222222201', provider: 'seed', externalId: '1', name: 'Cercanías', timezone: 'Europe/Madrid', country: 'ES', website: null,
        lastUpdatedAt: '2026-10-02T00:00:00Z', bounds: null, lines,
    }
}

let count = 0

function incidence(name: string, severity: Severity, lines: string[]): Incidence {
    count += 1

    return {
        id: `00000000-0000-4000-8000-00000000000${count}`,
        affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: lines },
        occurrence: { timestamp: new Date(Date.now() - 60_000).toISOString(), duration: 'PT2H', openEnded: false },
        description: { name, summary: '' },
        classification: { severity, cause: 'OTHER' },
    } as Incidence
}

const LINE = '/insertar/estado?proveedor=seed&mapa=1&linea=C3'
const MAP = '/insertar/estado?proveedor=seed&mapa=1'

beforeEach(() => {
    count = 0
    clearMapCache()
    vi.mocked(loadMapBySource).mockResolvedValue(network([line(1, 'C1'), line(3, 'C3'), line(4, 'C4')]))
    vi.mocked(loadIncidences).mockResolvedValue([])
})

afterEach(() => {
    cleanup()
    delete document.documentElement.dataset.theme
})

/** Every link opens the site apart: inside the box there is no room for it, and the reader keeps the page that they were reading. */
function expectLinksApart() {
    for (const link of screen.getAllByRole('link')) expect(link).toHaveAttribute('target', '_blank')
}

describe('the box with the state of a line', () => {
    it('says that it runs well and since when it is known, and leads to the line in TrainFyre', async () => {
        render(<Box />, { route: LINE })

        expect(await screen.findByText('Sin incidencias publicadas')).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Línea C3: Norte - Sur' })).toBeInTheDocument()
        expect(screen.getByText(/^Actualizado a las \d{1,2}:\d{2}$/)).toBeInTheDocument()
        expect(screen.getByRole('link', { name: /^Ver en TrainFyre/ })).toHaveAttribute('href', '/?proveedor=seed&mapa=1&linea=C3')
        expect(screen.getByRole('link', { name: /^Avísame por correo/ })).toHaveAttribute('href', '/registro')
        expectLinksApart()
    })

    it('shows its most serious incidence and counts the others', async () => {
        vi.mocked(loadIncidences).mockResolvedValue([
            incidence('Retrasos leves', 'LOW', ['C3']),
            incidence('Obras entre Pinto y Aranjuez', 'HIGH', ['C3', 'C4']),
            incidence('Ascensor averiado', 'INFORMATIONAL', ['C3']),
            incidence('Avería en Parla', 'CRITICAL', ['C4']),
        ])
        render(<Box />, { route: LINE })

        expect(await screen.findByRole('link', { name: /Alta\. Obras entre Pinto y Aranjuez/ })).toHaveAttribute('href', '/incidencias/00000000-0000-4000-8000-000000000002')
        expect(screen.getByText('Y 2 incidencias más')).toBeInTheDocument()
        expect(screen.queryByText(/Avería en Parla/)).not.toBeInTheDocument()
        expectLinksApart()
    })

    it('does not pass the state of the map off as the one of a line that does not exist', async () => {
        render(<Box />, { route: '/insertar/estado?proveedor=seed&mapa=1&linea=C99' })

        expect(await screen.findByText('Esta línea ya no está en TrainFyre.')).toBeInTheDocument()
        expect(screen.queryByText('Sin incidencias publicadas')).not.toBeInTheDocument()
        expect(screen.getByRole('link', { name: /^Ver en TrainFyre/ })).toHaveAttribute('href', '/')
    })

    it('says that it could not be loaded, without claiming that there are no incidences, and lets try again', async () => {
        vi.mocked(loadIncidences).mockRejectedValueOnce(new Error('Sin respuesta'))
        render(<Box />, { route: LINE })

        await userEvent.click(await screen.findByRole('button', { name: 'Volver a cargar' }))

        expect(await screen.findByText('Sin incidencias publicadas')).toBeInTheDocument()
    })

    it('explains an address without a map', () => {
        render(<Box />, { route: '/insertar/estado' })

        expect(screen.getByText(/A este recuadro le falta/)).toBeInTheDocument()
        expect(loadMapBySource).not.toHaveBeenCalled()
    })
})

describe('the box with the state of a map', () => {
    it('shows the most serious incidences with their lines and, together, the lines that run well', async () => {
        vi.mocked(loadIncidences).mockResolvedValue([incidence('Obras', 'MODERATE', ['C3']), incidence('Avería en Parla', 'CRITICAL', ['C4'])])
        render(<Box />, { route: MAP })

        const list = await screen.findByRole('list', { name: 'Incidencias' })

        expect(within(list).getAllByRole('link').map(link => link.firstChild?.textContent)).toEqual(['Avería en Parla', 'Obras'])
        expect(within(list).getAllByText(/^C\d$/).map(plate => plate.textContent)).toEqual(['C4', 'C3'])
        expect(screen.getByRole('heading', { name: 'Cercanías' })).toBeInTheDocument()
        expect(screen.getByText('1 línea sin incidencias')).toBeInTheDocument()
        expect(screen.getByRole('link', { name: /^Ver en TrainFyre/ })).toHaveAttribute('href', '/?proveedor=seed&mapa=1')
        expectLinksApart()
    })

    it('counts the incidences that do not fit', async () => {
        vi.mocked(loadIncidences).mockResolvedValue(['Uno', 'Dos', 'Tres', 'Cuatro', 'Cinco'].map(name => incidence(name, 'HIGH', ['C1'])))
        render(<Box />, { route: MAP })

        expect(await screen.findByText('Y 4 incidencias más')).toBeInTheDocument()
    })

    it('says that no line has incidences', async () => {
        render(<Box />, { route: MAP })

        expect(await screen.findByText('Sin incidencias publicadas')).toBeInTheDocument()
        expect(screen.queryByText(/líneas? sin incidencias/)).not.toBeInTheDocument()
    })
})

describe('the theme of a box', () => {
    it('is the one that the web fixed', async () => {
        render(<Box />, { route: `${LINE}&tema=oscuro` })

        await screen.findByText('Sin incidencias publicadas')
        expect(document.documentElement.dataset.theme).toBe('dark')
    })

    it('is the one of the reader if the web did not choose', async () => {
        render(<Box />, { route: LINE })

        await screen.findByText('Sin incidencias publicadas')
        expect(document.documentElement.dataset.theme).toBeUndefined()
    })
})
