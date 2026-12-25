import { useLayoutEffect, useRef, useState } from 'react'
import { useSearchParams } from 'react-router'

import { clearMapCache } from '../../api'
import { Freshness } from '../../components/Freshness'
import { Heading } from '../../components/Heading'
import { Notice } from '../../components/Notice'
import { Retry } from '../../components/Retry'
import { Button, ButtonLink } from '../../components/ui/Button'
import { useIsAdmin } from '../../hooks/useAuth'
import { useIncidences } from '../../hooks/useIncidences'
import { useMap, useMapSummaries, useNetworksOf } from '../../hooks/useMapCatalog'
import shared from '../../styles/shared.module.css'
import {
    byRecent,
    bySeverityThenRecent,
    describeFilter,
    emptyFilters,
    filterIncidences,
    mergeOrder,
    readIncidenceView,
    scopeOf,
    writeIncidenceView,
} from '../../model'
import { IncidenceFilters } from './IncidenceFilters'
import { IncidenceTable, IncidenceTableSkeleton } from './IncidenceTable'

import type { Filters, Incidence, IncidenceScope, IncidenceView } from '../../model'

const PAGE_LENGTH = 10

function sameScope(a: IncidenceScope, b: IncidenceScope): boolean {
    return JSON.stringify(a) === JSON.stringify(b)
}

interface Ordered {
    readonly query: string
    readonly ids: string[]
}

/**
 * The incidences on screen, sorted. While more pages arrive, the order is recalculated; but if someone has already
 * touched filters, view or page, what is seen keeps its place and the new ones go behind.
 */
function useOrderedIncidences(rows: readonly Incidence[], filters: Filters, onlyActive: boolean, interacted: boolean) {
    const [shown, setShown] = useState<Ordered>({ query: '', ids: [] })
    const candidates = filterIncidences([...rows], filters)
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
    // Filters, page and view live in the address: on coming back from an incidence, the list is as it was.
    const [params, setParams] = useSearchParams()
    const view = readIncidenceView(params)
    const { filters, page, onlyActive } = view
    const stream = useIncidences(scopeOf(view))
    // When someone has already touched filters, view or page, what arrives later does not move what they see.
    const [interacted, setInteracted] = useState(false)
    const filtered = useOrderedIncidences(stream.rows, filters, onlyActive, interacted)

    const lastPage = Math.max(0, Math.ceil(filtered.length / PAGE_LENGTH) - 1)
    const currentPage = Math.min(page, lastPage)
    const visible = filtered.slice(currentPage * PAGE_LENGTH, (currentPage + 1) * PAGE_LENGTH)
    // Only the maps of the incidences on screen are requested, not the whole catalogue.
    const network = useNetworksOf(visible.map(row => row.affectedNetwork))
    const summaries = useMapSummaries()
    const filterMap = useMap(summaries.data?.find(map => map.provider === filters.provider && map.externalId === filters.map)?.id)
    const title = onlyActive ? 'Incidencias vigentes' : 'Historial de incidencias'

    // The history entry is replaced: «back» leads to the previous page, it does not undo a filter. Several changes in a
    // row (choosing a map empties the lines) are chained over the last thing written, not over what was painted.
    const pending = useRef<IncidenceView>(undefined)

    useLayoutEffect(() => {
        pending.current = undefined
    }, [params])

    function show(changes: (current: IncidenceView) => Partial<IncidenceView>) {
        const current = pending.current ?? view
        const next = { ...current, page: 0, ...changes(current) }

        pending.current = next
        setParams(writeIncidenceView(next), { replace: true })
        // What is asked to the server from the start arrives sorted: nobody is reading it yet.
        setInteracted(sameScope(scopeOf(next), scopeOf(view)))
    }

    function change<K extends keyof Filters>(key: K, value: Filters[K]) {
        show(current => ({ filters: { ...current.filters, [key]: value } }))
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
                    page={currentPage}
                    lastPage={lastPage}
                    onPageChange={next => show(() => ({ page: next }))}
                    loadingMore={stream.loadingMore}
                    loaded={stream.rows.length}
                    onOpen={() => setInteracted(true)}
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
                        <Button onClick={() => show(current => ({ onlyActive: !current.onlyActive }))}>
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

            <IncidenceFilters filters={filters} onChange={change} onClear={() => show(() => ({ filters: { ...emptyFilters } }))} />

            {filters.from && filters.to && filters.from > filters.to && (
                <Notice error>La fecha inicial es posterior a la final.</Notice>
            )}

            {results()}
        </div>
    )
}
