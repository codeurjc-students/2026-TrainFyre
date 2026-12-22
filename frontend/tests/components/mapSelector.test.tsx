// @vitest-environment jsdom
import { cleanup, fireEvent, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { LineChoice, LineTags } from '../../src/components/LineChoice'
import { MapCatalog } from '../../src/components/MapCatalog'
import { MAX_RESULTS, MapSearch } from '../../src/components/MapSearch'
import { useResource } from '../../src/hooks/useResource'
import { NetworkFields } from '../../src/pages/incidences/NetworkFields'
import { render } from './render'

import type { NetworkLine, TransportMap, TransportMapSummary } from '../../src/model'

vi.mock('../../src/hooks/useResource', () => ({ useResource: vi.fn() }))

const resource = vi.mocked(useResource)

function summary(id: string, name: string, externalId: string, country = 'ES'): TransportMapSummary {
    return { id, provider: 'seed', externalId, name, timezone: 'Europe/Madrid', country, website: null, lastUpdatedAt: '2026-10-02T00:00:00Z' }
}

function line(id: number, externalId: string, shortName: string, longName: string): NetworkLine {
    return { id, externalId, shortName, longName, type: 'METRO', color: '2DBEF0', textColor: 'FFFFFF' }
}

const metro = summary('m1', 'Metro de Madrid', '1')
const cercanias = summary('m2', 'Cercanías Madrid', '2')
const buses = summary('m3', 'Autobuses urbanos', '3', 'PT')
const maps = [metro, cercanias, buses]
const l1 = line(1, '101', 'L1', 'Línea 1: Norte - Sur')
const l6 = line(6, '106', 'L6', 'Línea 6: Circular')
const metroDetail: TransportMap = { ...metro, lines: [l1, l6] }

afterEach(() => {
    cleanup()
    resource.mockReset()
})

function provide(table: Record<string, unknown>, errors: Record<string, string> = {}) {
    resource.mockImplementation(((key: string) => ({
        data: key.startsWith('network:') ? (table.network ?? []) : table[key],
        error: errors[key] ?? '',
        loading: false,
        reload: vi.fn(),
    })) as typeof useResource)
}

interface HarnessProps {
    readonly items?: TransportMapSummary[]
    readonly initial?: string
    readonly clearable?: boolean
    readonly preferredIds?: string[]
    readonly loadingMore?: boolean
    readonly onSelect?: (map: TransportMapSummary | undefined) => void
}

function Harness({ items = maps, initial, clearable = false, preferredIds, loadingMore, onSelect }: HarnessProps) {
    const [selectedId, setSelectedId] = useState(initial)

    return (
        <MapSearch
            label="Red"
            hint="Busca por nombre"
            maps={items}
            selectedId={selectedId}
            preferredIds={preferredIds}
            clearable={clearable}
            loadingMore={loadingMore}
            onSelect={choice => {
                setSelectedId(choice?.id)
                onSelect?.(choice)
            }}
        />
    )
}

const optionNames = () => screen.queryAllByRole('option').map(option => option.textContent)

describe('map search', () => {
    it('shows the maps by name on focusing the field and not before', async () => {
        const events = userEvent.setup()

        render(<Harness />)

        expect(screen.queryByRole('listbox')).not.toBeInTheDocument()
        expect(screen.getByText('Busca por nombre')).toBeInTheDocument()

        await events.click(screen.getByRole('combobox', { name: 'Red' }))

        expect(screen.getByRole('combobox', { name: 'Red' })).toHaveAttribute('aria-expanded', 'true')
        expect(optionNames()).toEqual(['Autobuses urbanosPT', 'Cercanías MadridES', 'Metro de MadridES'])
        expect(screen.getByRole('status')).toHaveTextContent('3 mapas encontrados.')
    })

    it('filters on typing an approximate idea, ignoring accents and case', async () => {
        const events = userEvent.setup()

        render(<Harness />)
        await events.type(screen.getByRole('combobox', { name: 'Red' }), 'CERCANIAS')

        expect(optionNames()).toEqual(['Cercanías MadridES'])
        expect(screen.getByRole('status')).toHaveTextContent('1 mapa encontrado.')
    })

    it('chooses with a click, shows the name and closes the list', async () => {
        const events = userEvent.setup()
        const onSelect = vi.fn()

        render(<Harness onSelect={onSelect} />)
        await events.type(screen.getByRole('combobox', { name: 'Red' }), 'metro madrid')
        await events.click(screen.getByRole('option', { name: /Metro de Madrid/ }))

        expect(onSelect).toHaveBeenCalledWith(metro)
        expect(screen.getByRole('combobox', { name: 'Red' })).toHaveValue('Metro de Madrid')
        expect(screen.queryByRole('listbox')).not.toBeInTheDocument()
    })

    it('pressing the field does not select the text of the chosen map', async () => {
        const events = userEvent.setup()

        render(<Harness initial="m1" />)
        const field = screen.getByRole('combobox', { name: 'Red' })

        await events.click(field)

        expect((field as HTMLInputElement).selectionStart).toBe((field as HTMLInputElement).selectionEnd)
        expect(screen.getByRole('listbox')).toBeInTheDocument()
    })

    it('the first thing typed replaces the shown map and the following is added', async () => {
        const events = userEvent.setup()

        render(<Harness initial="m1" />)
        const field = screen.getByRole('combobox', { name: 'Red' })

        await events.type(field, 'cer')

        expect(field).toHaveValue('cer')
    })

    it.each([
        ['a repeated letter at the end', 'Metro de Madridd', 'd'],
        ['a word pasted in the middle', 'Metro cercanias de Madrid', 'cercanias '],
        ['deleting a letter, which empties the field', 'Metro de Madri', ''],
    ])('what is typed over the shown map replaces it: %s', async (_name, edited, expected) => {
        render(<Harness initial="m1" />)
        const field = screen.getByRole('combobox', { name: 'Red' })

        fireEvent.change(field, { target: { value: edited } })

        expect(field).toHaveValue(expected)
    })

    it('if it is already being edited, what is typed is added without replacing anything', async () => {
        const events = userEvent.setup()
        render(<Harness initial="m1" />)
        const field = screen.getByRole('combobox', { name: 'Red' })

        await events.type(field, 'cer')
        await events.type(field, 'can')

        expect(field).toHaveValue('cercan')
    })

    it('works with the keyboard: arrows, Enter and Escape', async () => {
        const events = userEvent.setup()
        const onSelect = vi.fn()

        render(<Harness onSelect={onSelect} />)

        const search = screen.getByRole('combobox', { name: 'Red' })

        await events.click(search)
        await events.keyboard('{ArrowDown}')
        expect(search).toHaveAttribute('aria-activedescendant', screen.getAllByRole('option')[1].id)
        expect(screen.getAllByRole('option')[1]).toHaveAttribute('data-active', 'true')

        await events.keyboard('{ArrowUp}{ArrowUp}')
        expect(search).toHaveAttribute('aria-activedescendant', screen.getAllByRole('option')[2].id)

        await events.keyboard('{Enter}')
        expect(onSelect).toHaveBeenCalledWith(metro)

        // With the list closed, the first arrow only opens it and lands on the chosen map.
        await events.keyboard('{ArrowDown}')
        expect(screen.getByRole('listbox')).toBeInTheDocument()
        expect(search).toHaveAttribute('aria-activedescendant', screen.getAllByRole('option')[0].id)
        expect(screen.getAllByRole('option')[0]).toHaveAttribute('aria-selected', 'true')

        await events.keyboard('{Escape}')
        expect(screen.queryByRole('listbox')).not.toBeInTheDocument()
        expect(search).toHaveValue('Metro de Madrid')
    })

    it('opens the list with the arrows and does nothing with other keys or with Enter if it is closed', async () => {
        const events = userEvent.setup()
        const onSelect = vi.fn()

        render(<Harness onSelect={onSelect} />)
        screen.getByRole('combobox', { name: 'Red' }).focus()
        await events.keyboard('{Escape}{Enter}')

        expect(onSelect).not.toHaveBeenCalled()

        await events.keyboard('{ArrowUp}')
        expect(screen.getByRole('listbox')).toBeInTheDocument()

        await events.keyboard('a{Tab}')
        expect(screen.queryByRole('listbox')).not.toBeInTheDocument()
    })

    it('does not submit the form on pressing Enter over an option', async () => {
        const events = userEvent.setup()
        const submit = vi.fn((event: { preventDefault: () => void }) => event.preventDefault())

        render(<form onSubmit={submit}><Harness /></form>)
        await events.type(screen.getByRole('combobox', { name: 'Red' }), 'metro{Enter}')

        expect(submit).not.toHaveBeenCalled()
    })

    it('says that there are no results and repeats what was typed', async () => {
        const events = userEvent.setup()

        render(<Harness />)
        await events.type(screen.getByRole('combobox', { name: 'Red' }), 'zzzz  ')

        expect(screen.getByText('No encontramos ningún mapa con «zzzz». Prueba con otra palabra.')).toBeInTheDocument()
        expect(screen.queryByRole('listbox')).not.toBeInTheDocument()
        expect(screen.getByRole('status')).toHaveTextContent('Sin resultados.')
        expect(screen.getByRole('combobox', { name: 'Red' })).not.toHaveAttribute('aria-activedescendant')
        expect(screen.getByRole('combobox', { name: 'Red' })).toHaveAttribute('aria-expanded', 'false')
        expect(screen.getByRole('combobox', { name: 'Red' })).not.toHaveAttribute('aria-controls')

        await events.keyboard('{ArrowDown}{Enter}')
        expect(screen.getByRole('combobox', { name: 'Red' })).toHaveValue('zzzz  ')
    })

    it('explains that there are no maps when the catalogue is empty', async () => {
        const events = userEvent.setup()

        render(<Harness items={[]} />)
        await events.click(screen.getByRole('combobox', { name: 'Red' }))

        expect(screen.getByText('No encontramos ningún mapa. Prueba con otra palabra.')).toBeInTheDocument()
    })

    it('limits the list and says how many results are left', async () => {
        const events = userEvent.setup()
        const many = Array.from({ length: MAX_RESULTS + 3 }, (_, index) => summary(`x${index}`, `Mapa ${index}`, `${index}`))

        render(<Harness items={many} />)
        await events.click(screen.getByRole('combobox', { name: 'Red' }))

        expect(screen.getAllByRole('option')).toHaveLength(MAX_RESULTS)
        expect(screen.getByText('Sigue escribiendo para acotar (3 más).')).toBeInTheDocument()
        expect(screen.getByRole('status')).toHaveTextContent('11 mapas encontrados.')
    })

    it('says that maps keep arriving while the other pages are downloaded', async () => {
        const events = userEvent.setup()

        const { rerender } = render(<Harness loadingMore />)

        await events.click(screen.getByRole('combobox', { name: 'Red' }))

        expect(screen.getByText('Cargando más mapas…')).toBeInTheDocument()

        rerender(<Harness />)

        expect(screen.queryByText('Cargando más mapas…')).not.toBeInTheDocument()
    })

    it('offers first the chosen map and the preferred ones and marks it', async () => {
        const events = userEvent.setup()

        render(<Harness initial="m2" preferredIds={['m3']} />)
        await events.click(screen.getByRole('combobox', { name: 'Red' }))

        expect(optionNames()).toEqual(['Cercanías Madrid (elegido) ✓ES', 'Autobuses urbanosPT', 'Metro de MadridES'])
        expect(screen.getAllByRole('option')[0]).toHaveAttribute('aria-selected', 'true')
        expect(screen.getAllByRole('option')[1]).toHaveAttribute('aria-selected', 'false')
        expect(screen.getByText('(elegido)')).toHaveClass('sr-only')
    })

    it('highlights an option on hover and does not steal the focus on pressing it', async () => {
        const events = userEvent.setup()

        render(<Harness />)
        await events.click(screen.getByRole('combobox', { name: 'Red' }))
        await events.hover(screen.getAllByRole('option')[2])

        expect(screen.getAllByRole('option')[2]).toHaveAttribute('data-active', 'true')

        await events.pointer({ keys: '[MouseLeft>]', target: screen.getAllByRole('option')[2] })

        expect(screen.getByRole('combobox', { name: 'Red' })).toHaveFocus()
    })

    it('empties the choice only if the field is clearable', async () => {
        const events = userEvent.setup()
        const onSelect = vi.fn()

        const { unmount } = render(<Harness initial="m1" clearable onSelect={onSelect} />)

        await events.clear(screen.getByRole('combobox', { name: 'Red' }))

        expect(onSelect).toHaveBeenCalledWith(undefined)
        unmount()
        onSelect.mockClear()

        render(<Harness initial="m1" onSelect={onSelect} />)
        await events.clear(screen.getByRole('combobox', { name: 'Red' }))

        expect(onSelect).not.toHaveBeenCalled()

        await events.tab()
        expect(screen.getByRole('combobox', { name: 'Red' })).toHaveValue('Metro de Madrid')
    })

    it('does not discard what was typed on leaving if it can only be one map, and discards it if in doubt', async () => {
        const events = userEvent.setup()
        const onSelect = vi.fn()

        render(<Harness onSelect={onSelect} />)

        const search = screen.getByRole('combobox', { name: 'Red' })

        await events.type(search, 'cercanias')
        await events.tab()

        expect(onSelect).toHaveBeenCalledWith(cercanias)
        expect(search).toHaveValue('Cercanías Madrid')

        await events.clear(search)
        await events.type(search, 'madrid')
        await events.tab()

        expect(onSelect).toHaveBeenCalledOnce()
        expect(search).toHaveValue('Cercanías Madrid')
    })

    it('Escape cancels: goes back to the chosen map without confirming what was typed', async () => {
        const events = userEvent.setup()
        const onSelect = vi.fn()

        render(<Harness initial="m1" onSelect={onSelect} />)

        const search = screen.getByRole('combobox', { name: 'Red' })

        await events.type(search, 'cercanias{Escape}')

        expect(onSelect).not.toHaveBeenCalled()
        expect(search).toHaveValue('Metro de Madrid')
        expect(screen.queryByRole('listbox')).not.toBeInTheDocument()
    })

    it('tabbing to the field does not open the list: it opens with the arrow or on typing', async () => {
        const events = userEvent.setup()

        render(<Harness />)
        await events.tab()

        expect(screen.getByRole('combobox', { name: 'Red' })).toHaveFocus()
        expect(screen.queryByRole('listbox')).not.toBeInTheDocument()

        await events.keyboard('{ArrowDown}')

        expect(screen.getByRole('listbox')).toBeInTheDocument()
    })

    it('keeps the list open while the focus is still inside the search', async () => {
        const events = userEvent.setup()

        render(<><Harness /><button type="button">Fuera</button></>)
        await events.click(screen.getByRole('combobox', { name: 'Red' }))
        await events.click(screen.getByRole('option', { name: /Cercanías/ }))
        await events.click(screen.getByRole('combobox', { name: 'Red' }))

        expect(screen.getByRole('listbox')).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Fuera' }))

        expect(screen.queryByRole('listbox')).not.toBeInTheDocument()
    })
})

describe('map catalogue', () => {
    const catalog = (overrides: Partial<{ data: TransportMapSummary[], error: string, loading: boolean }>) => ({
        data: maps,
        error: '',
        loading: false,
        reload: vi.fn(),
        ...overrides,
    })

    it('tells the load', () => {
        render(<MapCatalog catalog={catalog({ loading: true })}>{() => <p>lista</p>}</MapCatalog>)

        expect(screen.getByText('Cargando los mapas…')).toBeInTheDocument()
    })

    it('passes the maps to whoever needs them, also if there are none', () => {
        const { unmount } = render(<MapCatalog catalog={catalog({})}>{items => <p>{items.length} mapas</p>}</MapCatalog>)

        expect(screen.getByText('3 mapas')).toBeInTheDocument()
        unmount()

        render(<MapCatalog catalog={catalog({ data: undefined })}>{items => <p>{items.length} mapas</p>}</MapCatalog>)

        expect(screen.getByText('0 mapas')).toBeInTheDocument()
    })

    it('shows the error with a button to retry or with an alternative', async () => {
        const events = userEvent.setup()
        const failed = catalog({ error: 'Sin conexión' })

        const { unmount } = render(<MapCatalog catalog={failed}>{() => <p>lista</p>}</MapCatalog>)

        expect(screen.getByRole('alert')).toHaveTextContent('Sin conexión')

        await events.click(screen.getByRole('button', { name: 'Reintentar' }))

        expect(failed.reload).toHaveBeenCalledOnce()
        unmount()

        render(<MapCatalog catalog={failed} fallback={<p>a mano</p>}>{() => <p>lista</p>}</MapCatalog>)

        expect(screen.getByText('a mano')).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: 'Reintentar' })).not.toBeInTheDocument()
    })
})

