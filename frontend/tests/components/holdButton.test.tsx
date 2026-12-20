// @vitest-environment jsdom
import { act, cleanup, fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { ARMED_MS, HOLD_MS, HoldButton } from '../../src/components/HoldButton'

beforeEach(() => {
    vi.useFakeTimers({ shouldAdvanceTime: true, toFake: ['setTimeout', 'clearTimeout', 'Date'] })
})

afterEach(() => {
    cleanup()
    vi.useRealTimers()
    vi.unstubAllGlobals()
})

const button = () => screen.getByRole('button')
const setup = () => userEvent.setup({ delay: null })

function renderButton(onConfirm = vi.fn().mockResolvedValue(undefined)) {
    render(<HoldButton onConfirm={onConfirm}>Eliminar mi cuenta</HoldButton>)

    return onConfirm
}

describe('botón de mantener para confirmar', () => {
    it('empieza en reposo y enseña las dos maneras de confirmar', () => {
        renderButton()

        expect(button()).toHaveTextContent('Eliminar mi cuenta')
        expect(screen.getByText('Mantén pulsado, o pulsa dos veces seguidas, para confirmar.')).toBeInTheDocument()
        expect(button()).toHaveAccessibleDescription('Mantén pulsado, o pulsa dos veces seguidas, para confirmar.')
    })

    it('una pulsación suelta no confirma: arma el botón, lo dice y espera una segunda', async () => {
        const onConfirm = renderButton()

        await setup().click(button())

        expect(onConfirm).not.toHaveBeenCalled()
        expect(button()).toHaveTextContent('Pulsa otra vez para confirmar')
        expect(screen.getByRole('status')).toHaveTextContent('Pulsa otra vez para confirmar.')
    })

    it('la segunda pulsación confirma', async () => {
        const onConfirm = renderButton()
        const user = setup()

        await user.click(button())
        await user.click(button())

        expect(onConfirm).toHaveBeenCalledOnce()
    })

    it('si no llega la segunda pulsación a tiempo, el botón vuelve a reposo', async () => {
        const onConfirm = renderButton()

        await setup().click(button())
        act(() => { vi.advanceTimersByTime(ARMED_MS) })

        expect(button()).toHaveTextContent('Eliminar mi cuenta')
        expect(onConfirm).not.toHaveBeenCalled()
    })

    it('manteniéndolo pulsado el tiempo entero confirma, y soltar después no cuenta como otra pulsación', async () => {
        const onConfirm = renderButton()
        const user = setup()

        await user.pointer({ keys: '[MouseLeft>]', target: button() })
        expect(button().querySelector('[class*="filling"]')).not.toBeNull()

        act(() => { vi.advanceTimersByTime(HOLD_MS) })
        expect(onConfirm).toHaveBeenCalledOnce()

        await user.pointer({ keys: '[/MouseLeft]' })

        expect(onConfirm).toHaveBeenCalledOnce()
        expect(button()).toHaveTextContent('Eliminar mi cuenta')
    })

    it('soltarlo antes de llenarse lo cancela, se vacía, y ese clic no arma el botón', async () => {
        const onConfirm = renderButton()
        const user = setup()

        await user.pointer({ keys: '[MouseLeft>]', target: button() })
        act(() => { vi.advanceTimersByTime(600) })
        await user.pointer({ keys: '[/MouseLeft]' })

        expect(onConfirm).not.toHaveBeenCalled()
        expect(button().querySelector('[class*="filling"]')).toBeNull()
        expect(button()).toHaveTextContent('Eliminar mi cuenta')

        act(() => { vi.advanceTimersByTime(HOLD_MS) })
        expect(onConfirm).not.toHaveBeenCalled()
    })

    it('un toque corto, que no es un intento de mantener, sí arma el botón', async () => {
        const onConfirm = renderButton()
        const user = setup()

        await user.pointer({ keys: '[MouseLeft>]', target: button() })
        act(() => { vi.advanceTimersByTime(50) })
        await user.pointer({ keys: '[/MouseLeft]' })

        expect(onConfirm).not.toHaveBeenCalled()
        expect(button()).toHaveTextContent('Pulsa otra vez para confirmar')
    })

    it('salirse del botón mientras se mantiene también lo cancela, y el siguiente clic cuenta de nuevo', async () => {
        const onConfirm = renderButton()
        const user = setup()

        await user.pointer({ keys: '[MouseLeft>]', target: button() })
        act(() => { vi.advanceTimersByTime(600) })
        await user.pointer({ target: document.body })

        expect(button().querySelector('[class*="filling"]')).toBeNull()

        act(() => { vi.advanceTimersByTime(HOLD_MS) })
        expect(onConfirm).not.toHaveBeenCalled()

        await user.pointer({ keys: '[/MouseLeft]' })
        await user.click(button())

        expect(button()).toHaveTextContent('Pulsa otra vez para confirmar')
    })

    it('el botón derecho del ratón no empieza a mantener', async () => {
        const onConfirm = renderButton()

        await setup().pointer({ keys: '[MouseRight>]', target: button() })
        act(() => { vi.advanceTimersByTime(HOLD_MS) })

        expect(onConfirm).not.toHaveBeenCalled()
    })

    it('mientras se procesa dice «Procesando…» y no admite más pulsaciones', async () => {
        let finish: () => void = () => undefined
        const onConfirm = vi.fn(() => new Promise<void>(resolve => { finish = resolve }))
        renderButton(onConfirm)
        const user = setup()

        await user.click(button())
        await user.click(button())

        expect(button()).toHaveTextContent('Procesando…')
        expect(button()).toBeDisabled()
        expect(button()).toHaveAttribute('aria-busy', 'true')

        await act(async () => { finish() })

        expect(onConfirm).toHaveBeenCalledOnce()
        expect(button()).toHaveTextContent('Eliminar mi cuenta')
    })

    it('no empieza a mantener mientras se está procesando', async () => {
        let finish: () => void = () => undefined
        const onConfirm = vi.fn(() => new Promise<void>(resolve => { finish = resolve }))
        renderButton(onConfirm)
        const user = setup()
        await user.click(button())
        await user.click(button())

        fireEvent.pointerDown(button())
        act(() => { vi.advanceTimersByTime(HOLD_MS) })

        expect(onConfirm).toHaveBeenCalledOnce()
        await act(async () => { finish() })
    })

    it('si la acción falla, lo dice', async () => {
        renderButton(vi.fn().mockRejectedValue(new Error('No se pudo eliminar.')))
        const user = setup()

        await user.click(button())
        await user.click(button())

        expect(await screen.findByRole('alert')).toHaveTextContent('No se pudo eliminar.')
    })

    it('con «reducir movimiento» no hay mantener, solo la doble pulsación, y lo dice', async () => {
        vi.stubGlobal('matchMedia', (query: string) => ({ matches: query === '(prefers-reduced-motion: reduce)', media: query, addEventListener: vi.fn(), removeEventListener: vi.fn() }))
        const onConfirm = renderButton()
        const user = setup()

        expect(screen.getByText('Pulsa dos veces seguidas para confirmar.')).toBeInTheDocument()

        await user.pointer({ keys: '[MouseLeft>]', target: button() })
        act(() => { vi.advanceTimersByTime(HOLD_MS) })
        await user.pointer({ keys: '[/MouseLeft]' })

        expect(onConfirm).not.toHaveBeenCalled()

        await user.click(button())

        expect(onConfirm).toHaveBeenCalledOnce()
    })

    it('al desmontarse no deja temporizadores que confirmen después', async () => {
        const onConfirm = renderButton()

        await setup().pointer({ keys: '[MouseLeft>]', target: button() })
        cleanup()
        act(() => { vi.advanceTimersByTime(HOLD_MS * 2) })

        expect(onConfirm).not.toHaveBeenCalled()
    })
})
