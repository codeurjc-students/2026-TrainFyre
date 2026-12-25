// @vitest-environment jsdom
import { cleanup, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { LineChoice, LineTags } from '../../src/components/LineChoice'
import { MapStatus } from '../../src/components/MapStatus'
import { useResource } from '../../src/hooks/useResource'
import { emptyFilters } from '../../src/model'
import { NetworkFields } from '../../src/pages/incidences/NetworkFields'
import { NetworkFilter } from '../../src/pages/incidences/NetworkFilter'
import { render } from './render'

import type { Filters, NetworkLine, TransportMap, TransportMapSummary } from '../../src/model'

vi.mock('../../src/hooks/useResource', () => ({ useResource: vi.fn() }))

const resource = vi.mocked(useResource)

function summary(id: string, name: string, externalId: string): TransportMapSummary {
    return { id, provider: 'seed', externalId, name, timezone: 'Europe/Madrid', country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z' }
}

function line(id: number, externalId: string, shortName: string, longName: string, color = '004B8D'): NetworkLine {
    return { id, externalId, shortName, longName, type: 'METRO', color, textColor: 'FFFFFF' }
}

const metro = summary('m1', 'Metro de Madrid', '1')
const cercanias = summary('m2', 'Cercanías Madrid', '2')
const maps = [metro, cercanias]
const l1 = line(1, '101', 'L1', 'Línea 1: Norte - Sur')
const l6 = line(6, '106', 'L6', 'Línea 6: Circular')
const metroDetail: TransportMap = { ...metro, lines: [l1, l6] }
const table = {
    'map-summaries': maps,
    [`map:${metro.id}`]: metroDetail,
    [`map:${cercanias.id}`]: { ...cercanias, lines: [] },
    network: [metroDetail],
}

afterEach(() => {
    cleanup()
    resource.mockReset()
})

function provide() {
    resource.mockImplementation(((key: string) => ({
        data: key.startsWith('network:') ? table.network : (table as Record<string, unknown>)[key],
        error: '',
        loading: false,
        reload: vi.fn(),
    })) as typeof useResource)
}

function formValue(container: HTMLElement, name: string) {
    return new FormData(container.querySelector('form')!).get(name)
}

describe('status of the lines of a map', () => {
    it('says nothing without a map or when it has already loaded', () => {
        const { container, rerender } = render(
            <MapStatus mapId={undefined} resource={{ loading: true, error: '', reload: vi.fn() }} />,
        )

        expect(container).toBeEmptyDOMElement()

        rerender(<MapStatus mapId="m1" resource={{ loading: false, error: '', reload: vi.fn() }} />)

        expect(container).toBeEmptyDOMElement()
    })

    it('tells the load and, if it fails, allows retrying', async () => {
        const events = userEvent.setup()
        const reload = vi.fn()

        const { rerender } = render(<MapStatus mapId="m1" resource={{ loading: true, error: '', reload }} />)

        expect(screen.getByText('Cargando las líneas…')).toBeInTheDocument()

        rerender(<MapStatus mapId="m1" resource={{ loading: false, error: 'Sin conexión', reload }} />)
        await events.click(screen.getByRole('button', { name: 'Reintentar' }))

        expect(screen.getByRole('alert')).toHaveTextContent('Sin conexión')
        expect(reload).toHaveBeenCalledOnce()
    })
})

describe('plates with the color of the API', () => {
    it('keeps the color when the code can be read and changes to ink on white with a border when it cannot', () => {
        const faint = line(2, '2', 'L2', 'Dos', 'FFD400')

        render(<LineTags lines={[l1, faint]} onRemove={vi.fn()} />)

        expect(screen.getByText('L1')).toHaveStyle({ background: 'rgb(0, 75, 141)', color: 'rgb(255, 255, 255)' })
        expect(screen.getByText('L2')).toHaveStyle({ background: 'rgb(255, 255, 255)', color: 'rgb(18, 38, 58)' })
        expect(screen.getByText('L2').style.border).toContain('3px solid')
    })

    it('offers to check and uncheck them all only if requested and there is more than one line', async () => {
        const events = userEvent.setup()
        const onToggleAll = vi.fn()
        const props = { label: 'Líneas', onToggle: vi.fn() }

        const { rerender } = render(<LineChoice {...props} lines={[l1]} isSelected={() => false} onToggleAll={onToggleAll} />)

        expect(screen.queryByRole('button')).not.toBeInTheDocument()

        rerender(<LineChoice {...props} lines={[l1, l6]} isSelected={() => false} />)

        expect(screen.queryByRole('button')).not.toBeInTheDocument()

        rerender(<LineChoice {...props} lines={[l1, l6]} isSelected={() => false} onToggleAll={onToggleAll} />)
        await events.click(screen.getByRole('button', { name: 'Marcar todas las líneas' }))

        expect(onToggleAll).toHaveBeenCalledWith(true)

        rerender(<LineChoice {...props} lines={[l1, l6]} isSelected={() => true} onToggleAll={onToggleAll} />)
        await events.click(screen.getByRole('button', { name: 'Quitar todas las líneas' }))

        expect(onToggleAll).toHaveBeenLastCalledWith(false)
    })
})

describe('affected network: check all, warning and headings', () => {
    it('checks and unchecks every line of the map and uses level 2 headings', async () => {
        const events = userEvent.setup()
        provide()

        const { container } = render(
            <form><NetworkFields initial={{ provider: 'seed', mapExternalId: '1', lineExternalIds: ['999'] }} /></form>,
        )

        await events.click(screen.getByRole('button', { name: 'Marcar todas las líneas' }))

        expect(formValue(container, 'lineExternalIds')).toBe('999, 101, 106')
        expect(screen.getByRole('heading', { name: 'Líneas de Metro de Madrid', level: 2 })).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Líneas afectadas', level: 2 })).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Quitar todas las líneas' }))

        expect(formValue(container, 'lineExternalIds')).toBe('999')
    })

    it('warns that changing the map removes the checked lines, only if there were any', async () => {
        const events = userEvent.setup()
        provide()

        render(<form><NetworkFields /></form>)

        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.click(screen.getByRole('option', { name: /Metro de Madrid/ }))
        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.click(screen.getByRole('option', { name: /Cercanías/ }))

        expect(screen.queryByText(/Se han quitado las líneas/)).not.toBeInTheDocument()

        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.click(screen.getByRole('option', { name: /Metro de Madrid/ }))
        await events.click(screen.getByRole('checkbox', { name: /L1.*Norte - Sur/ }))
        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.click(screen.getByRole('option', { name: /Cercanías/ }))

        expect(screen.getByText('Se han quitado las líneas marcadas del mapa anterior.')).toBeInTheDocument()
    })
})

