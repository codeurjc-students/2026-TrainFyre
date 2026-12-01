import { useState } from 'react'

import { loadIncidences, loadNetwork } from '../../api'
import { Heading } from '../../components/Heading'
import { Notice } from '../../components/Notice'
import { Retry } from '../../components/Retry'
import { StatusBlock } from '../../components/StatusBlock'
import { Button, ButtonLink } from '../../components/ui/Button'
import { useIsAdmin } from '../../hooks/useAuth'
import { useResource } from '../../hooks/useResource'
import { LOCAL_ZONE } from '../../lib/browser'
import shared from '../../styles/shared.module.css'
import { emptyFilters, filterIncidences } from '../../model'
import { IncidenceFilters } from './IncidenceFilters'
import { IncidenceTable } from './IncidenceTable'

import type { Filters } from '../../model'

const PAGE_LENGTH = 10

export function IncidenceList() {
    const admin = useIsAdmin()
    const resource = useResource('incidences', loadIncidences)
    const network = useResource('network', loadNetwork)
    const [filters, setFilters] = useState<Filters>({ ...emptyFilters })
    const [page, setPage] = useState(0)

    const filtered = filterIncidences(resource.data ?? [], filters)
    const lastPage = Math.max(0, Math.ceil(filtered.length / PAGE_LENGTH) - 1)
    const currentPage = Math.min(page, lastPage)
    const visible = filtered.slice(currentPage * PAGE_LENGTH, (currentPage + 1) * PAGE_LENGTH)

    function change(key: keyof Filters, value: string) {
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
                filteredCount={filtered.length}
                page={currentPage}
                lastPage={lastPage}
                onPageChange={setPage}
            />
        )
    }

    return (
        <>
            <Heading
                title="Incidencias"
                actions={
                    <>
                        <Button onClick={resource.reload}>Actualizar</Button>
                        {admin && (
                            <ButtonLink variant="primary" to="/incidencias/nueva">Nueva incidencia</ButtonLink>
                        )}
                    </>
                }
            >
                Consulta el estado de la red. Fechas mostradas en {LOCAL_ZONE}.
            </Heading>

            <IncidenceFilters filters={filters} onChange={change} onClear={clear} />

            {filters.from && filters.to && filters.from > filters.to && (
                <Notice error>La fecha inicial es posterior a la final.</Notice>
            )}

            {results()}

            <p className={`${shared.muted} ${shared.small}`}>
                MVP: se consultan todas las páginas para aplicar filtros globales en el navegador.
                Los catálogos de mapas y líneas todavía no están disponibles.
            </p>
        </>
    )
}
