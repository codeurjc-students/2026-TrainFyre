const CHANNELS = 3
const MIN_CONTRAST = 4.5
const INK = '12263A'
const WHITE = 'FFFFFF'

/** Luminancia relativa (WCAG) de un color de seis dígitos hexadecimales, sin `#`. */
function luminance(hex: string): number {
    const [red, green, blue] = Array.from({ length: CHANNELS }, (_, index) => {
        const channel = Number.parseInt(hex.slice(index * 2, index * 2 + 2), 16) / 255

        return channel <= 0.039_28 ? channel / 12.92 : ((channel + 0.055) / 1.055) ** 2.4
    })

    return 0.2126 * red + 0.7152 * green + 0.0722 * blue
}

/** Relación de contraste (de 1 a 21) entre dos colores hexadecimales sin `#`. */
export function contrastRatio(a: string, b: string): number {
    const [light, dark] = [luminance(a), luminance(b)].sort((x, y) => y - x)

    return (light + 0.05) / (dark + 0.05)
}

export interface PlateColors {
    readonly background: string
    readonly color: string
    /** Solo cuando el par de la API no se lee bien: el color de la línea pasa al borde. */
    readonly border?: string
}

/**
 * Colores de una placa de línea. Si el texto no alcanza 4,5:1 sobre el fondo que manda la API,
 * se pone tinta sobre blanco y el color de la línea en el borde: el código sigue siendo legible.
 */
export function plateColors(color: string, textColor: string): PlateColors {
    if (contrastRatio(color, textColor) >= MIN_CONTRAST) {
        return { background: `#${color}`, color: `#${textColor}` }
    }

    return { background: `#${WHITE}`, color: `#${INK}`, border: `#${color}` }
}
