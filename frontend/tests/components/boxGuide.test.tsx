// @vitest-environment jsdom
import { cleanup, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { clearMapCache, getPunctuality, getStatisticRange } from '../../src/api'
import { loadMap, loadMapBySource, loadMapSummaryPage } from '../../src/api/client'
import { BoxGuide } from '../../src/pages/BoxGuide'
import { render } from './render'

import type { NetworkLine, Punctuality, TransportMap } from '../../src/model'

vi.mock('../../src/api/client', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/client')>(),
    loadMap: vi.fn(),
    loadMapBySource: vi.fn(),
    loadMapSummaryPage: vi.fn(),
}))
vi.mock('../../src/api/statistics', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/statistics')>(),
    getPunctuality: vi.fn(),
    getStatisticRange: vi.fn(),
}))

const line = { id: 3, externalId: 'C3', shortName: 'C3', longName: 'Chamartín - Aranjuez', type: 'RAIL', color: '952585', textColor: 'FFFFFF' } as NetworkLine
const map: TransportMap = {
    id: '22222222-2222-4222-8222-222222222201', provider: 'seed', externalId: '1', name: 'Cercanías', timezone: 'Europe/Madrid', country: 'ES', website: null,
    lastUpdatedAt: '2026-10-02T00:00:00Z', bounds: null, lines: [line],
}

const arrivals = (onTimePercentage: number | null) => ({ whole: { onTimePercentage } }) as Punctuality

beforeEach(() => {
    vi.mocked(getStatisticRange).mockResolvedValue({ firstDay: '2026-11-01', lastDay: '2027-01-01' })
    vi.mocked(getPunctuality).mockResolvedValue(arrivals(80))
    clearMapCache()
    vi.mocked(loadMap).mockResolvedValue(map)
    vi.mocked(loadMapBySource).mockResolvedValue(map)
    vi.mocked(loadMapSummaryPage).mockResolvedValue({ content: [map], page: 0, hasNext: false } as never)
})

afterEach(() => {
    cleanup()
    vi.unstubAllGlobals()
})

const code = () => screen.findByRole<HTMLTextAreaElement>('textbox', { name: 'Código para tu web' })

describe('the guide of the boxes', () => {
    it('gives the code of the map and shows the same box that the other web will have', async () => {
        render(<BoxGuide />, { route: '/insertar' })

        expect((await code()).value).toContain(`src="${location.origin}/insertar/estado?proveedor=seed&amp;mapa=1"`)
        expect(screen.getByTitle('Estado de Cercanías')).toHaveAttribute('src', '/insertar/estado?proveedor=seed&mapa=1')
        expect(screen.getByRole('heading', { level: 1, name: 'Pon TrainFyre en tu web' })).toBeInTheDocument()
    })

    it('starts with the line of whoever comes from it', async () => {
        render(<BoxGuide />, { route: '/insertar?proveedor=seed&mapa=1&linea=C3' })

        expect(await screen.findByTitle('Estado de la línea C3, Cercanías')).toBeInTheDocument()
        expect((await code()).value).toContain('linea=C3')
    })

    it('changes the code and the box with the line and the colors that are chosen', async () => {
        render(<BoxGuide />, { route: '/insertar' })
        await code()

        await userEvent.click(await screen.findByRole('combobox', { name: 'Línea' }))
        await userEvent.click(await screen.findByRole('option', { name: /C3/ }))
        await userEvent.click(screen.getByRole('radio', { name: 'Oscuro' }))

        expect((await code()).value).toContain('linea=C3&amp;tema=oscuro')
        expect(screen.getByTitle('Estado de la línea C3, Cercanías')).toHaveAttribute('src', '/insertar/estado?proveedor=seed&mapa=1&linea=C3&tema=oscuro')
    })

    it('lets choose the type of box and its period, which is only asked if it has one', async () => {
        render(<BoxGuide />, { route: '/insertar' })
        await code()
        expect(screen.queryByRole('radio', { name: 'Última semana' })).not.toBeInTheDocument()

        await userEvent.click(screen.getByRole('radio', { name: 'Incidencias' }))

        expect(screen.getByRole('radio', { name: 'Último mes' })).toBeChecked()
        await userEvent.click(screen.getByRole('radio', { name: 'Última semana' }))

        expect((await code()).value).toContain('/insertar/incidencias?proveedor=seed&amp;mapa=1&amp;periodo=semana"')
        expect(screen.getByTitle('Incidencias de Cercanías')).toBeInTheDocument()
    })

    it('offers the punctuality only if it is known, and to compare the lines only of a whole map', async () => {
        render(<BoxGuide />, { route: '/insertar?recuadro=comparativa' })

        expect(await screen.findByRole('radio', { name: 'Puntualidad' })).toBeInTheDocument()
        expect(screen.getByTitle('Comparativa de las líneas de Cercanías')).toBeInTheDocument()

        await userEvent.click(await screen.findByRole('combobox', { name: 'Línea' }))
        vi.mocked(getPunctuality).mockResolvedValue(arrivals(null))
        await userEvent.click(await screen.findByRole('option', { name: /C3/ }))

        // What cannot be shown of a line gives way to its summary.
        expect(await screen.findByTitle('Resumen de la línea C3, Cercanías')).toBeInTheDocument()
        expect(screen.queryByRole('radio', { name: 'Comparativa' })).not.toBeInTheDocument()
        await waitFor(() => expect(screen.queryByRole('radio', { name: 'Puntualidad' })).not.toBeInTheDocument())
    })

    it('starts with the box of whoever comes from the statistics', async () => {
        render(<BoxGuide />, { route: '/insertar?recuadro=incidencias&proveedor=seed&mapa=1&linea=C3&periodo=semana' })

        expect(await screen.findByTitle('Incidencias de la línea C3, Cercanías')).toHaveAttribute('src', '/insertar/incidencias?proveedor=seed&mapa=1&linea=C3&periodo=semana')
    })

    it('copies the code and says so', async () => {
        const user = userEvent.setup()

        render(<BoxGuide />, { route: '/insertar' })

        const { value } = await code()

        await user.click(screen.getByRole('button', { name: 'Copiar el código' }))

        expect(await navigator.clipboard.readText()).toBe(value)
        expect(screen.getByText('Código copiado. Ya puedes pegarlo en tu web.')).toBeInTheDocument()
    })

    it('leaves the code selected if the browser does not let it copy', async () => {
        const user = userEvent.setup()

        vi.spyOn(navigator.clipboard, 'writeText').mockRejectedValue(new Error('denied'))
        render(<BoxGuide />, { route: '/insertar' })

        const field = await code()

        await user.click(screen.getByRole('button', { name: 'Copiar el código' }))

        expect(await screen.findByText('No se ha podido copiar. El código está seleccionado: cópialo tú.')).toBeInTheDocument()
        expect(field.selectionEnd).toBe(field.value.length)
    })
})
