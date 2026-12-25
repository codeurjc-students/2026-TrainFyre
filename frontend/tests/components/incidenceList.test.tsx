// @vitest-environment jsdom
import { act, cleanup, renderHook, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { useLocation } from 'react-router'

import { clearMapCache, logout } from '../../src/api'
import { loadIncidencePage } from '../../src/api/client'
import { useIncidences } from '../../src/hooks/useIncidences'
import { useResource } from '../../src/hooks/useResource'
import { IncidenceList } from '../../src/pages/incidences/IncidenceList'
import { render } from './render'
import { incidenceStream, resourceData } from './resources'

import type { Incidence, IncidenceScope, Page, Severity } from '../../src/model'

vi.mock('../../src/hooks/useResource', () => ({ useResource: vi.fn() }))
vi.mock('../../src/hooks/useIncidences', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/hooks/useIncidences')>(),
    useIncidences: vi.fn(),
}))
vi.mock('../../src/api/client', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/client')>(),
    loadIncidencePage: vi.fn(),
}))

const stream = vi.mocked(useIncidences)

function incidence(n: number, severity: Severity, minutesAgo = 30): Incidence {
    return {
        id: `00000000-0000-4000-8000-${String(n).padStart(12, '0')}`,
        affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['101'] },
        occurrence: { timestamp: new Date(Date.now() - minutesAgo * 60_000).toISOString(), duration: 'PT2H' },
        description: { name: `Aviso ${n}`, summary: 'Resumen' },
        classification: { severity, cause: 'OTHER' },
    }
}

const low = incidence(1, 'LOW')
const moderate = incidence(2, 'MODERATE')
const critical = incidence(3, 'CRITICAL')

beforeEach(() => {
    vi.mocked(useResource).mockImplementation(((key: string) => ({
        data: resourceData(key, undefined),
        error: '',
        loading: false,
        reload: vi.fn(),
    })) as typeof useResource)
})

afterEach(() => {
    cleanup()
    logout('')
    vi.resetAllMocks()
})

const names = () => screen.getAllByRole('link', { name: /^Aviso/ }).map(link => link.textContent)

describe('incidence list while it loads', () => {
    it('shows at once the title, the buttons and the filters, and a skeleton of rows', () => {
        stream.mockReturnValue(incidenceStream({ loading: true }))

        render(<IncidenceList />)

        expect(screen.getByRole('heading', { name: 'Incidencias' })).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Actualizar' })).toBeInTheDocument()
        expect(screen.getByText('Filtros')).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Incidencias vigentes' })).toBeInTheDocument()
        expect(screen.getByText('Cargando incidencias…')).toBeInTheDocument()
        expect(screen.queryByRole('table')).not.toBeInTheDocument()
    })

    it('shows what has arrived, says that the rest is on its way and counts what was downloaded', () => {
        stream.mockReturnValue(incidenceStream({ rows: [low, moderate], total: 40, loadingMore: true }))

        render(<IncidenceList />)

        expect(screen.getByText('2 vigentes (cargando)')).toBeInTheDocument()
        expect(screen.getByText('Cargando el resto de incidencias… (2 hasta ahora)')).toBeInTheDocument()
        expect(names()).toEqual(['Aviso 2', 'Aviso 1'])
    })

    it('while pages keep arriving it does not say that there are no incidences: it shows a skeleton', () => {
        stream.mockReturnValue(incidenceStream({ rows: [], total: 300, loadingMore: true }))

        render(<IncidenceList />)

        expect(screen.getByText('Buscando incidencias…')).toBeInTheDocument()
        expect(screen.queryByText('No hay incidencias para esta consulta')).not.toBeInTheDocument()
        expect(screen.getByText('0 vigentes (cargando)')).toBeInTheDocument()
    })

    it('when it ends and there is nothing, it does say that there are no incidences', () => {
        stream.mockReturnValue(incidenceStream({ rows: [], total: 0 }))

        render(<IncidenceList />)

        expect(screen.getByText('No hay incidencias para esta consulta')).toBeInTheDocument()
        expect(screen.queryByText('Buscando incidencias…')).not.toBeInTheDocument()
    })

    it('when it ends, removes the loading notice', () => {
        stream.mockReturnValue(incidenceStream({ rows: [low], total: 1 }))

        render(<IncidenceList />)

        expect(screen.getByText('1 vigente')).toBeInTheDocument()
        expect(screen.queryByText(/Cargando el resto/)).not.toBeInTheDocument()
    })

    it('if the first page fails, offers to load again', async () => {
        const events = userEvent.setup()
        const value = incidenceStream({ error: 'Sin conexión' })

        stream.mockReturnValue(value)
        render(<IncidenceList />)

        expect(screen.getByText('Sin conexión')).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(value.reload).toHaveBeenCalledOnce()
    })

    it('if a later page fails, keeps what was downloaded and lets it go on', async () => {
        const events = userEvent.setup()
        const value = incidenceStream({ rows: [low], total: 9, partialError: 'Se cortó la descarga' })

        stream.mockReturnValue(value)
        render(<IncidenceList />)

        expect(screen.getByText('Se cortó la descarga')).toBeInTheDocument()
        expect(names()).toEqual(['Aviso 1'])

        await events.click(screen.getByRole('button', { name: 'Seguir cargando' }))

        expect(value.resume).toHaveBeenCalledOnce()
    })

    it('refreshing starts the download again', async () => {
        const events = userEvent.setup()
        const value = incidenceStream({ rows: [low] })

        stream.mockReturnValue(value)
        render(<IncidenceList />)
        await events.click(screen.getByRole('button', { name: 'Actualizar' }))

        expect(value.reload).toHaveBeenCalledOnce()
    })
})

