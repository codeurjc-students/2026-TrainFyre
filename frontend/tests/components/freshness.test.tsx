// @vitest-environment jsdom
import { act, cleanup, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { Freshness } from '../../src/components/Freshness'

beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date', 'setInterval', 'clearInterval'] })
    vi.setSystemTime(new Date(2026, 11, 18, 18, 0, 0))
})

afterEach(() => {
    cleanup()
    vi.useRealTimers()
    vi.restoreAllMocks()
})

const MINUTE = 60_000

describe('antigüedad de los datos', () => {
    it('dice la hora de los datos y cuánto hace', () => {
        render(<Freshness updatedAt={new Date(Date.now() - 2 * MINUTE)} refreshing={false} failed="" retry={vi.fn()} />)

        expect(screen.getByText('Datos de las 17:58 (hace 2 min)')).toBeInTheDocument()
    })

    it('envejece solo con el paso del tiempo', () => {
        render(<Freshness updatedAt={new Date()} refreshing={false} failed="" retry={vi.fn()} />)

        expect(screen.getByText('Datos de las 18:00 (ahora mismo)')).toBeInTheDocument()

        act(() => { vi.advanceTimersByTime(5 * MINUTE) })

        expect(screen.getByText('Datos de las 18:00 (hace 5 min)')).toBeInTheDocument()
    })

    it('avisa de que se está actualizando mientras se siguen viendo los datos', () => {
        render(<Freshness updatedAt={new Date()} refreshing failed="" retry={vi.fn()} />)

        expect(screen.getByText(/· Actualizando…$/)).toBeInTheDocument()
    })

    it('si la actualización falla, dice que lo que se ve es de antes y deja reintentar', async () => {
        const retry = vi.fn()
        render(<Freshness updatedAt={new Date(Date.now() - 12 * MINUTE)} refreshing={false} failed="sin red" retry={retry} />)

        expect(screen.getByRole('alert')).toHaveTextContent('No se pudo actualizar. Lo que ves es de las 17:48 (hace 12 min).')

        await userEvent.setup({ advanceTimers: vi.advanceTimersByTime }).click(screen.getByRole('button', { name: 'Reintentar' }))

        expect(retry).toHaveBeenCalledOnce()
    })

    it('sin conexión lo dice y reintenta solo al volver la red', () => {
        vi.spyOn(globalThis.navigator, 'onLine', 'get').mockReturnValue(false)
        const retry = vi.fn()
        render(<Freshness updatedAt={new Date(Date.now() - 12 * MINUTE)} refreshing={false} failed="sin red" retry={retry} />)

        expect(screen.getByRole('alert')).toHaveTextContent('Sin conexión. Lo que ves es de las 17:48 (hace 12 min). Se actualizará solo al volver.')

        globalThis.dispatchEvent(new Event('online'))

        expect(retry).toHaveBeenCalledOnce()
    })

    it('no reintenta por su cuenta cuando no ha fallado nada', () => {
        const retry = vi.fn()
        render(<Freshness updatedAt={new Date()} refreshing={false} failed="" retry={retry} />)

        globalThis.dispatchEvent(new Event('online'))

        expect(retry).not.toHaveBeenCalled()
    })
})
