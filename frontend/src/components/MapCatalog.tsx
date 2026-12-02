import { Notice } from './Notice'
import { FieldSkeleton, Loading } from './ui/Skeleton'
import { Button } from './ui/Button'

import type { ReactNode } from 'react'

import type { TransportMapSummary } from '../model'

interface MapCatalogProps {
    readonly catalog: {
        readonly data?: TransportMapSummary[]
        readonly error: string
        readonly loading: boolean
        readonly reload: () => void
        /** Siguen llegando páginas del listado en segundo plano. */
        readonly loadingMore?: boolean
    }
    readonly children: (maps: TransportMapSummary[], loadingMore: boolean) => ReactNode
    /** Qué ofrecer si el catálogo no carga; por defecto, un botón para reintentar. */
    readonly fallback?: ReactNode
}

/** Resuelve la carga del listado de mapas para quien lo necesite: cargando, error o resultado. */
export function MapCatalog({ catalog, children, fallback }: MapCatalogProps) {
    if (catalog.loading) return <Loading label="Cargando los mapas…"><FieldSkeleton /></Loading>

    if (catalog.error) {
        return (
            <>
                <Notice error>{catalog.error}</Notice>
                {fallback ?? <Button onClick={catalog.reload}>Reintentar</Button>}
            </>
        )
    }

    return <>{children(catalog.data ?? [], Boolean(catalog.loadingMore))}</>
}