describe('how old the data on screen is', () => {
    it('says the time and the age of what is seen', () => {
        stream.mockReturnValue(incidenceStream({ rows: [low], updatedAt: new Date(Date.now() - 3 * 60_000) }))

        render(<IncidenceList />)

        expect(screen.getByText(/^Datos de las \d\d:\d\d \(hace 3 min\)$/)).toBeInTheDocument()
    })

    it('says nothing about age while nothing has arrived', () => {
        stream.mockReturnValue(incidenceStream({ loading: true }))

        render(<IncidenceList />)

        expect(screen.queryByText(/^Datos de las/)).not.toBeInTheDocument()
    })

    it('when a refresh fails it keeps the list, tells the time and allows retrying', async () => {
        const events = userEvent.setup()
        const value = incidenceStream({ rows: [low], updatedAt: new Date(Date.now() - 12 * 60_000), refreshError: 'sin red' })

        stream.mockReturnValue(value)
        render(<IncidenceList />)

        expect(screen.getByRole('link', { name: 'Aviso 1' })).toBeInTheDocument()
        expect(screen.getByRole('alert')).toHaveTextContent(/No se pudo actualizar\. Lo que ves es de las \d\d:\d\d \(hace 12 min\)\./)

        await events.click(screen.getByRole('button', { name: 'Reintentar' }))

        expect(value.reload).toHaveBeenCalledOnce()
    })
})

