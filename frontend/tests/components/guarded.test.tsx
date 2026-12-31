// @vitest-environment jsdom
import { act, cleanup, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { Action } from '../../src/components/Action'
import { Form } from '../../src/components/Form'
import { useResource } from '../../src/hooks/useResource'
import { render } from './render'

afterEach(cleanup)

/** The browser takes the focus from a button when it is disabled; jsdom does not, so it is taken away by hand. */
function loseFocus() {
    const other = document.createElement('button')

    document.body.append(other)
    act(() => other.focus())
    other.remove()
}

describe('Form', () => {
    it('ignores duplicate submissions while one is in progress', async () => {
        let release: () => void = () => {}
        const onSubmit = vi.fn(() => new Promise<void>(resolve => { release = resolve }))

        render(<Form label="Enviar" onSubmit={onSubmit}><input name="a" defaultValue="x" /></Form>)

        const button = screen.getByRole('button', { name: 'Enviar' })

        await userEvent.click(button)
        await userEvent.click(button)

        expect(onSubmit).toHaveBeenCalledTimes(1)
        expect(onSubmit.mock.calls[0]).toHaveLength(1)

        release()
        await waitFor(() => expect(screen.getByRole('button', { name: 'Enviar' })).toBeEnabled())
    })

    it('gives the focus back to the button, unless the person has moved it meanwhile', async () => {
        let fail: () => void = () => {}
        const onSubmit = () => new Promise<void>((_, reject) => { fail = () => reject(new Error('Fallo controlado')) })

        render(<><Form label="Enviar" onSubmit={onSubmit}><input name="a" defaultValue="x" /></Form><button>Otro</button></>)

        const button = screen.getByRole('button', { name: 'Enviar' })

        await userEvent.click(button)
        loseFocus()
        expect(document.body).toHaveFocus()
        fail()
        await waitFor(() => expect(button).toHaveFocus())

        await userEvent.click(button)
        act(() => screen.getByRole('button', { name: 'Otro' }).focus())
        fail()
        await waitFor(() => expect(button).toBeEnabled())
        expect(screen.getByRole('button', { name: 'Otro' })).toHaveFocus()
    })

    it('shows the error message of the task', async () => {
        render(<Form onSubmit={async () => { throw new Error('Fallo controlado') }}><input name="a" /></Form>)

        await userEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }))

        expect((await screen.findByRole('alert')).textContent).toBe('Fallo controlado')
    })
})

describe('Action', () => {
    it('shows errors and is enabled again', async () => {
        render(<Action onClick={async () => { throw new Error('No se pudo') }}>Borrar</Action>)

        await userEvent.click(screen.getByRole('button', { name: 'Borrar' }))

        expect((await screen.findByRole('alert')).textContent).toBe('No se pudo')
        expect(screen.getByRole('button', { name: 'Borrar' })).toBeEnabled()
    })
})

describe('useResource', () => {
    function View({ loader }: { readonly loader: (signal: AbortSignal) => Promise<string> }) {
        const resource = useResource('k', loader)

        if (resource.loading) return <p>cargando</p>
        if (resource.error) return <p role="alert">{resource.error}</p>

        return <button onClick={resource.reload}>{resource.data}</button>
    }

    it('loads, reloads and reports errors', async () => {
        const loader = vi.fn<(signal: AbortSignal) => Promise<string>>()
            .mockResolvedValueOnce('uno')
            .mockResolvedValueOnce('dos')
            .mockRejectedValueOnce(new Error('roto'))

        render(<View loader={loader} />)

        await userEvent.click(await screen.findByRole('button', { name: 'uno' }))
        await userEvent.click(await screen.findByRole('button', { name: 'dos' }))

        expect((await screen.findByRole('alert')).textContent).toBe('roto')
        expect(loader).toHaveBeenCalledTimes(3)
    })

    it('cancels the request on unmount', async () => {
        let captured: AbortSignal | undefined
        const loader = (signal: AbortSignal) => {
            captured = signal
            return new Promise<string>(() => {})
        }

        const { unmount } = render(<View loader={loader} />)

        await waitFor(() => expect(captured).toBeDefined())
        unmount()

        expect(captured?.aborted).toBe(true)
    })
})
