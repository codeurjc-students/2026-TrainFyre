// @vitest-environment jsdom
import { cleanup, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { LinePicker } from '../../src/components/LinePicker'
import { Badge, SeverityBadge } from '../../src/components/ui/Badge'
import { Button, ButtonLink } from '../../src/components/ui/Button'
import { buttonClasses } from '../../src/components/ui/buttonClasses'
import { Card } from '../../src/components/ui/Card'
import { Bar, Loading } from '../../src/components/ui/Skeleton'
import { clearMapCache, getMap } from '../../src/api'
import { loadMap } from '../../src/api/client'
import { useResource } from '../../src/hooks/useResource'
import { severityOrder } from '../../src/model'
import { render } from './render'

import type { TransportMap } from '../../src/model'

vi.mock('../../src/hooks/useResource', () => ({ useResource: vi.fn() }))
vi.mock('../../src/api/client', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/client')>(),
    loadMap: vi.fn(),
}))

const resource = vi.mocked(useResource)

const metro: TransportMap = {
    id: '22222222-2222-4222-8222-222222222201',
    provider: 'seed',
    externalId: '1',
    name: 'Metro',
    timezone: 'Europe/Madrid',
    country: 'ES',
    website: null,
    lastUpdatedAt: '2026-10-02T00:00:00Z',
    lines: [
        { id: 1, externalId: '101', shortName: 'L1', longName: 'Línea 1: Norte - Sur', type: 'METRO', color: '2DBEF0', textColor: 'FFFFFF' },
        { id: 6, externalId: '106', shortName: 'L6', longName: 'Línea 6: Circular', type: 'METRO', color: '9A9A9A', textColor: 'FFFFFF' },
    ],
}

interface Settings {
    readonly loading?: string[]
    readonly errors?: Record<string, string>
}

/** Answers each resource by its key; `settings` simulates slow loads or specific errors. */
function provide(table: Record<string, unknown>, { loading = [], errors = {} }: Settings = {}) {
    resource.mockImplementation(((key: string) => ({
        data: table[key],
        error: errors[key] ?? '',
        loading: loading.includes(key),
        reload: vi.fn(),
    })) as typeof useResource)
}

const { lines: _lines, ...metroSummary } = metro
const openMetro = { 'map-summaries': [metroSummary], [`map:${metro.id}`]: metro }

/** Values that the form with that name would send. */
function submitted(container: HTMLElement, name: string): string[] {
    const form = container.querySelector('form')!

    return new FormData(form).getAll(name).map(String)
}

afterEach(() => {
    cleanup()
    resource.mockReset()
    clearMapCache()
})

/** Leaves the map in the cache, as if it had already been loaded on another screen. */
async function cacheMap(map: TransportMap) {
    vi.mocked(loadMap).mockResolvedValueOnce(map)
    await getMap(map.id)
}

