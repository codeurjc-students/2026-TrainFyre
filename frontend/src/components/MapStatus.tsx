import { Notice } from './Notice'
import { Loading, PlatesSkeleton } from './ui/Skeleton'
import { Button } from './ui/Button'

interface MapStatusProps {
    /** Map whose lines are being loaded; without a map there is nothing to say. */
    readonly mapId: string | undefined
    readonly resource: { readonly loading: boolean, readonly error: string, readonly reload: () => void }
}

/** Says that the lines of a map are being loaded, or that they could not be loaded. */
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
