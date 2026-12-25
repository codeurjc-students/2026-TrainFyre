// @vitest-environment jsdom
import { act, cleanup, renderHook, screen, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { clearMapCache, getMap, getMapBySource, loadFirstSummaries } from '../../src/api'
import { loadMap, loadMapBySource, loadMapSummaryPage } from '../../src/api/client'
import { LinePicker } from '../../src/components/LinePicker'
import { useLineLabels, useMap, useMapSummaries, useNetworksOf } from '../../src/hooks/useMapCatalog'
import { SubscriptionsSection } from '../../src/pages/account/SubscriptionsSection'
import { render } from './render'

import type { NetworkLine, TransportMap, TransportMapSummary, UserDetails } from '../../src/model'

vi.mock('../../src/api/client', async importOriginal => ({
    ...await importOriginal<typeof import('../../src/api/client')>(),
    loadMap: vi.fn(),
    loadMapBySource: vi.fn(),
    loadMapSummaryPage: vi.fn(),
}))

function line(id: number, externalId: string): NetworkLine {
    return { id, externalId, shortName: `L${id}`, longName: `Línea ${id}: Norte - Sur`, type: 'METRO', color: '004B8D', textColor: 'FFFFFF' }
}

function summary(id: string, externalId = id): TransportMapSummary {
    return { id, provider: 'seed', externalId, name: `Mapa ${id}`, timezone: 'Europe/Madrid', country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z' }
}

function full(id: string, lines: NetworkLine[] = [], externalId = id): TransportMap {
    return { ...summary(id, externalId), lines }
}

const slice = (content: TransportMapSummary[], hasNext: boolean, page = 0) => ({ content, page, hasNext })

afterEach(() => {
    cleanup()
    clearMapCache()
    vi.resetAllMocks()
})

describe('list of maps of the search', () => {
    it('shows the first page at once and grows when the others arrive', async () => {
        let second: (value: ReturnType<typeof slice>) => void = () => undefined

        vi.mocked(loadMapSummaryPage)
            .mockResolvedValueOnce(slice([summary('a')], true))
            .mockReturnValueOnce(new Promise(resolve => { second = resolve }))

        const { result } = renderHook(() => useMapSummaries())

        expect(result.current.loading).toBe(true)
        await waitFor(() => expect(result.current.data?.map(map => map.id)).toEqual(['a']))
        expect(result.current.loadingMore).toBe(true)

        await act(async () => second(slice([summary('b')], false, 1)))

        await waitFor(() => expect(result.current.data?.map(map => map.id)).toEqual(['a', 'b']))
        expect(result.current.loadingMore).toBe(false)
    })

    it('when requested again it does not repeat the requests', async () => {
        vi.mocked(loadMapSummaryPage).mockResolvedValue(slice([summary('a')], false))

        const first = renderHook(() => useMapSummaries())

        await waitFor(() => expect(first.result.current.data).toHaveLength(1))
        first.unmount()

        const second = renderHook(() => useMapSummaries())

        await waitFor(() => expect(second.result.current.data).toHaveLength(1))
        expect(loadMapSummaryPage).toHaveBeenCalledOnce()
    })

    it('shows the error if the first page fails', async () => {
        vi.mocked(loadMapSummaryPage).mockRejectedValue(new Error('sin conexión'))

        const { result } = renderHook(() => useMapSummaries())

        await waitFor(() => expect(result.current.error).toBe('sin conexión'))
        expect(result.current.loadingMore).toBe(false)
    })
})

describe('complete map', () => {
    it('requests it once even if two screens use it and requests nothing without a chosen map', async () => {
        vi.mocked(loadMap).mockResolvedValue(full('a', [line(1, '101')]))

        const one = renderHook(() => useMap('a'))
        const two = renderHook(() => useMap('a'))

        await waitFor(() => expect(one.result.current.data?.id).toBe('a'))
        await waitFor(() => expect(two.result.current.data?.id).toBe('a'))
        expect(loadMap).toHaveBeenCalledOnce()
        expect(loadMap).toHaveBeenCalledWith('a', expect.any(AbortSignal))

        vi.mocked(loadMap).mockClear()

        const none = renderHook(() => useMap(undefined))

        await waitFor(() => expect(none.result.current.loading).toBe(false))
        expect(none.result.current.data).toBeUndefined()
        expect(loadMap).not.toHaveBeenCalled()
    })
})

describe('maps of the incidences', () => {
    const network = (mapExternalId: string) => ({ provider: 'seed', mapExternalId, lineExternalIds: ['101'] })

    it('requests only the distinct maps that appear, by their source, and leaves out the ones that do not exist', async () => {
        vi.mocked(loadMapBySource).mockImplementation(async (_provider, externalId) => {
            if (externalId === 'missing') throw new Error('No se ha encontrado el recurso.')

            return full(`id-${externalId}`, [], externalId)
        })

        const { result } = renderHook(() => useNetworksOf([network('1'), network('1'), network('2'), network('missing')]))

        await waitFor(() => expect(result.current.data?.map(map => map.externalId)).toEqual(['1', '2']))
        expect(loadMapBySource).toHaveBeenCalledTimes(3)
        expect(loadMap).not.toHaveBeenCalled()
    })

    it('requests nothing without incidences', async () => {
        const { result } = renderHook(() => useNetworksOf([]))

        await waitFor(() => expect(result.current.data).toEqual([]))
        expect(loadMapBySource).not.toHaveBeenCalled()
    })
})

describe('lines by their identifier', () => {
    it('returns the line as soon as its map reaches the cache', async () => {
        vi.mocked(loadMapSummaryPage).mockResolvedValue(slice([summary('a'), summary('b')], false))
        vi.mocked(loadMap).mockImplementation(async id => full(id, id === 'b' ? [line(7, '107')] : [line(1, '101')]))

        const { result } = renderHook(() => useLineLabels([7]))

        expect(result.current(7)).toBeUndefined()
        await waitFor(() => expect(result.current(7)?.shortName).toBe('L7'))
        expect(result.current(1)?.shortName).toBe('L1')
    })
})

describe('line labels on the screens', () => {
    it('the line picker labels with #id and changes it for the name once resolved', async () => {
        let finish: (map: TransportMap) => void = () => undefined

        vi.mocked(loadMapSummaryPage).mockResolvedValue(slice([summary('a')], false))
        vi.mocked(loadMap).mockReturnValue(new Promise(resolve => { finish = resolve }))

        render(<LinePicker selected={[7]} />)

        expect(await screen.findByText('#7')).toBeInTheDocument()
        await act(async () => finish(full('a', [line(7, '107')])))
        await waitFor(() => expect(screen.getByText('L7')).toBeInTheDocument())
        expect(screen.queryByText('#7')).not.toBeInTheDocument()
    })

    it('the line picker does not scan maps if there are no chosen lines', async () => {
        vi.mocked(loadMapSummaryPage).mockResolvedValue(slice([summary('a')], false))

        render(<LinePicker selected={[]} />)

        await waitFor(() => expect(screen.getByText('Todavía no has elegido ninguna línea.')).toBeInTheDocument())
        expect(loadMap).not.toHaveBeenCalled()
    })

    it('the subscriptions show "Línea N" and then the code of the line once resolved', async () => {
        vi.mocked(loadMapSummaryPage).mockResolvedValue(slice([summary('a')], false))
        vi.mocked(loadMap).mockResolvedValue(full('a', [line(7, '107')]))

        const user: UserDetails = {
            email: 'pablo@trainfyre.test',
            roles: ['USER'],
            alertSubscriptions: [{
                lines: [7],
                startTime: '07:00',
                endTime: '09:00',
                zone: 'Europe/Madrid',
                daysOfTheWeek: ['MONDAY'],
                expiration: '2099-12-03T10:00:00Z',
            }],
        }

        render(<SubscriptionsSection id="00000000-0000-4000-8000-000000000001" user={user} onChanged={vi.fn()} />)

        expect(screen.getByText('Línea 7')).toBeInTheDocument()
        await waitFor(() => expect(screen.getAllByText('L7').length).toBeGreaterThan(0))
        expect(screen.queryByText('Línea 7')).not.toBeInTheDocument()
    })
})

describe('warm cache: without a loading state', () => {
    it('a map already in memory is delivered in the first render', async () => {
        vi.mocked(loadMap).mockResolvedValue(full('a', [line(1, '101')]))
        await getMap('a')
        vi.mocked(loadMap).mockClear()

        const { result } = renderHook(() => useMap('a'))

        expect(result.current.loading).toBe(false)
        expect(result.current.data?.id).toBe('a')

        await waitFor(() => expect(result.current.data?.id).toBe('a'))
        expect(loadMap).not.toHaveBeenCalled()
    })

    it('the list of maps already downloaded is delivered instantly', async () => {
        vi.mocked(loadMapSummaryPage).mockResolvedValue(slice([summary('a')], false))
        await loadFirstSummaries()

        const { result } = renderHook(() => useMapSummaries())

        expect(result.current.loading).toBe(false)
        expect(result.current.data?.map(map => map.id)).toEqual(['a'])
        expect(result.current.loadingMore).toBe(false)
    })

    it('the maps of incidences already known give their names in the first render', async () => {
        vi.mocked(loadMapBySource).mockResolvedValue(full('a', [], 'ext-a'))
        await getMapBySource('seed', 'ext-a')
        vi.mocked(loadMapBySource).mockClear()

        const { result } = renderHook(() => useNetworksOf([{ provider: 'seed', mapExternalId: 'ext-a', lineExternalIds: [] }]))

        expect(result.current.loading).toBe(false)
        expect(result.current.data?.map(map => map.id)).toEqual(['a'])
        expect(loadMapBySource).not.toHaveBeenCalled()
    })

    it('if one of the maps is missing, it keeps loading without hiding the ones already known', async () => {
        vi.mocked(loadMapBySource).mockResolvedValue(full('a', [], 'ext-a'))
        await getMapBySource('seed', 'ext-a')
        vi.mocked(loadMapBySource).mockImplementation(async (_provider, externalId) => full(`id-${externalId}`, [], externalId))

        const { result } = renderHook(() => useNetworksOf([
            { provider: 'seed', mapExternalId: 'ext-a', lineExternalIds: [] },
            { provider: 'seed', mapExternalId: 'ext-b', lineExternalIds: [] },
        ]))

        expect(result.current.loading).toBe(true)
        expect(result.current.data?.map(map => map.externalId)).toEqual(['ext-a'])
        await waitFor(() => expect(result.current.data).toHaveLength(2))
    })
})