describe('line plates', () => {
    it('checks and unchecks the lines of a map with their code and their route', async () => {
        const events = userEvent.setup()
        const onToggle = vi.fn()

        render(<LineChoice lines={[l1, l6]} label="Líneas de Metro" isSelected={item => item.id === 6} onToggle={onToggle} />)

        const group = screen.getByRole('group', { name: 'Líneas de Metro' })

        expect(within(group).getByRole('checkbox', { name: /L6.*Circular/ })).toBeChecked()

        await events.click(within(group).getByRole('checkbox', { name: /L1.*Norte - Sur/ }))

        expect(onToggle).toHaveBeenCalledWith(l1)
    })

    it('lists the chosen lines with a button to remove each one, including the ones that only have a code', async () => {
        const events = userEvent.setup()
        const onRemove = vi.fn()
        const unknown = line(-1, '999', '999', '')

        render(<LineTags lines={[l1, unknown]} onRemove={onRemove} />)

        expect(screen.getAllByRole('listitem')).toHaveLength(2)
        expect(screen.getByText('Norte - Sur')).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Quitar la línea 999' }))

        expect(onRemove).toHaveBeenCalledWith(unknown)
    })
})

describe('affected network of an incidence', () => {
    function submitted(container: HTMLElement) {
        const data = new FormData(container.querySelector('form')!)

        return {
            provider: data.get('provider'),
            mapExternalId: data.get('mapExternalId'),
            lineExternalIds: data.get('lineExternalIds'),
        }
    }

    const table = { 'map-summaries': maps, [`map:${metro.id}`]: metroDetail, network: [metroDetail] }

    it('searches the map by its name, checks lines and sends the external identifiers', async () => {
        const events = userEvent.setup()
        provide(table)

        const { container } = render(<form><NetworkFields /></form>)

        expect(screen.queryByRole('textbox', { name: 'Proveedor' })).not.toBeInTheDocument()

        await events.type(screen.getByRole('combobox', { name: 'Mapa' }), 'metro madrid')
        await events.click(screen.getByRole('option', { name: /Metro de Madrid/ }))
        await events.click(screen.getByRole('checkbox', { name: /L6.*Circular/ }))
        await events.click(screen.getByRole('checkbox', { name: /L1.*Norte - Sur/ }))

        expect(submitted(container)).toEqual({ provider: 'seed', mapExternalId: '1', lineExternalIds: '106, 101' })
        expect(within(screen.getByRole('list')).getAllByRole('listitem')).toHaveLength(2)

        await events.click(screen.getByRole('checkbox', { name: /L6.*Circular/ }))
        await events.click(screen.getByRole('button', { name: 'Quitar la línea L1' }))

        expect(submitted(container).lineExternalIds).toBe('')
        expect(screen.queryByRole('heading', { name: 'Líneas afectadas' })).not.toBeInTheDocument()
    })

    it('starts without a chosen network and discards the lines on changing the map', async () => {
        const events = userEvent.setup()
        provide(table)

        const { container } = render(<form><NetworkFields /></form>)

        expect(submitted(container)).toEqual({ provider: '', mapExternalId: '', lineExternalIds: '' })

        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.click(screen.getByRole('option', { name: /Metro de Madrid/ }))
        await events.click(screen.getByRole('checkbox', { name: /L1.*Norte - Sur/ }))
        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.click(screen.getByRole('option', { name: /Metro de Madrid/ }))

        expect(submitted(container).lineExternalIds).toBe('101')

        await events.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await events.click(screen.getByRole('option', { name: /Autobuses/ }))

        expect(submitted(container)).toEqual({ provider: 'seed', mapExternalId: '3', lineExternalIds: '' })
    })

    it('opens the incidence with its map and its lines chosen and shows an unknown line as a label', () => {
        provide(table)

        const { container } = render(
            <form>
                <NetworkFields initial={{ provider: 'seed', mapExternalId: '1', lineExternalIds: ['101', '999'] }} />
            </form>,
        )

        expect(screen.getByRole('combobox', { name: 'Mapa' })).toHaveValue('Metro de Madrid')
        expect(screen.getByRole('checkbox', { name: /L1.*Norte - Sur/ })).toBeChecked()
        expect(screen.getByRole('button', { name: 'Quitar la línea 999' })).toBeInTheDocument()
        expect(submitted(container).lineExternalIds).toBe('101, 999')
    })

    it('says if the lines of the map cannot be loaded', () => {
        provide(table, { [`map:${metro.id}`]: 'Sin conexión' })

        render(<NetworkFields initial={{ provider: 'seed', mapExternalId: '1', lineExternalIds: ['101'] }} />)

        expect(screen.getByRole('alert')).toHaveTextContent('Sin conexión')
    })

    it('goes to the fields typed by hand with what was chosen and back to the search', async () => {
        const events = userEvent.setup()
        provide(table)

        render(<form><NetworkFields initial={{ provider: 'seed', mapExternalId: '1', lineExternalIds: ['101'] }} /></form>)

        await events.click(screen.getByRole('checkbox', { name: 'Escribir los identificadores a mano' }))

        expect(screen.getByRole('textbox', { name: 'Proveedor' })).toHaveValue('seed')
        expect(screen.getByRole('textbox', { name: 'ID externo del mapa' })).toHaveValue('1')
        expect(screen.getByRole('textbox', { name: /IDs externos de líneas/ })).toHaveValue('101')

        await events.click(screen.getByRole('checkbox', { name: 'Escribir los identificadores a mano' }))

        expect(screen.getByRole('combobox', { name: 'Mapa' })).toHaveValue('Metro de Madrid')
    })

    it.each([
        ['the network is not in the catalogue', { provider: 'otro', mapExternalId: '77', lineExternalIds: ['A1'] }, 'otro', '77', 'A1'],
        ['the chosen map is from another provider', { provider: 'seed', mapExternalId: '77', lineExternalIds: ['A1'] }, 'seed', '77', 'A1'],
    ])('edits by hand when %s', (_name, initial, provider, mapExternalId, lines) => {
        provide({ ...table, network: [] })

        render(<NetworkFields initial={initial} />)

        expect(screen.getByRole('textbox', { name: 'Proveedor' })).toHaveValue(provider)
        expect(screen.getByRole('textbox', { name: 'ID externo del mapa' })).toHaveValue(mapExternalId)
        expect(screen.getByRole('textbox', { name: /IDs externos de líneas/ })).toHaveValue(lines)
    })

    it('uses fields typed by hand when there are no maps, and when the catalogue does not load', () => {
        provide({ 'map-summaries': [] })

        const { unmount } = render(<NetworkFields />)

        expect(screen.getByRole('textbox', { name: 'Proveedor' })).toHaveValue('')
        unmount()

        provide({}, { 'map-summaries': 'Sin conexión' })
        render(<NetworkFields initial={{ provider: 'seed', mapExternalId: '1', lineExternalIds: ['101', '102'] }} />)

        expect(screen.getByRole('alert')).toHaveTextContent('Sin conexión')
        expect(screen.getByRole('textbox', { name: /IDs externos de líneas/ })).toHaveValue('101, 102')
    })

    it('when the catalogue does not load and there is no initial incidence it leaves the fields empty', () => {
        provide({}, { 'map-summaries': 'Sin conexión' })

        render(<NetworkFields />)

        expect(screen.getByRole('textbox', { name: 'Proveedor' })).toHaveValue('')
    })
})
