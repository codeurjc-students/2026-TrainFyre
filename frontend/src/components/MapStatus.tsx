import { Notice } from './Notice'
import { Loading, PlatesSkeleton } from './ui/Skeleton'
import { Button } from './ui/Button'

interface MapStatusProps {
    /** Mapa cuyas líneas se están cargando; sin mapa no hay nada que indicar. */
    readonly mapId: string | undefined
    readonly resource: { readonly loading: boolean, readonly error: string, readonly reload: () => void }
}

/** Avisa de que se están cargando las líneas de un mapa, o de que no se pudieron cargar. */
export function MapStatus({ mapId, resource }: MapStatusProps) {
    if (!mapId) return null

    if (resource.error) {
        return (
            <>
                <Notice error>{resource.error}</Notice>
                <Button onClick={resource.reload}>Reintentar</Button>
            </>
        )
    }

    return resource.loading ? <Loading label="Cargando las líneas…"><PlatesSkeleton /></Loading> : null
}