describe('network filter of the incidences', () => {
    function Filter({ initial = emptyFilters }: { readonly initial?: Filters }) {
        const [filters, setFilters] = useState<Filters>(initial)

        return (
            <NetworkFilter
                filters={filters}
                onChange={(key, value) => setFilters(previous => ({ ...previous, [key]: value }))}
            />
        )
    }

    it('shows every line by default and lets it be narrowed down to several', async () => {
        const events = userEvent.setup()
        provide()

        render(<Filter initial={{ ...emptyFilters, provider: 'seed', map: '1' }} />)

        expect(screen.getByText('Sin líneas marcadas: se muestran todas las del mapa.')).toBeInTheDocument()

        await events.click(screen.getByRole('checkbox', { name: /L1.*Norte - Sur/ }))
        await events.click(screen.getByRole('checkbox', { name: /L6.*Circular/ }))

        expect(screen.getByText('Solo se muestran las incidencias de las líneas marcadas.')).toBeInTheDocument()
        expect(screen.getByRole('checkbox', { name: /L1.*Norte - Sur/ })).toBeChecked()
        expect(screen.getByRole('checkbox', { name: /L6.*Circular/ })).toBeChecked()

        await events.click(screen.getByRole('checkbox', { name: /L1.*Norte - Sur/ }))

        expect(screen.getByRole('checkbox', { name: /L1.*Norte - Sur/ })).not.toBeChecked()

        await events.click(screen.getByRole('button', { name: 'Marcar todas las líneas' }))
        await events.click(screen.getByRole('button', { name: 'Quitar todas las líneas' }))

        expect(screen.getByText('Sin líneas marcadas: se muestran todas las del mapa.')).toBeInTheDocument()
    })

    it('warns that changing the map removes the checked lines, only if there were any', async () => {
        const events = userEvent.setup()
        provide()

        render(<Filter initial={{ ...emptyFilters, provider: 'seed', map: '1' }} />)

        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.click(screen.getByRole('option', { name: /Cercanías/ }))

        expect(screen.queryByText(/Se han quitado las líneas/)).not.toBeInTheDocument()

        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.click(screen.getByRole('option', { name: /Metro de Madrid/ }))
        await events.click(screen.getByRole('checkbox', { name: /L1.*Norte - Sur/ }))
        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.click(screen.getByRole('option', { name: /Cercanías/ }))

        expect(screen.getByText('Se han quitado las líneas marcadas del mapa anterior.')).toBeInTheDocument()

        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.click(screen.getByRole('option', { name: /Metro de Madrid/ }))
        await events.click(screen.getByRole('checkbox', { name: /L1.*Norte - Sur/ }))

        expect(screen.queryByText(/Se han quitado las líneas/)).not.toBeInTheDocument()
    })

    it('removing the map goes back to every line', async () => {
        const events = userEvent.setup()
        provide()

        render(<Filter initial={{ ...emptyFilters, provider: 'seed', map: '1', line: ['101'] }} />)

        await events.clear(screen.getByRole('combobox', { name: 'Mapa' }))

        expect(screen.queryByRole('group', { name: 'Líneas de Metro de Madrid' })).not.toBeInTheDocument()
    })
})