describe('the order while pages arrive', () => {
    it('if nothing was touched, the new data is sorted again by severity', () => {
        stream.mockReturnValue(incidenceStream({ rows: [low, moderate], total: 3, loadingMore: true }))

        const { rerender } = render(<IncidenceList />)

        expect(names()).toEqual(['Aviso 2', 'Aviso 1'])

        stream.mockReturnValue(incidenceStream({ rows: [low, moderate, critical], total: 3 }))
        rerender(<IncidenceList />)

        expect(names()).toEqual(['Aviso 3', 'Aviso 2', 'Aviso 1'])
    })

    it('after touching a filter, what is already seen keeps its place and the new data goes behind', async () => {
        const events = userEvent.setup()

        stream.mockReturnValue(incidenceStream({ rows: [low, moderate], total: 3, loadingMore: true }))

        const { rerender } = render(<IncidenceList />)

        await events.click(screen.getByText('Filtros'))
        await events.type(screen.getByRole('searchbox', { name: 'Buscar' }), 'Aviso')

        expect(names()).toEqual(['Aviso 2', 'Aviso 1'])

        stream.mockReturnValue(incidenceStream({ rows: [low, moderate, critical], total: 3 }))
        rerender(<IncidenceList />)

        expect(names()).toEqual(['Aviso 2', 'Aviso 1', 'Aviso 3'])
    })

    it('opening a row counts as having read: what arrives later does not move it', async () => {
        const events = userEvent.setup()

        stream.mockReturnValue(incidenceStream({ rows: [low, moderate], total: 3, loadingMore: true }))

        const { rerender } = render(<IncidenceList />)

        await events.click(screen.getByRole('link', { name: 'Aviso 1' }))

        stream.mockReturnValue(incidenceStream({ rows: [low, moderate, critical], total: 3 }))
        rerender(<IncidenceList />)

        expect(names()).toEqual(['Aviso 2', 'Aviso 1', 'Aviso 3'])
    })

    it('on changing view or page, what is seen is also kept', async () => {
        const events = userEvent.setup()
        const many = Array.from({ length: 11 }, (_, index) => incidence(index + 10, 'LOW', index + 1))

        stream.mockReturnValue(incidenceStream({ rows: many, total: 12, loadingMore: true }))

        const { rerender } = render(<IncidenceList />)

        await events.click(screen.getByRole('button', { name: 'Siguiente' }))

        stream.mockReturnValue(incidenceStream({ rows: [...many, critical], total: 12 }))
        rerender(<IncidenceList />)

        // The critical one would be the first if it were sorted again; instead it stays at the end.
        expect(screen.getByText('Página 2 de 2')).toBeInTheDocument()
        expect(within(screen.getByRole('table')).getByRole('link', { name: 'Aviso 3' })).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Ver el historial' }))

        expect(screen.getByRole('heading', { name: 'Historial de incidencias' })).toBeInTheDocument()
    })

    it('refreshing lets what arrives be sorted again', async () => {
        const events = userEvent.setup()

        stream.mockReturnValue(incidenceStream({ rows: [low, moderate], total: 3, loadingMore: true }))

        const { rerender } = render(<IncidenceList />)

        await events.click(screen.getByRole('link', { name: 'Aviso 1' }))
        await events.click(screen.getByRole('button', { name: 'Actualizar' }))

        stream.mockReturnValue(incidenceStream({ rows: [low, moderate, critical], total: 3 }))
        rerender(<IncidenceList />)

        expect(names()).toEqual(['Aviso 3', 'Aviso 2', 'Aviso 1'])
    })
})

