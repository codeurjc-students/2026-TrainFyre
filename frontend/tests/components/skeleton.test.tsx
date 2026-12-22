// @vitest-environment jsdom
import { act, cleanup, renderHook, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import {
    AccountSkeleton,
    Bar,
    CardSkeleton,
    DiagramSkeleton,
    FieldSkeleton,
    IncidenceDetailSkeleton,
    InlineSkeleton,
    LinePanelsSkeleton,
    Loading,
    PendingText,
    PlatesSkeleton,
    TableRowsSkeleton,
} from '../../src/components/ui/Skeleton'
import { SKELETON_DELAY_MS, useAfterDelay } from '../../src/hooks/useAfterDelay'
import { render } from './render'

beforeEach(() => {
    vi.useFakeTimers()
})

afterEach(() => {
    cleanup()
    vi.useRealTimers()
})

describe('delay of the loading indicators', () => {
    it('is not activated before 200 ms and is when they pass', () => {
        const { result } = renderHook(() => useAfterDelay())

        expect(SKELETON_DELAY_MS).toBe(200)
        expect(result.current).toBe(false)

        act(() => vi.advanceTimersByTime(SKELETON_DELAY_MS - 1))
        expect(result.current).toBe(false)

        act(() => vi.advanceTimersByTime(1))
        expect(result.current).toBe(true)
    })

    it('accepts another delay and is not activated if it is unmounted before', () => {
        const { result, unmount } = renderHook(() => useAfterDelay(500))

        act(() => vi.advanceTimersByTime(499))
        expect(result.current).toBe(false)

        unmount()
        act(() => vi.advanceTimersByTime(10))

        expect(vi.getTimerCount()).toBe(0)
    })
})

describe('loading area', () => {
    it('tells screen readers at once and marks the area as busy', () => {
        render(<Loading label="Cargando las líneas…"><Bar /></Loading>)

        const status = screen.getByRole('status')

        expect(status).toHaveAttribute('aria-busy', 'true')
        expect(screen.getByText('Cargando las líneas…')).toHaveClass('sr-only')
    })

    it('the blocks take their place from the start but are only seen if the load takes more than 200 ms', () => {
        const { container } = render(<Loading label="Cargando…"><Bar /></Loading>)
        const shapes = container.querySelector('[aria-hidden="true"]') as HTMLElement

        // Decorative, with the space already reserved so that the page does not shift when they appear.
        expect(shapes).not.toBeNull()
        expect(shapes.querySelector('span')).not.toBeNull()
        expect(shapes.className).toMatch(/reserved/)

        act(() => vi.advanceTimersByTime(SKELETON_DELAY_MS - 1))
        expect(shapes.className).toMatch(/reserved/)

        act(() => vi.advanceTimersByTime(1))
        expect(shapes.className).not.toMatch(/reserved/)
    })

    it('a fast load is unmounted without ever having been seen', () => {
        const { container, rerender } = render(<Loading label="Cargando…"><Bar /></Loading>)

        act(() => vi.advanceTimersByTime(SKELETON_DELAY_MS - 50))
        expect((container.querySelector('[aria-hidden="true"]') as HTMLElement).className).toMatch(/reserved/)

        rerender(<p>listo</p>)
        act(() => vi.advanceTimersByTime(SKELETON_DELAY_MS))

        expect(container.querySelector('[aria-hidden="true"]')).toBeNull()
        expect(screen.getByText('listo')).toBeInTheDocument()
    })
})

describe('shapes of the skeletons', () => {
    it('a block uses the size and the radius it is given', () => {
        const { container } = render(<Bar width="3rem" height="2rem" radius="8px" className="extra" />)
        const bar = container.firstElementChild as HTMLElement

        expect([bar.style.width, bar.style.height, bar.style.borderRadius]).toEqual(['3rem', '2rem', '8px'])
        expect(bar).toHaveClass('extra')
    })

    it('a block without radius or class uses the default values', () => {
        const { container } = render(<Bar />)
        const bar = container.firstElementChild as HTMLElement

        expect([bar.style.width, bar.style.height]).toEqual(['100%', '1rem'])
        expect(bar.style.borderRadius).toBe('')
    })

    it.each([
        ['line panels', <LinePanelsSkeleton key="a" count={4} />, 4],
        ['table rows', <TableRowsSkeleton key="b" rows={5} />, 5],
        ['tracks of the diagram', <DiagramSkeleton key="c" lanes={6} />, 6],
    ])('draws the requested number of %s', (_name, shape, count) => {
        const { container } = render(shape)

        expect(container.querySelectorAll('[class*="panel"], [class*="row"]:not([class*="rows"]), [class*="lane"], [class*="bar"]').length).toBeGreaterThanOrEqual(count)
    })

    it('the plates of the picker include their title, the button to check them all and several rows of plates', () => {
        const { container } = render(<PlatesSkeleton count={10} />)
        const bars = [...container.querySelectorAll('span')] as HTMLElement[]

        // title + button + 10 plates, with different widths so that the distribution in rows resembles the real one
        expect(bars).toHaveLength(12)
        expect(new Set(bars.slice(2).map(bar => bar.style.width)).size).toBeGreaterThan(3)
    })

    it('the detail reserves the back link, the verdict panel and the card', () => {
        const { container } = render(<IncidenceDetailSkeleton />)
        const bars = [...container.querySelectorAll('span')] as HTMLElement[]

        expect(bars[0].style.width).toBe('11rem')
        expect(bars[1].className).toMatch(/verdict/)
        expect(bars[1].style.height).toBe('')
        expect(bars.length).toBeGreaterThanOrEqual(7)
    })

    it('the account reserves its title, its subtitle and three cards, the first one with fields', () => {
        const { container } = render(<AccountSkeleton />)

        expect(container.querySelectorAll('[class*="card"]').length).toBeGreaterThanOrEqual(4)
        expect(container.querySelector('[class*="titleBlock"]')?.children).toHaveLength(2)
    })

    it('has reasonable default values', () => {
        const { container } = render(
            <>
                <LinePanelsSkeleton />
                <TableRowsSkeleton />
                <DiagramSkeleton />
                <PlatesSkeleton />
                <CardSkeleton />
                <FieldSkeleton />
                <IncidenceDetailSkeleton />
                <AccountSkeleton />
            </>,
        )

        expect(container.childElementCount).toBeGreaterThan(5)
    })

    it('the card shortens the last line of text', () => {
        const { container } = render(<CardSkeleton lines={2} />)
        const widths = [...container.querySelectorAll('span')].map(span => (span as HTMLElement).style.width)

        expect(widths).toEqual(['45%', '100%', '60%'])
    })
})

describe('waiting text', () => {
    it('explains what is being waited for and is only seen if the load takes long', () => {
        render(<PendingText>Comprobando…</PendingText>)

        const text = screen.getByText('Comprobando…')

        expect(text.className).toMatch(/reserved/)

        act(() => vi.advanceTimersByTime(SKELETON_DELAY_MS))

        expect(text.className).not.toMatch(/reserved/)
    })
})

describe('placeholder inside a sentence', () => {
    it('reserves its place without being seen and is tinted only if it takes long', () => {
        const { container } = render(<InlineSkeleton width="4rem" />)
        const bar = container.firstElementChild as HTMLElement

        expect(bar.style.width).toBe('4rem')
        expect(bar.className).toMatch(/reserved/)

        act(() => vi.advanceTimersByTime(SKELETON_DELAY_MS))

        expect(bar.className).not.toMatch(/reserved/)
    })

    it('uses a default width', () => {
        const { container } = render(<InlineSkeleton />)

        expect((container.firstElementChild as HTMLElement).style.width).toBe('8rem')
    })
})
