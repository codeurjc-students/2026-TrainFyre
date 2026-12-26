import { useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router'

import { Heading } from '../../components/Heading'
import { MapSearch } from '../../components/MapSearch'
import { MoreRows } from '../../components/MoreRows'
import { Notice } from '../../components/Notice'
import { Retry } from '../../components/Retry'
import { Badge } from '../../components/ui/Badge'
import { ButtonLink } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { Loading, TableRowsSkeleton } from '../../components/ui/Skeleton'
import { useMapSummaries } from '../../hooks/useMapCatalog'
import shared from '../../styles/shared.module.css'
import incidences from '../incidences/Incidences.module.css'
import { AdminNav } from './AdminNav'
import { countryText, useGeoOptions } from './geo'
import styles from './Admin.module.css'

const PAGE_LENGTH = 10

/** List of maps to administer: a search field to open one and the table of all of them, ten by ten. */
export function MapsAdmin() {
    const navigate = useNavigate()
    const catalog = useMapSummaries()
    const { countries } = useGeoOptions()
    const [limit, setLimit] = useState(PAGE_LENGTH)
    const list = useRef<HTMLTableSectionElement>(null)
    const maps = catalog.data ?? []
    const rows = maps.slice(0, limit)

    function body() {
        if (catalog.loading) {
            return (
                <Loading label="Cargando los mapas…">
                    <TableRowsSkeleton />
                </Loading>
            )
        }

        if (catalog.error) return <Retry error={catalog.error} retry={catalog.reload} />

        if (!maps.length) {
            return (
                <div className={incidences.empty}>
                    <h3>Todavía no hay mapas</h3>
                    <p>Crea el primero para que aparezca en la red.</p>
                    <ButtonLink variant="primary" to="/admin/mapas/nuevo">Crear el primero</ButtonLink>
                </div>
            )
        }

        return (
            <>
                <div className={incidences.scroll}>
                    <table className={incidences.table}>
                        <caption className="sr-only">Mapas de la red</caption>
                        <thead>
                            <tr>
                                <th scope="col">Nombre</th>
                                <th scope="col">País</th>
                                <th scope="col">Proveedor</th>
                                <th scope="col">Zona horaria</th>
                            </tr>
                        </thead>
                        <tbody ref={list}>
                            {rows.map(map => (
                                <tr key={map.id}>
                                    <td data-label="Nombre">
                                        <Link className={`${incidences.name} ${styles.mapLink}`} to={`/admin/mapas/${map.id}`}>{map.name}</Link>
                                    </td>
                                    <td data-label="País">{countryText(map.country, countries) || '—'}</td>
                                    <td data-label="Proveedor">{map.provider}<small>Id. {map.externalId}</small></td>
                                    <td data-label="Zona horaria">{map.timezone}</td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>

                {catalog.loadingMore && (
                    <output className={incidences.note}>Cargando más mapas… ({maps.length} hasta ahora)</output>
                )}

                <MoreRows body={list} shown={rows.length} total={maps.length} onMore={() => setLimit(limit + PAGE_LENGTH)} />
            </>
        )
    }

    return (
        <div className={shared.stack}>
            <AdminNav />

            <Heading
                title="Administrar mapas"
                actions={<ButtonLink variant="primary" to="/admin/mapas/nuevo">Nuevo mapa</ButtonLink>}
            >
                Abre un mapa para editar sus datos y sus líneas, o crea uno nuevo.
            </Heading>

            {catalog.data && maps.length > 0 && (
                <div className={styles.search}>
                    <MapSearch
                        label="Mapa"
                        hint="Busca un mapa por su nombre para abrirlo."
                        maps={maps}
                        loadingMore={catalog.loadingMore}
                        onSelect={choice => choice && navigate(`/admin/mapas/${choice.id}`)}
                    />
                </div>
            )}

            <Notice>Los cambios se aplican en la red en cuanto se guardan.</Notice>

            <Card flush as="section">
                <div className={`${shared.split} ${incidences.heading}`}>
                    <h2>Mapas</h2>
                    {catalog.data && <Badge>{`${maps.length} ${catalog.loadingMore ? 'hasta ahora' : 'en total'}`}</Badge>}
                </div>
                {body()}
            </Card>
        </div>
    )
}