describe('paged download of the incidences', () => {
    const real = async () => (await vi.importActual<typeof import('../../src/hooks/useIncidences')>('../../src/hooks/useIncidences')).useIncidences

    function page(content: Incidence[], totalElements: number, number = 0): Page<Incidence> {
        return { content, page: number, size: 2, totalElements }
    }

    const ALL = {}

    afterEach(() => clearMapCache())

    it('asks the server for its scope and, when it changes, forgets what it had and asks again', async () => {
        const useReal = await real()
        const map = { provider: 'renfe', mapExternalId: '10' }
        let second: (value: Page<Incidence>) => void = () => undefined

        vi.mocked(loadIncidencePage)
            .mockResolvedValueOnce(page([low, moderate], 2))
            .mockReturnValueOnce(new Promise(resolve => { second = resolve }))

        const { result, rerender } = renderHook(({ scope }) => useReal(scope), { initialProps: { scope: { current: true } as IncidenceScope } })

        await waitFor(() => expect(result.current.rows).toHaveLength(2))

        rerender({ scope: map })

        expect(result.current).toMatchObject({ loading: true, rows: [], refreshing: false })

        await act(async () => second(page([critical], 1)))

        expect(result.current).toMatchObject({ loading: false, rows: [critical], total: 1 })
        expect(vi.mocked(loadIncidencePage).mock.calls.map(call => [call[0], call[2]])).toEqual([[0, { current: true }], [0, map]])
    })

    it('does not ask again if the scope is the same, although it is another object', async () => {
        const useReal = await real()

        vi.mocked(loadIncidencePage).mockResolvedValue(page([low], 1))

        const { result, rerender } = renderHook(() => useReal({ current: true }))

        await waitFor(() => expect(result.current.rows).toHaveLength(1))
        rerender()

        expect(loadIncidencePage).toHaveBeenCalledOnce()
    })

    it('shows the first page as soon as it arrives and goes on with the others until complete', async () => {
        const useReal = await real()
        let second: (value: Page<Incidence>) => void = () => undefined

        vi.mocked(loadIncidencePage)
            .mockResolvedValueOnce(page([low, moderate], 3))
            .mockReturnValueOnce(new Promise(resolve => { second = resolve }))

        const { result } = renderHook(() => useReal(ALL))

        expect(result.current.loading).toBe(true)

        await waitFor(() => expect(result.current.rows).toHaveLength(2))
        expect(result.current).toMatchObject({ loading: false, loadingMore: true, total: 3, error: '', partialError: '' })

        await act(async () => second(page([critical], 3, 1)))

        await waitFor(() => expect(result.current.loadingMore).toBe(false))
        expect(result.current.rows).toHaveLength(3)
        expect(loadIncidencePage).toHaveBeenNthCalledWith(1, 0, expect.any(AbortSignal), ALL)
        expect(loadIncidencePage).toHaveBeenNthCalledWith(2, 1, expect.any(AbortSignal), ALL)
    })

    it('if the first page fails, there is nothing to show and the error is complete', async () => {
        const useReal = await real()

        vi.mocked(loadIncidencePage).mockRejectedValue(new Error('sin conexión'))

        const { result } = renderHook(() => useReal(ALL))

        await waitFor(() => expect(result.current.error).toBe('sin conexión'))
        expect(result.current).toMatchObject({ loading: false, loadingMore: false, partialError: '', rows: [] })
    })

    it('if a later page fails, keeps what was downloaded and resumes from there', async () => {
        const useReal = await real()

        vi.mocked(loadIncidencePage)
            .mockResolvedValueOnce(page([low, moderate], 3))
            .mockRejectedValueOnce(new Error('se cortó'))
            .mockResolvedValueOnce(page([critical], 3, 1))

        const { result } = renderHook(() => useReal(ALL))

        await waitFor(() => expect(result.current.partialError).toBe('se cortó'))
        expect(result.current).toMatchObject({ error: '', loadingMore: false })
        expect(result.current.rows).toHaveLength(2)

        act(() => result.current.resume())

        await waitFor(() => expect(result.current.rows).toHaveLength(3))
        expect(result.current.partialError).toBe('')
        expect(loadIncidencePage).toHaveBeenCalledTimes(3)
        expect(vi.mocked(loadIncidencePage).mock.calls[2][0]).toBe(1)
    })

    it('notes when the first page arrived, and does not change it when the others arrive', async () => {
        const useReal = await real()
        let second: (value: Page<Incidence>) => void = () => undefined

        vi.mocked(loadIncidencePage)
            .mockResolvedValueOnce(page([low, moderate], 3))
            .mockReturnValueOnce(new Promise(resolve => { second = resolve }))

        const { result } = renderHook(() => useReal(ALL))

        expect(result.current.updatedAt).toBeUndefined()

        await waitFor(() => expect(result.current.updatedAt).toBeInstanceOf(Date))
        const first = result.current.updatedAt

        await act(async () => second(page([critical], 3, 1)))

        await waitFor(() => expect(result.current.rows).toHaveLength(3))
        expect(result.current.updatedAt).toBe(first)
    })

    it('on refreshing, the previous data is still seen until the first new page arrives', async () => {
        const useReal = await real()
        let fresh: (value: Page<Incidence>) => void = () => undefined

        vi.mocked(loadIncidencePage)
            .mockResolvedValueOnce(page([low], 1))
            .mockReturnValueOnce(new Promise(resolve => { fresh = resolve }))

        const { result } = renderHook(() => useReal(ALL))
        await waitFor(() => expect(result.current.rows).toEqual([low]))

        act(() => result.current.reload())

        await waitFor(() => expect(result.current.refreshing).toBe(true))
        expect(result.current).toMatchObject({ loading: false, error: '', refreshError: '' })
        expect(result.current.rows).toEqual([low])

        await act(async () => fresh(page([moderate, critical], 2)))

        await waitFor(() => expect(result.current.rows).toEqual([moderate, critical]))
        expect(result.current.refreshing).toBe(false)
    })

    it('if the refresh fails it keeps the previous data and says so, and retrying requests it again', async () => {
        const useReal = await real()

        vi.mocked(loadIncidencePage)
            .mockResolvedValueOnce(page([low], 1))
            .mockRejectedValueOnce(new Error('sin red'))
            .mockResolvedValueOnce(page([moderate], 1))

        const { result } = renderHook(() => useReal(ALL))
        await waitFor(() => expect(result.current.rows).toEqual([low]))

        act(() => result.current.reload())

        await waitFor(() => expect(result.current.refreshError).toBe('sin red'))
        expect(result.current).toMatchObject({ loading: false, error: '', refreshing: false })
        expect(result.current.rows).toEqual([low])

        act(() => result.current.reload())

        await waitFor(() => expect(result.current.rows).toEqual([moderate]))
        expect(result.current.refreshError).toBe('')
    })

    it('if refreshed again before the new data arrives, the first data is still seen', async () => {
        const useReal = await real()

        vi.mocked(loadIncidencePage)
            .mockResolvedValueOnce(page([low], 1))
            .mockReturnValue(new Promise(() => undefined))

        const { result } = renderHook(() => useReal(ALL))
        await waitFor(() => expect(result.current.rows).toEqual([low]))

        act(() => result.current.reload())
        act(() => result.current.reload())

        expect(result.current.rows).toEqual([low])
        expect(result.current.refreshing).toBe(true)
    })

    it('reloading starts again from the first page', async () => {
        const useReal = await real()

        vi.mocked(loadIncidencePage).mockResolvedValue(page([low], 1))

        const { result } = renderHook(() => useReal(ALL))

        await waitFor(() => expect(result.current.rows).toHaveLength(1))

        act(() => result.current.reload())

        await waitFor(() => expect(loadIncidencePage).toHaveBeenCalledTimes(2))
        expect(vi.mocked(loadIncidencePage).mock.calls[1][0]).toBe(0)
        await waitFor(() => expect(result.current.rows).toHaveLength(1))
    })

    it('what arrives or fails after unmount updates nothing', async () => {
        const useReal = await real()
        let resolve: (value: Page<Incidence>) => void = () => undefined
        let reject: (reason: Error) => void = () => undefined

        vi.mocked(loadIncidencePage)
            .mockReturnValueOnce(new Promise(done => { resolve = done }))
            .mockReturnValueOnce(new Promise((_done, fail) => { reject = fail }))

        const first = renderHook(() => useReal(ALL))

        first.unmount()
        await act(async () => resolve(page([low], 1)))

        const second = renderHook(() => useReal(ALL))

        second.unmount()
        await act(async () => reject(new Error('tarde')))

        expect(first.result.current.rows).toEqual([])
        expect(second.result.current).toMatchObject({ rows: [], error: '', loading: true })
    })

    it('on unmount it cancels what was left to request', async () => {
        const useReal = await real()
        let signal: AbortSignal | undefined

        vi.mocked(loadIncidencePage).mockImplementation((_page, abort) => {
            signal = abort

            return new Promise(() => undefined)
        })

        const { unmount } = renderHook(() => useReal(ALL))

        await waitFor(() => expect(signal).toBeDefined())
        unmount()

        expect(signal?.aborted).toBe(true)
    })
})

