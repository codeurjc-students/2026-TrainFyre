// @vitest-environment jsdom
import { afterEach, describe, expect, it, vi } from 'vitest'

import { blobToDataUrl, rememberMap, rememberedMap } from '../../src/lib/browser'

afterEach(() => {
    vi.unstubAllGlobals()
})

describe('blobToDataUrl', () => {
    it('converts a Blob to a data URI keeping the type', async () => {
        const blob = new Blob(['hola'], { type: 'image/png' })

        await expect(blobToDataUrl(blob)).resolves.toBe('data:image/png;base64,aG9sYQ==')
    })

    it('rejects if the reader does not return text', async () => {
        class BinaryReader {
            result = new ArrayBuffer(1)
            error = null
            onload: (() => void) | null = null
            onerror: (() => void) | null = null

            readAsDataURL() {
                this.onload?.()
            }
        }

        vi.stubGlobal('FileReader', BinaryReader)

        await expect(blobToDataUrl(new Blob(['x']))).rejects.toThrow('No se pudo leer la imagen.')
    })

    it.each([
        ['the original error of the reader', new DOMException('lectura fallida'), 'lectura fallida'],
        ['a generic error if there is no detail', null, 'No se pudo leer la imagen.'],
    ])('rejects with %s', async (_name, error, message) => {
        class FailingReader {
            error = error
            onerror: (() => void) | null = null

            readAsDataURL() {
                this.onerror?.()
            }
        }

        vi.stubGlobal('FileReader', FailingReader)

        await expect(blobToDataUrl(new Blob(['x']))).rejects.toThrow(message)
    })
})

describe('remembered map', () => {
    it('stores and recovers the last chosen map', () => {
        localStorage.clear()

        expect(rememberedMap()).toBeUndefined()

        rememberMap('abc')

        expect(rememberedMap()).toBe('abc')
    })

    it('works without storage: it remembers nothing and does not fail', () => {
        vi.stubGlobal('localStorage', {
            getItem: () => { throw new Error('bloqueado') },
            setItem: () => { throw new Error('bloqueado') },
        })

        expect(rememberedMap()).toBeUndefined()
        expect(() => rememberMap('abc')).not.toThrow()
    })
})
