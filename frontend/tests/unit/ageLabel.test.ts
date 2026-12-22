import { describe, expect, it } from 'vitest'

import { ageLabel } from '../../src/model'

const MINUTE = 60_000

describe('how long ago something was', () => {
    it.each([
        [0, 'ahora mismo'],
        [59_999, 'ahora mismo'],
        [MINUTE, 'hace 1 min'],
        [3 * MINUTE + 40_000, 'hace 3 min'],
        [59 * MINUTE, 'hace 59 min'],
        [60 * MINUTE, 'hace 1 h'],
        [5 * 60 * MINUTE + 30 * MINUTE, 'hace 5 h'],
        [24 * 60 * MINUTE, 'hace 1 d'],
        [3 * 24 * 60 * MINUTE, 'hace 3 d'],
    ])('%i ms: %s', (milliseconds, expected) => {
        expect(ageLabel(milliseconds)).toBe(expected)
    })
})
