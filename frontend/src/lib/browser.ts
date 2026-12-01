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
