import { Link } from 'react-router'

import { Badge, SeverityBadge } from '../../components/ui/Badge'
import { Button } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import shared from '../../styles/shared.module.css'
import { causeLabels, describeNetwork, displayDate, durationLabel } from '../../model'
import styles from './Incidences.module.css'

import type { Incidence, TransportMap } from '../../model'

interface IncidenceTableProps {
    readonly rows: Incidence[]
    readonly total: number
    readonly title: string
    /** Qué red filtra el listado, para que un resultado vacío no parezca un fallo. */
    readonly filterNote?: string
    readonly filteredCount: number
    readonly page: number
    readonly lastPage: number
    readonly onPageChange: (page: number) => void
    /** Catálogo para mostrar nombres; sin él se muestran los identificadores. */
    readonly maps?: TransportMap[]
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
    maps = [],
}: IncidenceTableProps) {
    return (
        <Card flush>
            <div className={`${shared.split} ${styles.heading}`}>
                <h2>{title}</h2>
                <Badge>{filteredCount} de {total} incidencias</Badge>
            </div>

            {filterNote && <p className={styles.note}>Solo se muestran las incidencias de {filterNote}.</p>}

            {filteredCount === 0 ? (
                <div className={styles.empty}>
                    <h3>No hay incidencias para esta consulta</h3>
                    <p>Prueba otros filtros o actualiza el listado.</p>
                </div>
            ) : (
                <>
                    <div className={styles.scroll}>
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
                                            <Link className={styles.name} to={`/incidencias/${row.id}`}>
                                                {row.description.name}
                                            </Link>
                                            <small>{causeLabels[row.classification.cause]}</small>
                                        </td>
                                        <td data-label="Red afectada">
                                            {network.mapName}
                                            <small>Líneas {network.lines.map(line => line.label).join(', ')}</small>
                                        </td>
                                        <td data-label="Gravedad">
                                            <SeverityBadge severity={row.classification.severity} />
                                        </td>
                                        <td data-label="Duración / retraso">{durationLabel(row.occurrence.duration)}</td>
                                        <td data-label="Fecha">{displayDate(row.occurrence.timestamp)}</td>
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
