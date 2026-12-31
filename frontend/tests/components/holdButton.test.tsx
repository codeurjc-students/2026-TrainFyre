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

describe('hold to confirm button', () => {
    it('starts at rest and shows the two ways to confirm', () => {
        renderButton()

        expect(button()).toHaveTextContent('Eliminar mi cuenta')
        expect(screen.getByText('Mantén pulsado, o pulsa dos veces seguidas, para confirmar.')).toBeInTheDocument()
        expect(button()).toHaveAccessibleDescription('Mantén pulsado, o pulsa dos veces seguidas, para confirmar.')
    })

    it('a single press does not confirm: it arms the button, says so and waits for a second one', async () => {
        const onConfirm = renderButton()

        await setup().click(button())

        expect(onConfirm).not.toHaveBeenCalled()
        expect(button()).toHaveTextContent('Pulsa otra vez para confirmar')
        expect(screen.getByRole('status')).toHaveTextContent('Pulsa otra vez para confirmar.')
    })

    it('the second press confirms', async () => {
        const onConfirm = renderButton()
        const user = setup()

        await user.click(button())
        await user.click(button())

        expect(onConfirm).toHaveBeenCalledOnce()
    })

    it('keeping Enter pressed is a single press: its repetitions do not confirm', async () => {
        const onConfirm = renderButton()

        button().focus()
        await setup().keyboard('{Enter>5/}')

        expect(onConfirm).not.toHaveBeenCalled()
        expect(button()).toHaveTextContent('Pulsa otra vez para confirmar')
    })

    it('if the second press does not arrive in time, the button goes back to rest', async () => {
        const onConfirm = renderButton()

        await setup().click(button())
        act(() => { vi.advanceTimersByTime(ARMED_MS) })

        expect(button()).toHaveTextContent('Eliminar mi cuenta')
        expect(onConfirm).not.toHaveBeenCalled()
    })

    it('holding it the whole time confirms, and releasing it later does not count as another press', async () => {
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

    it('releasing it before it is full cancels, it empties, and that click does not arm the button', async () => {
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

    it('a short tap, which is not an attempt to hold, does arm the button', async () => {
        const onConfirm = renderButton()
        const user = setup()

        await user.pointer({ keys: '[MouseLeft>]', target: button() })
        act(() => { vi.advanceTimersByTime(50) })
        await user.pointer({ keys: '[/MouseLeft]' })

        expect(onConfirm).not.toHaveBeenCalled()
        expect(button()).toHaveTextContent('Pulsa otra vez para confirmar')
    })

    it('leaving the button while holding also cancels it, and the next click counts again', async () => {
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

    it('the right mouse button does not start to hold', async () => {
        const onConfirm = renderButton()

        await setup().pointer({ keys: '[MouseRight>]', target: button() })
        act(() => { vi.advanceTimersByTime(HOLD_MS) })

        expect(onConfirm).not.toHaveBeenCalled()
    })

    it('while it is processing it says «Procesando…» and accepts no more presses', async () => {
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

    it('does not start to hold while it is processing', async () => {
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

    it('if the action fails, it says so', async () => {
        renderButton(vi.fn().mockRejectedValue(new Error('No se pudo eliminar.')))
        const user = setup()

        await user.click(button())
        await user.click(button())

        expect(await screen.findByRole('alert')).toHaveTextContent('No se pudo eliminar.')
    })

    it('with reduced motion there is no holding, only the double press, and it says so', async () => {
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

    it('on unmount it leaves no timers that confirm later', async () => {
        const onConfirm = renderButton()

        await setup().pointer({ keys: '[MouseLeft>]', target: button() })
        cleanup()
        act(() => { vi.advanceTimersByTime(HOLD_MS * 2) })

        expect(onConfirm).not.toHaveBeenCalled()
    })
})
