export const LOCAL_ZONE = Intl.DateTimeFormat().resolvedOptions().timeZone

const UNREADABLE_IMAGE = 'No se pudo leer la imagen.'

/** Reads a `Blob` as a data URI (`data:<type>;base64,...`). */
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

/** Last map that the user chose on the home page, if the browser lets it be stored. */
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
        // It is only a convenience: without storage, it goes back to the first map.
    }
}
