export const LOCAL_ZONE = Intl.DateTimeFormat().resolvedOptions().timeZone

const UNREADABLE_IMAGE = 'No se pudo leer la imagen.'

/** Lee un `Blob` como data URI (`data:<tipo>;base64,...`). */
export function blobToDataUrl(blob: Blob): Promise<string> {
    return new Promise((resolve, reject) => {
        const reader = new FileReader()

        reader.onload = () => {
            const { result } = reader

            if (typeof result === 'string') resolve(result)
            else reject(new Error(UNREADABLE_IMAGE))
        }
        reader.onerror = () => reject(reader.error ?? new Error(UNREADABLE_IMAGE))
        reader.readAsDataURL(blob)
    })
}

const MAP_KEY = 'trainfyre.map'

/** Último mapa que eligió el usuario en Inicio, si el navegador deja guardarlo. */
export function rememberedMap(): string | undefined {
    try {
        return localStorage.getItem(MAP_KEY) ?? undefined
    } catch {
        return undefined
    }
}

export function rememberMap(id: string): void {
    try {
        localStorage.setItem(MAP_KEY, id)
    } catch {
        // Es solo una comodidad: sin almacenamiento, se vuelve al primer mapa.
    }
}
