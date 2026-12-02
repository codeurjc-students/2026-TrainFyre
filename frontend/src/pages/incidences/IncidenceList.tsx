import { useState } from 'react'

import { clearMapCache, loadIncidences } from '../../api'
import { Heading } from '../../components/Heading'
import { Notice } from '../../components/Notice'
import { Retry } from '../../components/Retry'
import { StatusBlock } from '../../components/StatusBlock'
import { Button, ButtonLink } from '../../components/ui/Button'
import { useIsAdmin } from '../../hooks/useAuth'
import { useMap, useMapSummaries, useNetworksOf } from '../../hooks/useMapCatalog'
import { useResource } from '../../hooks/useResource'
import { LOCAL_ZONE } from '../../lib/browser'
import shared from '../../styles/shared.module.css'
import { byRecent, bySeverityThenRecent, describeFilter, emptyFilters, filterIncidences, isActive } from '../../model'
import { IncidenceFilters } from './IncidenceFilters'
import { IncidenceTable } from './IncidenceTable'

import type { Filters } from '../../model'

const PAGE_LENGTH = 10

export function IncidenceList() {
    const admin = useIsAdmin()
    const resource = useResource('incidences', loadIncidences)
    const [filters, setFilters] = useState<Filters>({ ...emptyFilters })
    const [page, setPage] = useState(0)
    const [onlyActive, setOnlyActive] = useState(true)
    const [now] = useState(() => new Date())

    const matching = filterIncidences(resource.data ?? [], filters)
    const filtered = [...(onlyActive ? matching.filter(item => isActive(item, now)) : matching)]
        .sort(onlyActive ? bySeverityThenRecent : byRecent)
    const lastPage = Math.max(0, Math.ceil(filtered.length / PAGE_LENGTH) - 1)
    const currentPage = Math.min(page, lastPage)
    const visible = filtered.slice(currentPage * PAGE_LENGTH, (currentPage + 1) * PAGE_LENGTH)
    // Solo se piden los mapas de las incidencias que se ven, no todo el catálogo.
    const network = useNetworksOf(visible.map(row => row.affectedNetwork))
    const summaries = useMapSummaries()
    const filterMap = useMap(summaries.data?.find(map => map.externalId === filters.map)?.id)

    function change<K extends keyof Filters>(key: K, value: Filters[K]) {
        setFilters(previous => ({ ...previous, [key]: value }))
        setPage(0)
    }

    function clear() {
        setFilters({ ...emptyFilters })
        setPage(0)
    }

    function results() {
        if (resource.loading) {
            return <StatusBlock card>Cargando todas las páginas de incidencias…</StatusBlock>
        }

        if (resource.error) {
            return <Retry error={resource.error} retry={resource.reload} />
        }

        return (
            <IncidenceTable
                rows={visible}
                maps={network.data}
                total={resource.data?.length ?? 0}
                title={onlyActive ? 'Incidencias vigentes' : 'Historial de incidencias'}
                filterNote={describeFilter(filters, filterMap.data ? [filterMap.data] : [])}
                filteredCount={filtered.length}
                page={currentPage}
                lastPage={lastPage}
                onPageChange={setPage}
            />
        )
    }

    return (
        <div className={shared.stack}>
            <Heading
                title="Incidencias"
                actions={
                    <>
                        <Button onClick={() => { setOnlyActive(active => !active); setPage(0) }}>
                            {onlyActive ? 'Ver el historial' : 'Ver solo las vigentes'}
                        </Button>
                        <Button onClick={() => { clearMapCache(); resource.reload() }}>Actualizar</Button>
                        {admin && (
                            <ButtonLink variant="primary" to="/incidencias/nueva">Nueva incidencia</ButtonLink>
                        )}
                    </>
                }
            >
                {onlyActive ? 'Lo que está pasando ahora en la red.' : 'Todas las incidencias publicadas.'}{' '}
                Fechas mostradas en {LOCAL_ZONE}.
            </Heading>

            <IncidenceFilters filters={filters} onChange={change} onClear={clear} />

            {filters.from && filters.to && filters.from > filters.to && (
                <Notice error>La fecha inicial es posterior a la final.</Notice>
            )}

            {results()}
        </div>
    )
}
