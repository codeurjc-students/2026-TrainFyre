import { useState } from 'react'

import { clearMapCache } from '../../api'
import { Freshness } from '../../components/Freshness'
import { Heading } from '../../components/Heading'
import { Notice } from '../../components/Notice'
import { Retry } from '../../components/Retry'
import { Button, ButtonLink } from '../../components/ui/Button'
import { useIsAdmin } from '../../hooks/useAuth'
import { useAutoRefresh } from '../../hooks/useAutoRefresh'
import { useIncidences } from '../../hooks/useIncidences'
import { useIncidenceView } from '../../hooks/useIncidenceView'
import { useMap, useMapSummaries, useNetworksOf } from '../../hooks/useMapCatalog'
import shared from '../../styles/shared.module.css'
import {
    byRecent,
    bySeverityThenRecent,
    describeFilter,
    emptyFilters,
    filterIncidences,
    mergeOrder,
    scopeOf,
} from '../../model'
import { IncidenceFilters } from './IncidenceFilters'
import { IncidenceTable, IncidenceTableSkeleton } from './IncidenceTable'

import type { Filters, Incidence, IncidenceScope, IncidenceView, TransportMap } from '../../model'

const PAGE_LENGTH = 10

function sameScope(a: IncidenceScope, b: IncidenceScope): boolean {
    return JSON.stringify(a) === JSON.stringify(b)
}

function networksOf(rows: readonly Incidence[]) {
    return rows.map(row => row.affectedNetwork)
}

interface Ordered {
    readonly query: string
    readonly ids: string[]
}

/**
 * The incidences on screen, sorted. While more pages arrive, the order is recalculated; but if someone has already
 * touched filters, view or page, what is seen keeps its place and the new ones go behind.
 */
function useOrderedIncidences(rows: readonly Incidence[], { filters, onlyActive }: IncidenceView, maps: TransportMap[] | undefined, interacted: boolean) {
    const [shown, setShown] = useState<Ordered>({ query: '', ids: [] })
    const candidates = filterIncidences([...rows], filters, maps)
    const query = JSON.stringify([filters, onlyActive])
    const sameQuery = shown.query === query
    const ordered = mergeOrder(
        sameQuery ? shown.ids : [],
        candidates,
        onlyActive ? bySeverityThenRecent : byRecent,
        interacted && sameQuery,
    )
    const ids = ordered.map(item => item.id)

    if (!sameQuery || ids.length !== shown.ids.length || ids.some((id, index) => id !== shown.ids[index])) {
        setShown({ query, ids })
    }

    return ordered
}

export function IncidenceList() {
    const admin = useIsAdmin()
    const { view, show, type, settle } = useIncidenceView()
    const { filters, page, onlyActive } = view
    const stream = useIncidences(scopeOf(view))
    // When someone has already touched filters, view or page, what arrives later does not move what they see.
    const [interacted, setInteracted] = useState(false)

    // The history does not change by itself, and it is the longest list.
    useAutoRefresh(stream.updatedAt, () => {
        // Whoever has gone down the list is reading it.
        if (globalThis.scrollY > 0) setInteracted(true)
        stream.reload()
    }, onlyActive)

    // To search by the code of a line, the maps of every incidence are needed.
    const searched = useNetworksOf(filters.text ? networksOf(stream.rows) : [])
    const filtered = useOrderedIncidences(stream.rows, view, searched.data, interacted)

    const lastPage = Math.max(0, Math.ceil(filtered.length / PAGE_LENGTH) - 1)
    const currentPage = Math.min(page, lastPage)
    const visible = filtered.slice(0, (currentPage + 1) * PAGE_LENGTH)
    // Without a search, only the maps of the incidences on screen are requested, not the whole catalogue.
    const onScreen = useNetworksOf(filters.text ? [] : networksOf(visible))
    const network = filters.text ? searched : onScreen
    const summaries = useMapSummaries()
    const filterMap = useMap(summaries.data?.find(map => map.provider === filters.provider && map.externalId === filters.map)?.id)
    const title = onlyActive ? 'Incidencias vigentes' : 'Historial de incidencias'

    function update(changes: Parameters<typeof show>[0]) {
        const next = show(changes)

        // What is asked to the server from the start arrives sorted: nobody is reading it yet.
        setInteracted(sameScope(scopeOf(next), scopeOf(view)))
    }

    function change<K extends keyof Filters>(key: K, value: Filters[K]) {
        if (key === 'text') {
            type(value as string)
            setInteracted(true)
        } else {
            update(current => ({ filters: { ...current.filters, [key]: value } }))
        }
    }

    function results() {
        if (stream.loading) return <IncidenceTableSkeleton title={title} />

        if (stream.error) return <Retry error={stream.error} retry={stream.reload} />

        return (
            <>
                {stream.partialError && (
                    <>
                        <Notice error>{stream.partialError}</Notice>
                        <Button onClick={stream.resume}>Seguir cargando</Button>
                    </>
                )}

                <IncidenceTable
                    rows={visible}
                    maps={network.data}
                    total={stream.total}
                    title={title}
                    filterNote={describeFilter(filters, filterMap.data ? [filterMap.data] : [])}
                    filteredCount={filtered.length}
                    onMore={() => update(() => ({ page: currentPage + 1 }))}
                    searching={searched.loading}
                    loadingMore={stream.loadingMore}
                    loaded={stream.rows.length}
                    onOpen={() => { settle(); setInteracted(true) }}
                    current={onlyActive}
                />
            </>
        )
    }

    return (
        <div className={shared.stack}>
            <Heading
                title="Incidencias"
                actions={
                    <>
                        {/* The main action goes first: on phones it is the one seen without looking for it. */}
                        {admin && (
                            <ButtonLink variant="primary" to="/incidencias/nueva">Nueva incidencia</ButtonLink>
                        )}
                        <Button onClick={() => update(current => ({ onlyActive: !current.onlyActive }))}>
                            {onlyActive ? 'Ver el historial' : 'Ver solo las vigentes'}
                        </Button>
                        <Button onClick={() => { clearMapCache(); setInteracted(false); stream.reload() }}>Actualizar</Button>
                    </>
                }
            >
                {onlyActive ? 'Lo que está pasando ahora en la red.' : 'Todas las incidencias publicadas.'}
            </Heading>

            {stream.updatedAt && (
                <Freshness updatedAt={stream.updatedAt} refreshing={stream.refreshing} failed={stream.refreshError} retry={stream.reload} />
            )}

            <IncidenceFilters filters={filters} onChange={change} onClear={() => update(() => ({ filters: { ...emptyFilters } }))} />

            {filters.from && filters.to && filters.from > filters.to && (
                <Notice error>La fecha inicial es posterior a la final.</Notice>
            )}

            {results()}
        </div>
    )
}
