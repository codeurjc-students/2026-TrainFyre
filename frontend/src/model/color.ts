const CHANNELS = 3
const MIN_CONTRAST = 4.5
const INK = '12263A'
const WHITE = 'FFFFFF'

/** Luminancia relativa (WCAG) de un color de seis dígitos hexadecimales, sin `#`. */
function luminance(hex: string): number {
    const [red, green, blue] = Array.from({ length: CHANNELS }, (_, index) => {
        const channel = Number.parseInt(hex.slice(index * 2, index * 2 + 2), 16) / 255

        return channel <= 0.03928 ? channel / 12.92 : ((channel + 0.055) / 1.055) ** 2.4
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

/** El matiz (0 a 360), la saturación y la luminosidad (0 a 1) de un color de seis dígitos hexadecimales, sin `#`. */
function hsl(hex: string): { hue: number, saturation: number, lightness: number } {
    const [red, green, blue] = Array.from({ length: CHANNELS }, (_, index) => Number.parseInt(hex.slice(index * 2, index * 2 + 2), 16) / 255)
    const max = Math.max(red, green, blue)
    const min = Math.min(red, green, blue)
    const delta = max - min

    const lightness = (max + min) / 2

    if (delta === 0) return { hue: 0, saturation: 0, lightness }

    const saturation = delta / (1 - Math.abs(2 * lightness - 1))
    let hue: number

    if (max === red) hue = ((green - blue) / delta + 6) % 6
    else if (max === green) hue = (blue - red) / delta + 2
    else hue = (red - green) / delta + 4

    return { hue: hue * 60, saturation, lightness }
}

const RED_REACH = 25
const YELLOW_FROM = 40
const YELLOW_TO = 80
const VIVID = 0.5
const GREY = 0.12
const GREY_FROM = 0.25
const GREY_TO = 0.85

/**
 * El color de la línea se parece al rojo o al amarillo (o al lima) de la gravedad, o es un gris liso que parece una
 * placa apagada: una placa así se leería como una alerta o como algo desactivado.
 */
function looksLikeSeverity(color: string): boolean {
    const { hue, saturation, lightness } = hsl(color)
    const vivid = saturation >= VIVID && (hue <= RED_REACH || hue >= 360 - RED_REACH || (hue >= YELLOW_FROM && hue <= YELLOW_TO))

    return vivid || (saturation < GREY && lightness >= GREY_FROM && lightness <= GREY_TO)
}

/**
 * Colores de una placa de línea. Si el texto no alcanza 4,5:1 sobre el fondo que manda la API, o el color es
 * un rojo o un amarillo que se confundiría con la gravedad, se pone tinta sobre blanco; el código sigue siendo
 * legible y el rojo y el amarillo quedan para avisar. Con poco contraste, el color de la línea pasa al borde.
 */
export function plateColors(color: string, textColor: string): PlateColors {
    if (looksLikeSeverity(color)) {
        return { background: `#${WHITE}`, color: `#${INK}`, border: `#${INK}` }
    }

    if (contrastRatio(color, textColor) >= MIN_CONTRAST) {
        return { background: `#${color}`, color: `#${textColor}` }
    }

    return { background: `#${WHITE}`, color: `#${INK}`, border: `#${color}` }
}
