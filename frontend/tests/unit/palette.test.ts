import { readFileSync } from 'node:fs'

import { describe, expect, it } from 'vitest'

const tokens = readFileSync(new URL('../../src/styles/tokens.css', import.meta.url), 'utf8')

const linear = (channel: number) => (channel <= 0.04045 ? channel / 12.92 : ((channel + 0.055) / 1.055) ** 2.4)

/** OKLCH chroma and hue of a hexadecimal color of six digits. */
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

/** The brand and interface colors; the severity, the flame and the errors have their own color on purpose. */
const OWN_HUE = /--(sev-(low|moderate|high|critical)|flame|warning|error)/

/** Each token with its colors: one, or the light one and the dark one. */
const colors = [...tokens.matchAll(/(--[a-z0-9-]+):([^;]*);/g)]
    .flatMap(([, name, value]) => [...value.matchAll(/#[0-9a-fA-F]{6}\b/g)].map(([hex]) => ({ name, hex })))

const interfaceColors = colors
    .filter(({ name }) => !OWN_HUE.test(name))
    .map(({ name, hex }) => ({ name, hex, ...oklch(hex) }))
    // Almost pure grays have no noticeable hue.
    .filter(color => color.chroma >= 0.012)

describe('palette', () => {
    it('there are blues to check', () => {
        expect(interfaceColors.length).toBeGreaterThan(10)
    })

    it('follows the theme of the reader, and a box of another web can fix it', () => {
        expect(tokens).toMatch(/:root \{[^}]*color-scheme: light dark;/)
        expect(tokens).toMatch(/:root\[data-theme="light"\] \{ color-scheme: light; \}/)
        expect(tokens).toMatch(/:root\[data-theme="dark"\] \{ color-scheme: dark; \}/)
        expect(tokens).toContain('--surface: light-dark(#ffffff, #122230);')
    })

    it.each(interfaceColors)('$name ($hex) is of the same family of blue as the rest (OKLCH hue 240–256°)', ({ hue }) => {
        expect(hue).toBeGreaterThanOrEqual(240)
        expect(hue).toBeLessThanOrEqual(256)
    })
})
