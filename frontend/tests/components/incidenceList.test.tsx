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

import type { Incidence, Page, Severity } from '../../src/model'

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

describe('listado de incidencias mientras carga', () => {
    it('muestra enseguida el título, los botones y los filtros, y un esqueleto de filas', () => {
        stream.mockReturnValue(incidenceStream({ loading: true }))

        render(<IncidenceList />)

        expect(screen.getByRole('heading', { name: 'Incidencias' })).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Actualizar' })).toBeInTheDocument()
        expect(screen.getByText('Filtros')).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Incidencias vigentes' })).toBeInTheDocument()
        expect(screen.getByText('Cargando incidencias…')).toBeInTheDocument()
        expect(screen.queryByRole('table')).not.toBeInTheDocument()
    })

    it('muestra lo que ha llegado, dice que el resto sigue en camino y cuenta lo descargado', () => {
        stream.mockReturnValue(incidenceStream({ rows: [low, moderate], total: 40, loadingMore: true }))

        render(<IncidenceList />)

        expect(screen.getByText('2 vigentes (cargando)')).toBeInTheDocument()
        expect(screen.getByText('Cargando el resto de incidencias… (2 hasta ahora)')).toBeInTheDocument()
        expect(names()).toEqual(['Aviso 2', 'Aviso 1'])
    })

    it('mientras siguen llegando páginas no dice que no hay incidencias: muestra un esqueleto', () => {
        stream.mockReturnValue(incidenceStream({ rows: [incidence(9, 'LOW', 600)], total: 300, loadingMore: true }))

        render(<IncidenceList />)

        expect(screen.getByText('Buscando incidencias…')).toBeInTheDocument()
        expect(screen.queryByText('No hay incidencias para esta consulta')).not.toBeInTheDocument()
        expect(screen.getByText('0 vigentes (cargando)')).toBeInTheDocument()
    })

    it('cuando termina y no hay nada, sí dice que no hay incidencias', () => {
        stream.mockReturnValue(incidenceStream({ rows: [incidence(9, 'LOW', 600)], total: 1 }))

        render(<IncidenceList />)

        expect(screen.getByText('No hay incidencias para esta consulta')).toBeInTheDocument()
        expect(screen.queryByText('Buscando incidencias…')).not.toBeInTheDocument()
    })

    it('cuando termina, quita el aviso de carga', () => {
        stream.mockReturnValue(incidenceStream({ rows: [low], total: 1 }))

        render(<IncidenceList />)

        expect(screen.getByText('1 vigente')).toBeInTheDocument()
        expect(screen.queryByText(/Cargando el resto/)).not.toBeInTheDocument()
    })

    it('si falla la primera página, ofrece volver a cargar', async () => {
        const events = userEvent.setup()
        const value = incidenceStream({ error: 'Sin conexión' })

        stream.mockReturnValue(value)
        render(<IncidenceList />)

        expect(screen.getByText('Sin conexión')).toBeInTheDocument()

        await events.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(value.reload).toHaveBeenCalledOnce()
    })

    it('si falla una página posterior, conserva lo descargado y permite seguir', async () => {
        const events = userEvent.setup()
        const value = incidenceStream({ rows: [low], total: 9, partialError: 'Se cortó la descarga' })

        stream.mockReturnValue(value)
        render(<IncidenceList />)

        expect(screen.getByText('Se cortó la descarga')).toBeInTheDocument()
        expect(names()).toEqual(['Aviso 1'])

        await events.click(screen.getByRole('button', { name: 'Seguir cargando' }))

        expect(value.resume).toHaveBeenCalledOnce()
    })

    it('actualizar vuelve a empezar la descarga', async () => {
        const events = userEvent.setup()
        const value = incidenceStream({ rows: [low] })

        stream.mockReturnValue(value)
        render(<IncidenceList />)
        await events.click(screen.getByRole('button', { name: 'Actualizar' }))

        expect(value.reload).toHaveBeenCalledOnce()
    })
})

