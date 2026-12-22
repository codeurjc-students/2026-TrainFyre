const CHANNELS = 3
const MIN_CONTRAST = 4.5
const INK = '12263A'
const WHITE = 'FFFFFF'

/** Relative luminance (WCAG) of a color of six hexadecimal digits, without `#`. */
function luminance(hex: string): number {
    const [red, green, blue] = Array.from({ length: CHANNELS }, (_, index) => {
        const channel = Number.parseInt(hex.slice(index * 2, index * 2 + 2), 16) / 255

        return channel <= 0.03928 ? channel / 12.92 : ((channel + 0.055) / 1.055) ** 2.4
    })

    return 0.2126 * red + 0.7152 * green + 0.0722 * blue
}

/** Contrast ratio (from 1 to 21) between two hexadecimal colors without `#`. */
export function contrastRatio(a: string, b: string): number {
    const [light, dark] = [luminance(a), luminance(b)].sort((x, y) => y - x)

    return (light + 0.05) / (dark + 0.05)
}

export interface PlateColors {
    readonly background: string
    readonly color: string
    /** Only when the pair of the API is hard to read: the color of the line moves to the border. */
    readonly border?: string
}

/** The hue (0 to 360), the saturation and the lightness (0 to 1) of a color of six hexadecimal digits, without `#`. */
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
 * The color of the line is close to the red or the yellow (or the lime) of the severity, or is a plain gray that looks
 * like a dimmed plate: such a plate would read as an alert or as something disabled.
 */
function looksLikeSeverity(color: string): boolean {
    const { hue, saturation, lightness } = hsl(color)
    const vivid = saturation >= VIVID && (hue <= RED_REACH || hue >= 360 - RED_REACH || (hue >= YELLOW_FROM && hue <= YELLOW_TO))

    return vivid || (saturation < GREY && lightness >= GREY_FROM && lightness <= GREY_TO)
}

/**
 * Colors of a line plate. If the text does not reach 4.5:1 over the background that the API sends, or the color is a
 * red or a yellow that would be confused with the severity, ink on white is used; the code is still readable and red
 * and yellow are left for warnings. With low contrast, the color of the line moves to the border.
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
