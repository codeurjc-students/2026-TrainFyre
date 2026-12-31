// @vitest-environment jsdom
import { cleanup, renderHook } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'

import { useLast } from '../../src/hooks/useLast'

afterEach(cleanup)

describe('useLast', () => {
    it('keeps the last value of the key while the next one arrives, and forgets it with another key', () => {
        const { result, rerender } = renderHook(({ name, value }: { name: string, value?: string }) => useLast(name, value), { initialProps: { name: 'a', value: 'one' } as { name: string, value?: string } })

        expect(result.current).toBe('one')

        rerender({ name: 'a' })
        expect(result.current).toBe('one')

        rerender({ name: 'a', value: 'two' })
        expect(result.current).toBe('two')

        rerender({ name: 'b' })
        expect(result.current).toBeUndefined()
    })
})