describe('de cuándo son los datos que se ven', () => {
    it('dice la hora y la antigüedad de lo que se ve', () => {
        stream.mockReturnValue(incidenceStream({ rows: [low], updatedAt: new Date(Date.now() - 3 * 60_000) }))

        render(<IncidenceList />)

        expect(screen.getByText(/^Datos de las \d\d:\d\d \(hace 3 min\)$/)).toBeInTheDocument()
    })

    it('no dice nada de antigüedad mientras no ha llegado nada', () => {
        stream.mockReturnValue(incidenceStream({ loading: true }))

        render(<IncidenceList />)

        expect(screen.queryByText(/^Datos de las/)).not.toBeInTheDocument()
    })

    it('al fallar una actualización conserva el listado, avisa con la hora y deja reintentar', async () => {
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

describe('el orden mientras llegan páginas', () => {
    it('sin haber tocado nada, lo nuevo se reordena por gravedad', () => {
        stream.mockReturnValue(incidenceStream({ rows: [low, moderate], total: 3, loadingMore: true }))

        const { rerender } = render(<IncidenceList />)

        expect(names()).toEqual(['Aviso 2', 'Aviso 1'])

        stream.mockReturnValue(incidenceStream({ rows: [low, moderate, critical], total: 3 }))
        rerender(<IncidenceList />)

        expect(names()).toEqual(['Aviso 3', 'Aviso 2', 'Aviso 1'])
    })

    it('después de tocar un filtro, lo que ya se ve conserva su sitio y lo nuevo va detrás', async () => {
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

    it('abrir una fila cuenta como haber leído: lo que llega después no la mueve', async () => {
        const events = userEvent.setup()

        stream.mockReturnValue(incidenceStream({ rows: [low, moderate], total: 3, loadingMore: true }))

        const { rerender } = render(<IncidenceList />)

        await events.click(screen.getByRole('link', { name: 'Aviso 1' }))

        stream.mockReturnValue(incidenceStream({ rows: [low, moderate, critical], total: 3 }))
        rerender(<IncidenceList />)

        expect(names()).toEqual(['Aviso 2', 'Aviso 1', 'Aviso 3'])
    })

    it('al cambiar de vista o de página también se conserva lo que se ve', async () => {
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

    it('actualizar permite volver a ordenar con lo que llegue', async () => {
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

describe('descarga por páginas de las incidencias', () => {
    const real = async () => (await vi.importActual<typeof import('../../src/hooks/useIncidences')>('../../src/hooks/useIncidences')).useIncidences

    function page(content: Incidence[], totalElements: number, number = 0): Page<Incidence> {
        return { content, page: number, size: 2, totalElements }
    }

    afterEach(() => clearMapCache())

    it('muestra la primera página en cuanto llega y sigue con las demás hasta completar', async () => {
        const useReal = await real()
        let second: (value: Page<Incidence>) => void = () => undefined

        vi.mocked(loadIncidencePage)
            .mockResolvedValueOnce(page([low, moderate], 3))
            .mockReturnValueOnce(new Promise(resolve => { second = resolve }))

        const { result } = renderHook(() => useReal())

        expect(result.current.loading).toBe(true)

        await waitFor(() => expect(result.current.rows).toHaveLength(2))
        expect(result.current).toMatchObject({ loading: false, loadingMore: true, total: 3, error: '', partialError: '' })

        await act(async () => second(page([critical], 3, 1)))

        await waitFor(() => expect(result.current.loadingMore).toBe(false))
        expect(result.current.rows).toHaveLength(3)
        expect(loadIncidencePage).toHaveBeenNthCalledWith(1, 0, expect.any(AbortSignal))
        expect(loadIncidencePage).toHaveBeenNthCalledWith(2, 1, expect.any(AbortSignal))
    })

    it('si falla la primera página, no hay nada que mostrar y el error es completo', async () => {
        const useReal = await real()

        vi.mocked(loadIncidencePage).mockRejectedValue(new Error('sin conexión'))

        const { result } = renderHook(() => useReal())

        await waitFor(() => expect(result.current.error).toBe('sin conexión'))
        expect(result.current).toMatchObject({ loading: false, loadingMore: false, partialError: '', rows: [] })
    })

    it('si falla una página posterior, conserva lo descargado y al reanudar sigue desde ahí', async () => {
        const useReal = await real()

        vi.mocked(loadIncidencePage)
            .mockResolvedValueOnce(page([low, moderate], 3))
            .mockRejectedValueOnce(new Error('se cortó'))
            .mockResolvedValueOnce(page([critical], 3, 1))

        const { result } = renderHook(() => useReal())

        await waitFor(() => expect(result.current.partialError).toBe('se cortó'))
        expect(result.current).toMatchObject({ error: '', loadingMore: false })
        expect(result.current.rows).toHaveLength(2)

        act(() => result.current.resume())

        await waitFor(() => expect(result.current.rows).toHaveLength(3))
        expect(result.current.partialError).toBe('')
        expect(loadIncidencePage).toHaveBeenCalledTimes(3)
        expect(vi.mocked(loadIncidencePage).mock.calls[2][0]).toBe(1)
    })

    it('apunta cuándo llegó la primera página, y no lo cambia al llegar las demás', async () => {
        const useReal = await real()
        let second: (value: Page<Incidence>) => void = () => undefined

        vi.mocked(loadIncidencePage)
            .mockResolvedValueOnce(page([low, moderate], 3))
            .mockReturnValueOnce(new Promise(resolve => { second = resolve }))

        const { result } = renderHook(() => useReal())

        expect(result.current.updatedAt).toBeUndefined()

        await waitFor(() => expect(result.current.updatedAt).toBeInstanceOf(Date))
        const first = result.current.updatedAt

        await act(async () => second(page([critical], 3, 1)))

        await waitFor(() => expect(result.current.rows).toHaveLength(3))
        expect(result.current.updatedAt).toBe(first)
    })

    it('al actualizar sigue viéndose lo anterior hasta que llega la primera página nueva', async () => {
        const useReal = await real()
        let fresh: (value: Page<Incidence>) => void = () => undefined

        vi.mocked(loadIncidencePage)
            .mockResolvedValueOnce(page([low], 1))
            .mockReturnValueOnce(new Promise(resolve => { fresh = resolve }))

        const { result } = renderHook(() => useReal())
        await waitFor(() => expect(result.current.rows).toEqual([low]))

        act(() => result.current.reload())

        await waitFor(() => expect(result.current.refreshing).toBe(true))
        expect(result.current).toMatchObject({ loading: false, error: '', refreshError: '' })
        expect(result.current.rows).toEqual([low])

        await act(async () => fresh(page([moderate, critical], 2)))

        await waitFor(() => expect(result.current.rows).toEqual([moderate, critical]))
        expect(result.current.refreshing).toBe(false)
    })

    it('si la actualización falla conserva lo anterior y lo dice, y reintentar lo vuelve a pedir', async () => {
        const useReal = await real()

        vi.mocked(loadIncidencePage)
            .mockResolvedValueOnce(page([low], 1))
            .mockRejectedValueOnce(new Error('sin red'))
            .mockResolvedValueOnce(page([moderate], 1))

        const { result } = renderHook(() => useReal())
        await waitFor(() => expect(result.current.rows).toEqual([low]))

        act(() => result.current.reload())

        await waitFor(() => expect(result.current.refreshError).toBe('sin red'))
        expect(result.current).toMatchObject({ loading: false, error: '', refreshing: false })
        expect(result.current.rows).toEqual([low])

        act(() => result.current.reload())

        await waitFor(() => expect(result.current.rows).toEqual([moderate]))
        expect(result.current.refreshError).toBe('')
    })

    it('si se actualiza otra vez antes de que llegue lo nuevo, sigue viéndose lo primero', async () => {
        const useReal = await real()

        vi.mocked(loadIncidencePage)
            .mockResolvedValueOnce(page([low], 1))
            .mockReturnValue(new Promise(() => undefined))

        const { result } = renderHook(() => useReal())
        await waitFor(() => expect(result.current.rows).toEqual([low]))

        act(() => result.current.reload())
        act(() => result.current.reload())

        expect(result.current.rows).toEqual([low])
        expect(result.current.refreshing).toBe(true)
    })

    it('recargar vuelve a empezar desde la primera página', async () => {
        const useReal = await real()

        vi.mocked(loadIncidencePage).mockResolvedValue(page([low], 1))

        const { result } = renderHook(() => useReal())

        await waitFor(() => expect(result.current.rows).toHaveLength(1))

        act(() => result.current.reload())

        await waitFor(() => expect(loadIncidencePage).toHaveBeenCalledTimes(2))
        expect(vi.mocked(loadIncidencePage).mock.calls[1][0]).toBe(0)
        await waitFor(() => expect(result.current.rows).toHaveLength(1))
    })

    it('lo que llega o falla después de desmontar no actualiza nada', async () => {
        const useReal = await real()
        let resolve: (value: Page<Incidence>) => void = () => undefined
        let reject: (reason: Error) => void = () => undefined

        vi.mocked(loadIncidencePage)
            .mockReturnValueOnce(new Promise(done => { resolve = done }))
            .mockReturnValueOnce(new Promise((_done, fail) => { reject = fail }))

        const first = renderHook(() => useReal())

        first.unmount()
        await act(async () => resolve(page([low], 1)))

        const second = renderHook(() => useReal())

        second.unmount()
        await act(async () => reject(new Error('tarde')))

        expect(first.result.current.rows).toEqual([])
        expect(second.result.current).toMatchObject({ rows: [], error: '', loading: true })
    })

    it('al desmontar cancela lo que quedaba por pedir', async () => {
        const useReal = await real()
        let signal: AbortSignal | undefined

        vi.mocked(loadIncidencePage).mockImplementation((_page, abort) => {
            signal = abort

            return new Promise(() => undefined)
        })

        const { unmount } = renderHook(() => useReal())

        await waitFor(() => expect(signal).toBeDefined())
        unmount()

        expect(signal?.aborted).toBe(true)
    })
})

function Address() {
    const { search } = useLocation()

    return <output aria-label="Dirección">{search}</output>
}

describe('el listado guarda en la dirección lo que se ve', () => {
    it('abre con los filtros, la vista y la página que trae la dirección', () => {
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

    it('filtrar, cambiar de vista y de página escribe la dirección; limpiar la deja como al principio', async () => {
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
