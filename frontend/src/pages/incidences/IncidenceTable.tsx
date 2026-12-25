import { useEffect, useRef } from 'react'
import { Link } from 'react-router'

import { Badge, SeverityBadge } from '../../components/ui/Badge'
import { Button } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { Loading, TableRowsSkeleton } from '../../components/ui/Skeleton'
import shared from '../../styles/shared.module.css'
import { causeLabels, describeNetwork, elapsedLabel, linesLabel, startLabel } from '../../model'
import styles from './Incidences.module.css'

import type { Incidence, TransportMap } from '../../model'

interface IncidenceTableProps {
    readonly rows: Incidence[]
    readonly total: number
    readonly title: string
    /** Which network filters the list, so that an empty result does not look like a failure. */
    readonly filterNote?: string
    readonly filteredCount: number
    /** Shows the next ones under the ones already seen. */
    readonly onMore: () => void
    /** The codes of the lines are arriving: not finding anything yet does not mean that there is nothing. */
    readonly searching?: boolean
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

/** The table without rows: while something else may arrive, it does not say that there is nothing. */
function NothingYet({ arriving }: { readonly arriving: boolean }) {
    if (arriving) {
        return (
            <Loading label="Buscando incidencias…">
                <TableRowsSkeleton />
            </Loading>
        )
    }

    return (
        <div className={styles.empty}>
            <h3>No hay incidencias para esta consulta</h3>
            <p>Prueba otros filtros o actualiza el listado.</p>
        </div>
    )
}

export function IncidenceTable({
    rows,
    total,
    title,
    filterNote,
    filteredCount,
    onMore,
    searching = false,
    loadingMore = false,
    loaded = 0,
    onOpen,
    maps = [],
    current = false,
}: IncidenceTableProps) {
    const body = useRef<HTMLTableSectionElement>(null)
    /** The first of the rows just asked for: the focus goes there, because the button moves down or disappears. */
    const firstNew = useRef<number>(undefined)

    useEffect(() => {
        if (firstNew.current === undefined) return

        body.current?.rows[firstNew.current]?.querySelector('a')?.focus({ preventScroll: true })
        firstNew.current = undefined
    }, [rows.length])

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

            {filteredCount === 0 && <NothingYet arriving={loadingMore || searching} />}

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
                            <tbody ref={body}>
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
                                        <td data-label="Duración / retraso">{elapsedLabel(row, network.map)}</td>
                                        <td data-label="Fecha" className={styles.date}>{startLabel(row, network.map)}</td>
                                    </tr>
                                    )
                                })}
                            </tbody>
                        </table>
                    </div>

                    {rows.length < filteredCount && (
                        <div className={styles.more}>
                            <span>Mostrando {rows.length} de {filteredCount}</span>
                            <Button onClick={() => { firstNew.current = rows.length; onMore() }}>Más resultados</Button>
                        </div>
                    )}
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
