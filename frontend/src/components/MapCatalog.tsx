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
        /** Pages of the list keep arriving in the background. */
        readonly loadingMore?: boolean
    }
    readonly children: (maps: TransportMapSummary[], loadingMore: boolean) => ReactNode
    /** What to offer if the catalogue does not load; by default, a button to retry. */
    readonly fallback?: ReactNode
}

/** Handles the loading of the list of maps for whoever needs it: loading, error or result. */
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
