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
    isActive,
    mergeOrder,
    readIncidenceView,
    writeIncidenceView,
} from '../../model'
import { IncidenceFilters } from './IncidenceFilters'
import { IncidenceTable, IncidenceTableSkeleton } from './IncidenceTable'

import type { Filters, Incidence, IncidenceView } from '../../model'

const PAGE_LENGTH = 10

interface Ordered {
    readonly query: string
    readonly ids: string[]
}

/**
 * Las incidencias que se ven, ordenadas. Mientras llegan más páginas, el orden se recalcula; pero si
 * alguien ya ha tocado filtros, vista o página, lo que se ve conserva su sitio y lo nuevo va detrás.
 */
function useOrderedIncidences(rows: readonly Incidence[], filters: Filters, onlyActive: boolean, interacted: boolean) {
    const [now] = useState(() => new Date())
    const [shown, setShown] = useState<Ordered>({ query: '', ids: [] })
    const matching = filterIncidences([...rows], filters)
    const candidates = onlyActive ? matching.filter(item => isActive(item, now)) : matching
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
    const stream = useIncidences()
    // Filtros, página y vista viven en la dirección: al volver de una incidencia, la lista sigue como estaba.
    const [params, setParams] = useSearchParams()
    const view = readIncidenceView(params)
    const { filters, page, onlyActive } = view
    // Cuando alguien ya ha tocado filtros, vista o página, lo que llega después no mueve lo que ve.
    const [interacted, setInteracted] = useState(false)
    const filtered = useOrderedIncidences(stream.rows, filters, onlyActive, interacted)

    const lastPage = Math.max(0, Math.ceil(filtered.length / PAGE_LENGTH) - 1)
    const currentPage = Math.min(page, lastPage)
    const visible = filtered.slice(currentPage * PAGE_LENGTH, (currentPage + 1) * PAGE_LENGTH)
    // Solo se piden los mapas de las incidencias que se ven, no todo el catálogo.
    const network = useNetworksOf(visible.map(row => row.affectedNetwork))
    const summaries = useMapSummaries()
    const filterMap = useMap(summaries.data?.find(map => map.externalId === filters.map)?.id)
    const title = onlyActive ? 'Incidencias vigentes' : 'Historial de incidencias'

    // Se sustituye la entrada del historial: «atrás» lleva a la página anterior, no deshace un filtro.
    // Varios cambios seguidos (elegir mapa vacía las líneas) se encadenan sobre lo último escrito, no sobre lo pintado.
    const pending = useRef<IncidenceView>(undefined)

    useLayoutEffect(() => {
        pending.current = undefined
    }, [params])

    function show(changes: (current: IncidenceView) => Partial<IncidenceView>) {
        const current = pending.current ?? view
        const next = { ...current, page: 0, ...changes(current) }

        pending.current = next
        setParams(writeIncidenceView(next), { replace: true })
        setInteracted(true)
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
                        {/* La acción principal va primero: en el móvil es la que se ve sin buscarla. */}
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
