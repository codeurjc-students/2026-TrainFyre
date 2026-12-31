// @vitest-environment jsdom
import { cleanup, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useEffect } from 'react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { clearMapCache } from '../../src/api'
import { loadGeometry, loadIncidences, loadMap, loadMapSummaryPage } from '../../src/api/client'
import { Home } from '../../src/pages/Home'
import { render } from './render'

import type { Incidence, TransportMap } from '../../src/model'

vi.mock('../../src/api/client', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/client')>(),
    loadGeometry: vi.fn(),
    loadIncidences: vi.fn(),
    loadMap: vi.fn(),
    loadMapSummaryPage: vi.fn(),
}))

const failure = vi.hoisted(() => ({ error: new Error() }))

// The real map also fails in an effect, when it is created.
vi.mock('../../src/components/network/NetworkMap', () => ({
    default: function BrokenMap() {
        useEffect(() => { throw failure.error }, [])

        return null
    },
}))

const UNSUPPORTED = 'Este navegador no puede mostrar el mapa, así que te enseñamos el esquema de la red.'
const UNAVAILABLE = 'No se ha podido cargar el mapa. Recarga la página para verlo; mientras tanto, aquí tienes el esquema de la red.'

const map: TransportMap = {
    id: '22222222-2222-4222-8222-222222222201',
    provider: 'seed',
    externalId: '1',
    name: 'Metro',
    timezone: 'Europe/Madrid',
    country: 'ES',
    website: null,
    lastUpdatedAt: '2026-10-02T00:00:00Z',
    lines: [1, 2].map(id => ({ id, externalId: `10${id}`, shortName: `L${id}`, longName: 'Norte - Sur', type: 'METRO', color: 'ED1C24', textColor: 'FFFFFF', hasGeometry: true })),
}

const delay: Incidence = {
    id: '00000000-0000-4000-8000-000000000a01',
    affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['102'] },
    occurrence: { timestamp: '2026-12-01T09:30:00Z', duration: 'PT2H' },
    description: { name: 'Retraso', summary: 'Resumen' },
    classification: { severity: 'MODERATE', cause: 'OTHER' },
}

/** What the map library throws when the browser cannot draw. */
function noWebGl(): Error {
    return Object.assign(new Error('WebGL2 is required'), { name: 'GPUInitializationError' })
}

function show(error: Error, { wide, affected = ['102'] }: { wide: boolean, affected?: string[] }) {
    failure.error = error
    Element.prototype.scrollIntoView = vi.fn()
    vi.stubGlobal('matchMedia', (query: string) => ({
        matches: wide && query.includes('1200px'),
        addEventListener: vi.fn(),
        removeEventListener: vi.fn(),
    }))
    vi.mocked(loadMapSummaryPage).mockResolvedValue({ content: [map], page: 0, hasNext: false })
    vi.mocked(loadMap).mockResolvedValue(map)
    vi.mocked(loadIncidences).mockResolvedValue([{ ...delay, affectedNetwork: { ...delay.affectedNetwork, lineExternalIds: affected } }])
    vi.mocked(loadGeometry).mockResolvedValue({ type: 'FeatureCollection', features: [] })

    return render(<Home />)
}

beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'], now: new Date('2026-12-01T10:00:00Z') })
    vi.spyOn(console, 'error').mockImplementation(() => {})
})

afterEach(() => {
    cleanup()
    clearMapCache()
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
    vi.useRealTimers()
})

describe('home when the map fails', () => {
    it.each([
        ['the browser cannot draw it', noWebGl(), UNSUPPORTED],
        ['its file cannot be loaded', new TypeError('Failed to fetch dynamically imported module'), UNAVAILABLE],
    ])('keeps the incidences and shows the diagram, saying why, if %s', async (_case, error, text) => {
        const { container } = show(error, { wide: true })

        expect(await screen.findByText(text)).toBeInTheDocument()
        expect(screen.getByRole('img', { name: /Esquema/ })).toBeInTheDocument()
        expect(await screen.findByRole('article', { name: 'Moderada. Retraso. Línea L2' })).toBeInTheDocument()
        expect(screen.queryByText('Algo no ha salido bien')).not.toBeInTheDocument()
        // Like a network without paths: nothing floats over a map that is not there.
        expect(container.querySelector('[data-stage="map"]')).toBeNull()
        expect(screen.getByRole('region', { name: 'Esquema de la red' })).toBeInTheDocument()
    })

    it('does not offer what needs the map', async () => {
        show(noWebGl(), { wide: true })
        await screen.findByText(UNSUPPORTED)
        await screen.findByRole('article', { name: 'Moderada. Retraso. Línea L2' })

        expect(screen.queryByRole('button', { name: /Ver en el mapa/ })).not.toBeInTheDocument()
        expect(screen.queryByRole('link', { name: 'Saltar al mapa' })).not.toBeInTheDocument()
    })

    it('offers to reload the page only if reloading can bring the map', async () => {
        const reload = vi.fn()

        show(noWebGl(), { wide: true })
        await screen.findByText(UNSUPPORTED)
        expect(screen.queryByRole('button', { name: 'Recargar página' })).not.toBeInTheDocument()

        cleanup()
        show(new Error('caído'), { wide: true })
        await screen.findByText(UNAVAILABLE)
        vi.stubGlobal('location', { reload })
        await userEvent.setup().click(screen.getByRole('button', { name: 'Recargar página' }))

        expect(reload).toHaveBeenCalledOnce()
    })

    it('on phones, "Ver en el mapa" ends in the diagram and no line stays chosen', async () => {
        show(noWebGl(), { wide: false, affected: ['101', '102'] })
        const panel = await screen.findByRole('article', { name: 'Moderada. Retraso. 2 líneas' })

        await userEvent.setup().click(within(panel).getByRole('button', { name: /Ver en el mapa/ }))

        expect(await screen.findByText(UNSUPPORTED)).toBeInTheDocument()
        expect(screen.getByRole('img', { name: /Esquema/ })).toBeInTheDocument()
        await waitFor(() => expect(panel).not.toHaveAttribute('aria-current'))
        // The fold of the map is gone: whoever asked for it is taken to what is in its place.
        await waitFor(() => expect(vi.mocked(Element.prototype.scrollIntoView).mock.contexts.at(-1)).toBe(screen.getByRole('region', { name: 'Esquema de la red' })))
    })
})
