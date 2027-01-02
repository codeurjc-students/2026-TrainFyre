// @vitest-environment jsdom
import { renderHook, waitFor } from '@testing-library/react'
import { afterEach, expect, it, vi } from 'vitest'

import { useMapIncidences } from '../../src/hooks/useIncidences'

import type { TransportMapSummary } from '../../src/model'

afterEach(() => vi.unstubAllGlobals())

it('asks only for the current incidences of the map, because the others are not shown', async () => {
    const fetchMock = vi.fn(async () => Response.json({ content: [], page: 0, size: 2, totalElements: 0, hasNext: false }))
    vi.stubGlobal('fetch', fetchMock)
    const map = { id: 'a', provider: 'renfe', externalId: '10' } as TransportMapSummary

    renderHook(() => useMapIncidences(map))

    await waitFor(() => expect(fetchMock).toHaveBeenCalled())
    const [address] = fetchMock.mock.calls[0] as unknown as [string]
    expect(Object.fromEntries(new URL(address).searchParams)).toMatchObject({ provider: 'renfe', mapExternalId: '10', current: 'true' })
})