function Address() {
    const { search } = useLocation()

    return <output aria-label="Dirección">{search}</output>
}

describe('what the list asks to the server', () => {
    it('is the current ones; the history asks for all of them, and the map for its own', async () => {
        const events = userEvent.setup()

        stream.mockReturnValue(incidenceStream({ rows: [low], total: 1 }))
        render(<IncidenceList />, { route: '/incidencias?proveedor=emt-madrid&mapa=madrid' })

        expect(stream).toHaveBeenLastCalledWith({ provider: 'emt-madrid', mapExternalId: 'madrid', current: true })

        await events.click(screen.getByRole('button', { name: 'Ver el historial' }))
        expect(stream).toHaveBeenLastCalledWith({ provider: 'emt-madrid', mapExternalId: 'madrid' })

        await events.click(screen.getByRole('button', { name: 'Limpiar filtros' }))
        expect(stream).toHaveBeenLastCalledWith({})
    })

    it('arrives sorted when something else is asked, although someone has already touched the list', async () => {
        const events = userEvent.setup()

        stream.mockReturnValue(incidenceStream({ rows: [low], total: 1 }))
        const { rerender } = render(<IncidenceList />)

        await events.click(screen.getByRole('link', { name: 'Aviso 1' }))
        await events.click(screen.getByRole('button', { name: 'Ver el historial' }))

        const older = incidence(8, 'LOW', 90)
        const newer = incidence(9, 'LOW', 5)

        stream.mockReturnValue(incidenceStream({ rows: [older], total: 2, loadingMore: true }))
        rerender(<IncidenceList />)
        stream.mockReturnValue(incidenceStream({ rows: [older, newer], total: 2 }))
        rerender(<IncidenceList />)

        expect(names()).toEqual(['Aviso 9', 'Aviso 8'])
    })
})

