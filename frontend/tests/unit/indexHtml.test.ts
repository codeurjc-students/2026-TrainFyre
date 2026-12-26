import { readFileSync } from 'node:fs'

import { describe, expect, it } from 'vitest'

const html = readFileSync('index.html', 'utf8')
const [before, page, after] = html.split(/<!-- \/?page -->/)

describe('index.html', () => {
    it('has a single place, between two marks, where the server writes what depends on the page', () => {
        expect(html.split(/<!-- \/?page -->/)).toHaveLength(3)
        expect(page).toContain('<title>')
        expect(page).toContain('name="description"')
        expect(before + after).not.toMatch(/<title>|og:title|og:description|og:url|property="og:image"|canonical/)
    })

    it('says what the image of the preview is, with its real size and no address of its own', () => {
        expect(after).toContain('<meta property="og:image:width" content="1200" />')
        expect(after).toContain('<meta property="og:image:height" content="630" />')
        expect(after).toContain('og:image:alt')
    })

    it('has an icon for the tab and a message for whoever has no JavaScript', () => {
        expect(html).toContain('<link rel="icon" type="image/svg+xml" href="/favicon.svg" />')
        expect(html).toMatch(/<noscript>.*JavaScript.*<\/noscript>/s)
    })
})
