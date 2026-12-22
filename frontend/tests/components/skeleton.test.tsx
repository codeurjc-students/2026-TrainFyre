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

describe('retardo de los indicadores de carga', () => {
    it('no se activa antes de 200 ms y sí al llegar', () => {
        const { result } = renderHook(() => useAfterDelay())

        expect(SKELETON_DELAY_MS).toBe(200)
        expect(result.current).toBe(false)

        act(() => vi.advanceTimersByTime(SKELETON_DELAY_MS - 1))
        expect(result.current).toBe(false)

        act(() => vi.advanceTimersByTime(1))
        expect(result.current).toBe(true)
    })

    it('admite otro retardo y no se activa si se desmonta antes', () => {
        const { result, unmount } = renderHook(() => useAfterDelay(500))

        act(() => vi.advanceTimersByTime(499))
        expect(result.current).toBe(false)

        unmount()
        act(() => vi.advanceTimersByTime(10))

        expect(vi.getTimerCount()).toBe(0)
    })
})

describe('zona de carga', () => {
    it('avisa a los lectores de pantalla enseguida y marca la zona como ocupada', () => {
        render(<Loading label="Cargando las líneas…"><Bar /></Loading>)

        const status = screen.getByRole('status')

        expect(status).toHaveAttribute('aria-busy', 'true')
        expect(screen.getByText('Cargando las líneas…')).toHaveClass('sr-only')
    })

    it('los bloques ocupan su sitio desde el principio pero solo se ven si la carga pasa de 200 ms', () => {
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

    it('una carga rápida se desmonta sin haberse visto nunca', () => {
        const { container, rerender } = render(<Loading label="Cargando…"><Bar /></Loading>)

        act(() => vi.advanceTimersByTime(SKELETON_DELAY_MS - 50))
        expect((container.querySelector('[aria-hidden="true"]') as HTMLElement).className).toMatch(/reserved/)

        rerender(<p>listo</p>)
        act(() => vi.advanceTimersByTime(SKELETON_DELAY_MS))

        expect(container.querySelector('[aria-hidden="true"]')).toBeNull()
        expect(screen.getByText('listo')).toBeInTheDocument()
    })
})

describe('formas de los esqueletos', () => {
    it('un bloque usa el tamaño y el radio que se le dan', () => {
        const { container } = render(<Bar width="3rem" height="2rem" radius="8px" className="extra" />)
        const bar = container.firstElementChild as HTMLElement

        expect([bar.style.width, bar.style.height, bar.style.borderRadius]).toEqual(['3rem', '2rem', '8px'])
        expect(bar).toHaveClass('extra')
    })

    it('un bloque sin radio ni clase usa los valores por defecto', () => {
        const { container } = render(<Bar />)
        const bar = container.firstElementChild as HTMLElement

        expect([bar.style.width, bar.style.height]).toEqual(['100%', '1rem'])
        expect(bar.style.borderRadius).toBe('')
    })

    it.each([
        ['paneles de línea', <LinePanelsSkeleton key="a" count={4} />, 4],
        ['filas de tabla', <TableRowsSkeleton key="b" rows={5} />, 5],
        ['carriles del esquema', <DiagramSkeleton key="c" lanes={6} />, 6],
    ])('dibuja el número de %s que se pide', (_name, shape, count) => {
        const { container } = render(shape)

        expect(container.querySelectorAll('[class*="panel"], [class*="row"]:not([class*="rows"]), [class*="lane"], [class*="bar"]').length).toBeGreaterThanOrEqual(count)
    })

    it('las placas del selector incluyen su título, el botón de marcar todas y varias filas de placas', () => {
        const { container } = render(<PlatesSkeleton count={10} />)
        const bars = [...container.querySelectorAll('span')] as HTMLElement[]

        // title + button + 10 plates, with different widths so that the distribution in rows resembles the real one
        expect(bars).toHaveLength(12)
        expect(new Set(bars.slice(2).map(bar => bar.style.width)).size).toBeGreaterThan(3)
    })

    it('el detalle reserva el enlace de vuelta, el panel de veredicto y la tarjeta', () => {
        const { container } = render(<IncidenceDetailSkeleton />)
        const bars = [...container.querySelectorAll('span')] as HTMLElement[]

        expect(bars[0].style.width).toBe('11rem')
        expect(bars[1].className).toMatch(/verdict/)
        expect(bars[1].style.height).toBe('')
        expect(bars.length).toBeGreaterThanOrEqual(7)
    })

    it('la cuenta reserva su título, su subtítulo y tres tarjetas, la primera con campos', () => {
        const { container } = render(<AccountSkeleton />)

        expect(container.querySelectorAll('[class*="card"]').length).toBeGreaterThanOrEqual(4)
        expect(container.querySelector('[class*="titleBlock"]')?.children).toHaveLength(2)
    })

    it('tiene valores por defecto razonables', () => {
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

    it('la tarjeta acorta la última línea de texto', () => {
        const { container } = render(<CardSkeleton lines={2} />)
        const widths = [...container.querySelectorAll('span')].map(span => (span as HTMLElement).style.width)

        expect(widths).toEqual(['45%', '100%', '60%'])
    })
})

describe('texto de espera', () => {
    it('explica qué se espera y solo se ve si la carga tarda', () => {
        render(<PendingText>Comprobando…</PendingText>)

        const text = screen.getByText('Comprobando…')

        expect(text.className).toMatch(/reserved/)

        act(() => vi.advanceTimersByTime(SKELETON_DELAY_MS))

        expect(text.className).not.toMatch(/reserved/)
    })
})

describe('hueco dentro de una frase', () => {
    it('reserva su sitio sin verse y se tiñe solo si tarda', () => {
        const { container } = render(<InlineSkeleton width="4rem" />)
        const bar = container.firstElementChild as HTMLElement

        expect(bar.style.width).toBe('4rem')
        expect(bar.className).toMatch(/reserved/)

        act(() => vi.advanceTimersByTime(SKELETON_DELAY_MS))

        expect(bar.className).not.toMatch(/reserved/)
    })

    it('usa un ancho por defecto', () => {
        const { container } = render(<InlineSkeleton />)

        expect((container.firstElementChild as HTMLElement).style.width).toBe('8rem')
    })
})