describe('the list keeps in the address what is seen', () => {
    it('opens with the filters, the view and the page of the address', () => {
        const many = Array.from({ length: 12 }, (_, index) => incidence(index + 10, 'LOW', index + 1))

        stream.mockReturnValue(incidenceStream({ rows: [...many, critical], total: 13 }))

        render(<IncidenceList />, { route: '/incidencias?vista=historial&gravedad=LOW&pagina=2' })

        expect(screen.getByRole('heading', { name: 'Historial de incidencias' })).toBeInTheDocument()
        expect(screen.getByLabelText('Gravedad')).toHaveValue('LOW')
        // With filters set, the panel arrives open and says how many there are.
        expect(screen.getByText('Filtros', { selector: 'summary *', exact: false }).closest('details')).toHaveAttribute('open')
        expect(screen.getByText('· 1 activo')).toBeInTheDocument()
        expect(screen.getByText('Página 2 de 2')).toBeInTheDocument()
        expect(names()).toHaveLength(2)
    })

    it('filtering, changing view and page write the address; clearing leaves it as at the start', async () => {
        const events = userEvent.setup()
        const many = Array.from({ length: 11 }, (_, index) => incidence(index + 10, 'LOW', index + 1))

        stream.mockReturnValue(incidenceStream({ rows: many, total: 11 }))
        render(<><IncidenceList /><Address /></>, { route: '/incidencias' })
        const address = screen.getByRole('status', { name: 'Dirección' })

        await events.click(screen.getByRole('button', { name: 'Siguiente' }))
        expect(address).toHaveTextContent('?pagina=2')

        await events.selectOptions(screen.getByLabelText('Gravedad'), 'LOW')
        // A new filter goes back to the first page.
        expect(address).toHaveTextContent('?gravedad=LOW')

        expect(screen.getByText('· 1 activo')).toBeInTheDocument()
        await events.selectOptions(screen.getByLabelText('Causa'), 'OTHER')
        expect(screen.getByText('· 2 activos')).toBeInTheDocument()
        await events.selectOptions(screen.getByLabelText('Causa'), '')

        await events.click(screen.getByRole('button', { name: 'Ver el historial' }))
        expect(address).toHaveTextContent('?gravedad=LOW&vista=historial')

        await events.click(screen.getByRole('button', { name: 'Limpiar filtros' }))
        expect(address).toHaveTextContent('?vista=historial')
    })
})
