import { Link } from 'react-router'

import { Badge, SeverityBadge } from '../../components/ui/Badge'
import { Button } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { Loading, TableRowsSkeleton } from '../../components/ui/Skeleton'
import shared from '../../styles/shared.module.css'
import { causeLabels, describeNetwork, displayDate, durationLabel, linesLabel } from '../../model'
import styles from './Incidences.module.css'

import type { Incidence, TransportMap } from '../../model'

interface IncidenceTableProps {
    readonly rows: Incidence[]
    readonly total: number
    readonly title: string
    /** Which network filters the list, so that an empty result does not look like a failure. */
    readonly filterNote?: string
    readonly filteredCount: number
    readonly page: number
    readonly lastPage: number
    readonly onPageChange: (page: number) => void
    /** Pages of the list keep arriving: the counter and a note say it. */
    readonly loadingMore?: boolean
    /** How many incidences have been downloaded so far. */
    readonly loaded?: number
    /** Called when a row is opened: whoever looks at the list is already reading. */
    readonly onOpen?: () => void
    /** Catalogue to show names; without it the identifiers are shown. */
    readonly maps?: TransportMap[]
    /** Only the current ones are seen: the counter says «3 vigentes», not «3 de 282», which would look like 3 of the 282 current ones. */
    readonly current?: boolean
}

/** What the counter of the header counts: how many current ones, or how many incidences out of all there are. */
function countLabel(current: boolean, filteredCount: number, total: number, loadingMore: boolean): string {
    const currentNoun = filteredCount === 1 ? 'vigente' : 'vigentes'
    const text = current ? `${filteredCount} ${currentNoun}` : `${filteredCount} de ${total} incidencias`

    return loadingMore ? `${text} (cargando)` : text
}

export function IncidenceTable({
    rows,
    total,
    title,
    filterNote,
    filteredCount,
    page,
    lastPage,
    onPageChange,
    loadingMore = false,
    loaded = 0,
    onOpen,
    maps = [],
    current = false,
}: IncidenceTableProps) {
    return (
        <Card flush>
            <div className={`${shared.split} ${styles.heading}`}>
                <h2>{title}</h2>
                <Badge>{countLabel(current, filteredCount, total, loadingMore)}</Badge>
            </div>

            {filterNote && <p className={styles.note}>Solo se muestran las incidencias de {filterNote}.</p>}

            {loadingMore && (
                <output className={styles.note}>
                    Cargando el resto de incidencias… ({loaded} hasta ahora)
                </output>
            )}

            {filteredCount === 0 && loadingMore && (
                <Loading label="Buscando incidencias…">
                    <TableRowsSkeleton />
                </Loading>
            )}

            {filteredCount === 0 && !loadingMore && (
                <div className={styles.empty}>
                    <h3>No hay incidencias para esta consulta</h3>
                    <p>Prueba otros filtros o actualiza el listado.</p>
                </div>
            )}

            {filteredCount > 0 && (
                <>
                    <div className={`${styles.scroll} arrive`}>
                        <table className={styles.table}>
                            <thead>
                                <tr>
                                    <th scope="col">Incidencia</th>
                                    <th scope="col">Red afectada</th>
                                    <th scope="col">Gravedad</th>
                                    <th scope="col">Duración / retraso</th>
                                    <th scope="col">Fecha</th>
                                </tr>
                            </thead>
                            <tbody>
                                {rows.map(row => {
                                    const network = describeNetwork(row.affectedNetwork, maps)

                                    return (
                                    <tr key={row.id}>
                                        <td data-label="Incidencia">
                                            <Link className={styles.name} to={`/incidencias/${row.id}`} onClick={onOpen}>
                                                {row.description.name}
                                            </Link>
                                            <small>{causeLabels[row.classification.cause]}</small>
                                        </td>
                                        <td data-label="Red afectada">
                                            {network.mapName}
                                            <small>{linesLabel(network.lines.map(line => line.label))}</small>
                                        </td>
                                        <td data-label="Gravedad">
                                            <SeverityBadge severity={row.classification.severity} />
                                        </td>
                                        <td data-label="Duración / retraso">{durationLabel(row.occurrence.duration)}</td>
                                        <td data-label="Fecha" className={styles.date}>{displayDate(row.occurrence.timestamp)}</td>
                                    </tr>
                                    )
                                })}
                            </tbody>
                        </table>
                    </div>

                    <nav className={styles.pagination} aria-label="Paginación">
                        <Button disabled={page === 0} onClick={() => onPageChange(page - 1)}>
                            Anterior
                        </Button>
                        <span>Página {page + 1} de {lastPage + 1}</span>
                        <Button disabled={page === lastPage} onClick={() => onPageChange(page + 1)}>
                            Siguiente
                        </Button>
                    </nav>
                </>
            )}
        </Card>
    )
}

/** The table while the first page arrives: the title is already there and the rows are a skeleton. */
export function IncidenceTableSkeleton({ title }: { readonly title: string }) {
    return (
        <Card flush>
            <div className={`${shared.split} ${styles.heading}`}>
                <h2>{title}</h2>
            </div>

            <Loading label="Cargando incidencias…">
                <TableRowsSkeleton />
            </Loading>
        </Card>
    )
}
