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

describe('age of the data', () => {
    it('says the time of the data and how long ago it was', () => {
        render(<Freshness updatedAt={new Date(Date.now() - 2 * MINUTE)} refreshing={false} failed="" retry={vi.fn()} />)

        expect(screen.getByText('Datos de las 17:58 (hace 2 min)')).toBeInTheDocument()
    })

    it('ages by itself as time passes', () => {
        render(<Freshness updatedAt={new Date()} refreshing={false} failed="" retry={vi.fn()} />)

        expect(screen.getByText('Datos de las 18:00 (ahora mismo)')).toBeInTheDocument()

        act(() => { vi.advanceTimersByTime(5 * MINUTE) })

        expect(screen.getByText('Datos de las 18:00 (hace 5 min)')).toBeInTheDocument()
    })

    it('says that it is refreshing while the data is still seen', () => {
        render(<Freshness updatedAt={new Date()} refreshing failed="" retry={vi.fn()} />)

        expect(screen.getByText(/· Actualizando…$/)).toBeInTheDocument()
    })

    it('if the refresh fails, says that what is seen is older and allows retrying', async () => {
        const retry = vi.fn()
        render(<Freshness updatedAt={new Date(Date.now() - 12 * MINUTE)} refreshing={false} failed="sin red" retry={retry} />)

        expect(screen.getByRole('alert')).toHaveTextContent('No se pudo actualizar. Lo que ves es de las 17:48 (hace 12 min).')

        await userEvent.setup({ advanceTimers: vi.advanceTimersByTime }).click(screen.getByRole('button', { name: 'Reintentar' }))

        expect(retry).toHaveBeenCalledOnce()
    })

    it('the age, which changes every minute, is left out of what is announced', () => {
        render(<Freshness updatedAt={new Date(Date.now() - 12 * MINUTE)} refreshing={false} failed="sin red" retry={vi.fn()} />)

        expect(screen.getByText('(hace 12 min)')).toHaveAttribute('aria-hidden', 'true')
    })

    it('without a connection it says so and retries by itself when the network returns', () => {
        vi.spyOn(globalThis.navigator, 'onLine', 'get').mockReturnValue(false)
        const retry = vi.fn()
        render(<Freshness updatedAt={new Date(Date.now() - 12 * MINUTE)} refreshing={false} failed="sin red" retry={retry} />)

        expect(screen.getByRole('alert')).toHaveTextContent('Sin conexión. Lo que ves es de las 17:48 (hace 12 min). Se actualizará solo al volver.')

        globalThis.dispatchEvent(new Event('online'))

        expect(retry).toHaveBeenCalledOnce()
    })

    it('does not retry on its own when nothing has failed', () => {
        const retry = vi.fn()
        render(<Freshness updatedAt={new Date()} refreshing={false} failed="" retry={retry} />)

        globalThis.dispatchEvent(new Event('online'))

        expect(retry).not.toHaveBeenCalled()
    })
})