describe('line picker', () => {
    async function chooseMetro(events: ReturnType<typeof userEvent.setup>) {
        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.click(screen.getByRole('option', { name: /Metro/ }))
    }

    it('shows as tags the lines already chosen, with their name', async () => {
        await cacheMap(metro)
        provide(openMetro)

        render(<LinePicker selected={[6]} />)

        expect(screen.getByRole('group', { name: 'Líneas que quieres seguir' })).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Tus líneas (1)' })).toBeInTheDocument()
        expect(screen.getByText('L6')).toBeInTheDocument()
        expect(screen.getByText('Circular')).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Quitar la línea L6' })).toBeInTheDocument()
    })

    it('says that there are no lines yet and requests the ones of no map until it is searched', () => {
        provide(openMetro)

        render(<LinePicker selected={[]} />)

        expect(screen.getByText('Todavía no has elegido ninguna línea.')).toBeInTheDocument()
        expect(screen.queryByRole('group', { name: 'Líneas de Metro' })).not.toBeInTheDocument()
    })

    it('on searching a map it offers its lines and sends the identifiers of all the chosen ones', async () => {
        const events = userEvent.setup()
        await cacheMap(metro)
        provide(openMetro)

        const { container } = render(<form><LinePicker selected={[6]} /></form>)

        await chooseMetro(events)

        expect(screen.getByRole('checkbox', { name: /L6.*Circular/ })).toBeChecked()
        expect(screen.getByRole('checkbox', { name: /L1.*Norte - Sur/ })).not.toBeChecked()

        await events.click(screen.getByRole('checkbox', { name: /L1.*Norte - Sur/ }))

        expect(submitted(container, 'lines')).toEqual(['6', '1'])

        await events.click(screen.getByRole('button', { name: 'Quitar la línea L6' }))

        expect(submitted(container, 'lines')).toEqual(['1'])
        expect(screen.getByRole('checkbox', { name: /L6.*Circular/ })).not.toBeChecked()
    })

    it('checks or unchecks at once every line of the map and keeps the ones of other maps', async () => {
        const events = userEvent.setup()
        provide(openMetro)

        const { container } = render(<form><LinePicker selected={[99, 6]} /></form>)

        await chooseMetro(events)
        await events.click(screen.getByRole('button', { name: 'Marcar todas las líneas' }))

        expect(submitted(container, 'lines')).toEqual(['99', '1', '6'])

        await events.click(screen.getByRole('button', { name: 'Quitar todas las líneas' }))

        expect(submitted(container, 'lines')).toEqual(['99'])
    })

    it('keeps the subscribed lines that are no longer in the catalogue', async () => {
        await cacheMap(metro)
        provide(openMetro)

        const { container } = render(<form><LinePicker selected={[6, 99]} /></form>)

        expect(screen.getByText('#99')).toBeInTheDocument()
        expect(submitted(container, 'lines')).toEqual(['6', '99'])
    })

    it('lets the load of the maps be retried', async () => {
        const reload = vi.fn()
        resource.mockImplementation((() => ({ data: undefined, error: 'Sin conexión', loading: false, reload })) as typeof useResource)

        render(<LinePicker selected={[]} />)
        await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }))

        expect(reload).toHaveBeenCalledOnce()
    })

    it('tells the load of the map catalogue', () => {
        provide({}, { loading: ['map-summaries'] })

        render(<LinePicker selected={[]} />)

        expect(screen.getByText('Cargando los mapas…')).toBeInTheDocument()
    })

    it('says if the lines of a map cannot be loaded', async () => {
        const events = userEvent.setup()
        provide(openMetro, { errors: { [`map:${metro.id}`]: 'Sin conexión' } })

        render(<LinePicker selected={[]} />)
        await chooseMetro(events)

        expect(screen.getByRole('alert')).toHaveTextContent('Sin conexión')
    })

    it.each([
        ['the load fails', undefined, 'Sin conexión'],
        ['the catalogue is empty', [], ''],
    ])('keeps the chosen lines and explains it when %s', async (_name, maps, error) => {
        provide({ 'map-summaries': maps }, { errors: error ? { 'map-summaries': error } : {} })

        const { container } = render(<form><LinePicker selected={[3, 4]} /></form>)

        expect(screen.getByRole('alert')).toHaveTextContent(error || 'No hay mapas disponibles.')
        expect(screen.queryByRole('textbox')).not.toBeInTheDocument()
        expect(submitted(container, 'lines')).toEqual(['3', '4'])

        await userEvent.click(screen.getByRole('button', { name: 'Quitar la línea #3' }))

        expect(submitted(container, 'lines')).toEqual(['4'])
    })
})

describe('interface parts', () => {
    it.each([
        ['secondary by default', undefined, false, /secondary/],
        ['primary', 'primary' as const, false, /primary/],
        ['compact danger', 'danger' as const, true, /danger.*compact/],
    ])('composes the classes of a button %s', (_name, variant, compact, expected) => {
        expect(buttonClasses({ variant, compact })).toMatch(expected)
    })

    it('shows a button and a link that looks like a button', () => {
        render(
            <>
                <Button variant="primary" type="submit">Enviar</Button>
                <ButtonLink to="/cuenta">Cuenta</ButtonLink>
            </>,
        )

        expect(screen.getByRole('button', { name: 'Enviar' })).toHaveAttribute('type', 'submit')
        expect(screen.getByRole('link', { name: 'Cuenta' })).toHaveAttribute('href', '/cuenta')
    })

    it.each([
        ['with a danger border', { danger: true }, /danger/],
        ['narrow', { narrow: true }, /narrow/],
        ['without padding', { flush: true }, /flush/],
    ])('gives a card the look %s', (_name, props, expected) => {
        const { container } = render(<Card {...props}>Contenido</Card>)

        expect(container.firstElementChild?.className).toMatch(expected)
    })

    it.each(severityOrder)('labels the severity %s with its word and its mark', severity => {
        const { container } = render(<SeverityBadge severity={severity} />)

        expect(container.querySelector('svg')).toHaveAttribute('aria-hidden', 'true')
        expect(container.textContent).not.toBe('')
    })

    it('shows a neutral label and an announced loading state', () => {
        render(<><Badge>En pruebas</Badge><Loading label="Cargando…"><Bar /></Loading></>)

        expect(screen.getByText('En pruebas')).toBeInTheDocument()
        expect(screen.getByText('Cargando…')).toBeInTheDocument()
        expect(screen.getByRole('status')).toHaveAttribute('aria-busy', 'true')
    })
})
