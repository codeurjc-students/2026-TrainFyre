import { describe, expect, it } from 'vitest'

import { resolveApiBaseUrl, resolvePageSize } from '../../src/api/config'

describe('API configuration', () => {
    it('accepts HTTPS and removes trailing slashes', () => {
        expect(resolveApiBaseUrl('https://api.example.com/api/v2///')).toBe('https://api.example.com/api/v2')
    })

    it('uses the default value when there is no configuration', () => {
        expect(resolveApiBaseUrl(undefined)).toBe('https://localhost:443/api/v2')
    })

    it('accepts HTTP only on the machine itself', () => {
        expect(resolveApiBaseUrl('http://localhost:8080/api/v2')).toBe('http://localhost:8080/api/v2')
        expect(() => resolveApiBaseUrl('http://api.example.com')).toThrow(/HTTPS/)
    })

    it('accepts a path of the same origin and removes trailing slashes', () => {
        expect(resolveApiBaseUrl('/api/v2')).toBe('/api/v2')
        expect(resolveApiBaseUrl('/api/v2///')).toBe('/api/v2')
    })

    it('rejects paths that point to another origin or that are not paths', () => {
        expect(() => resolveApiBaseUrl('//evil.example.com/api/v2')).toThrow(/mismo origen/)
        expect(() => resolveApiBaseUrl('/\\evil.example.com/api/v2')).toThrow(/mismo origen/)
        expect(() => resolveApiBaseUrl('/')).toThrow(/mismo origen/)
    })

    it('rejects invalid URLs, dangerous schemes and embedded credentials', () => {
        expect(() => resolveApiBaseUrl('no es una url')).toThrow()
        expect(() => resolveApiBaseUrl('javascript:alert(1)')).toThrow(/HTTPS/)
        expect(() => resolveApiBaseUrl('https://user:pass@api.example.com')).toThrow(/credenciales/)
    })

    it('validates the page size', () => {
        expect(resolvePageSize('25')).toBe(25)
        expect(resolvePageSize('0')).toBe(100)
        expect(resolvePageSize('abc')).toBe(100)
        expect(resolvePageSize(undefined)).toBe(100)
    })
})
