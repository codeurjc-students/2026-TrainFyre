import { readFileSync } from 'node:fs'

import { describe, expect, it } from 'vitest'

const tokens = readFileSync(new URL('../../src/styles/tokens.css', import.meta.url), 'utf8')

const linear = (channel: number) => (channel <= 0.04045 ? channel / 12.92 : ((channel + 0.055) / 1.055) ** 2.4)

/** Croma y tono OKLCH de un color hexadecimal de seis cifras. */
function oklch(hex: string): { chroma: number, hue: number } {
    const [r, g, b] = [1, 3, 5].map(index => linear(Number.parseInt(hex.slice(index, index + 2), 16) / 255))
    const l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
    const m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
    const s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
    const a = 1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s
    const bb = 0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s
    const hue = (Math.atan2(bb, a) * 180) / Math.PI

    return { chroma: Math.hypot(a, bb), hue: hue < 0 ? hue + 360 : hue }
}

/** Los colores de marca e interfaz; la severidad, la llama y los errores tienen su propio color a propósito. */
const OWN_HUE = /--(sev-(low|moderate|high|critical)|flame|warning|error)/

const interfaceColors = [...tokens.matchAll(/(--[a-z0-9-]+):\s*(#[0-9a-fA-F]{6})\b/g)]
    .filter(([, name]) => !OWN_HUE.test(name))
    .map(([, name, hex]) => ({ name, hex, ...oklch(hex) }))
    // Los grises casi puros no tienen un tono que se note.
    .filter(color => color.chroma >= 0.012)

describe('paleta', () => {
    it('hay azules que comprobar', () => {
        expect(interfaceColors.length).toBeGreaterThan(10)
    })

    it.each(interfaceColors)('$name ($hex) es de la misma familia de azul que el resto (tono OKLCH 240–256°)', ({ hue }) => {
        expect(hue).toBeGreaterThanOrEqual(240)
        expect(hue).toBeLessThanOrEqual(256)
    })
})
