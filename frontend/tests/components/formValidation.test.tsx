// @vitest-environment jsdom
import { cleanup, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { renderToString } from 'react-dom/server'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { Field } from '../../src/components/Field'
import { Form } from '../../src/components/Form'
import { PasswordField } from '../../src/components/PasswordField'
import { Retry } from '../../src/components/Retry'
import { useOffline } from '../../src/hooks/useOffline'
import { AccountForm } from '../../src/pages/account/AccountForm'
import { render as renderWithRouter } from './render'

afterEach(() => {
    cleanup()
    vi.unstubAllGlobals()
})

/** jsdom does not flag what is typed as «too short» (only browsers do): the state of the control is forced. */
function tooShort(control: HTMLElement, short: boolean) {
    Object.defineProperty(control, 'validity', { configurable: true, value: { valid: !short, tooShort: short } })
}

function SampleForm({ onSubmit = vi.fn().mockResolvedValue(undefined) }: { readonly onSubmit?: () => Promise<void> }) {
    return (
        <Form onSubmit={onSubmit} label="Enviar">
            <Field label="Usuario" hint="Entre 3 y 32 caracteres.">
                <input name="username" required minLength={3} maxLength={32} />
            </Field>
            <Field label="Correo">
                <input name="email" type="email" required />
            </Field>
            <Field label="Tipo">
                <select name="kind" required>
                    <option value="">—</option>
                    <option value="a">A</option>
                </select>
            </Field>
        </Form>
    )
}

describe('inline validation', () => {
    it('on submitting with empty fields it says in Spanish what is missing, marks each field and focuses the first one', async () => {
        const user = userEvent.setup()
        render(<SampleForm />)

        await user.click(screen.getByRole('button', { name: 'Enviar' }))

        const alerts = screen.getAllByRole('alert').map(alert => alert.textContent)
        expect(alerts).toEqual(['Rellena este campo.', 'Rellena este campo.', 'Elige una opción.'])
        expect(screen.getByLabelText(/Usuario/)).toHaveAttribute('aria-invalid', 'true')
        expect(screen.getByLabelText(/Usuario/)).toHaveFocus()
        expect(screen.getByLabelText(/Correo/)).not.toHaveFocus()
    })

    it('links the message to the field for screen readers', async () => {
        const user = userEvent.setup()
        render(<SampleForm />)

        await user.click(screen.getByRole('button', { name: 'Enviar' }))

        const field = screen.getByLabelText(/Usuario/)
        const described = (field.getAttribute('aria-describedby') ?? '').split(' ').map(id => document.getElementById(id)?.textContent)
        expect(described).toEqual(['Entre 3 y 32 caracteres.', 'Rellena este campo.'])
    })

    it('the name of the field is only its label, even with a hint and an error', async () => {
        const user = userEvent.setup()
        render(<SampleForm />)

        await user.click(screen.getByRole('button', { name: 'Enviar' }))

        expect(screen.getByRole('textbox', { name: 'Usuario' })).toBeInTheDocument()
        expect(screen.getByRole('textbox', { name: 'Correo' })).toBeInTheDocument()
    })

    it('a field without a hint is described by nothing until it fails', async () => {
        const user = userEvent.setup()
        render(<SampleForm />)

        expect(screen.getByRole('textbox', { name: 'Correo' })).not.toHaveAttribute('aria-describedby')

        await user.type(screen.getByRole('textbox', { name: 'Correo' }), 'a@b.es')
        await user.clear(screen.getByRole('textbox', { name: 'Correo' }))
        await user.tab()

        expect(screen.getByRole('textbox', { name: 'Correo' })).toHaveAttribute('aria-describedby')

        await user.type(screen.getByRole('textbox', { name: 'Correo' }), 'a@b.es')

        expect(screen.getByRole('textbox', { name: 'Correo' })).not.toHaveAttribute('aria-describedby')
    })

    it('removes the message as soon as the value is good', async () => {
        const user = userEvent.setup()
        render(<SampleForm />)
        await user.click(screen.getByRole('button', { name: 'Enviar' }))

        await user.type(screen.getByLabelText(/Usuario/), 'ana')

        const field = screen.getByLabelText(/Usuario/)
        expect(field).not.toHaveAttribute('aria-invalid')
        expect(document.getElementById(field.getAttribute('aria-describedby') ?? '')?.textContent).toBe('Entre 3 y 32 caracteres.')
        expect(screen.getAllByRole('alert')).toHaveLength(2)
    })

    it('on leaving a field already typed it says how much is missing, and once fixed removes it on leaving', async () => {
        const user = userEvent.setup()
        render(<SampleForm />)
        const field = screen.getByLabelText(/Usuario/)

        await user.type(field, 'ab')
        tooShort(field, true)
        await user.tab()

        expect(screen.getByRole('alert')).toHaveTextContent('Escribe al menos 3 caracteres (llevas 2).')

        await user.type(field, 'c')
        tooShort(field, false)
        await user.tab()

        expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    })

    it('does not scold whoever passes through a field without typing', async () => {
        const user = userEvent.setup()
        render(<SampleForm />)

        await user.click(screen.getByLabelText(/Usuario/))
        await user.tab()

        expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    })

    it('says that the email is not valid', async () => {
        const user = userEvent.setup()
        render(<SampleForm />)

        await user.type(screen.getByLabelText('Correo'), 'sin-arroba')
        await user.tab()

        expect(screen.getByRole('alert')).toHaveTextContent('Escribe un correo válido.')
    })

    it('submits when everything is valid', async () => {
        const onSubmit = vi.fn().mockResolvedValue(undefined)
        const user = userEvent.setup()
        render(<SampleForm onSubmit={onSubmit} />)

        await user.type(screen.getByLabelText(/Usuario/), 'ana')
        await user.type(screen.getByLabelText('Correo'), 'ana@example.com')
        await user.selectOptions(screen.getByLabelText('Tipo'), 'a')
        await user.click(screen.getByRole('button', { name: 'Enviar' }))

        expect(onSubmit).toHaveBeenCalledOnce()
        expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    })

    it('focuses the first invalid field again on the next submission', async () => {
        const user = userEvent.setup()
        render(<SampleForm />)

        await user.click(screen.getByRole('button', { name: 'Enviar' }))
        await user.click(screen.getByLabelText(/Correo/))
        await user.click(screen.getByRole('button', { name: 'Enviar' }))

        expect(screen.getByLabelText(/Usuario/)).toHaveFocus()
    })
})

describe('password field', () => {
    function Sample() {
        return (
            <Form onSubmit={() => Promise.resolve()} label="Enviar">
                <PasswordField label="Contraseña" hint="Entre 12 y 128 caracteres." name="password" required minLength={12} maxLength={128} autoComplete="new-password" enterKeyHint="go" />
            </Form>
        )
    }

    it('hides what is typed and lets it be shown and hidden again', async () => {
        const user = userEvent.setup()
        render(<Sample />)
        const field = screen.getByLabelText('Contraseña')

        expect(field).toHaveAttribute('type', 'password')
        expect(field).toHaveAttribute('autocomplete', 'new-password')
        expect(field).toHaveAttribute('enterkeyhint', 'go')

        await user.click(screen.getByRole('button', { name: 'Mostrar contraseña' }))

        expect(field).toHaveAttribute('type', 'text')

        await user.click(screen.getByRole('button', { name: 'Ocultar contraseña' }))

        expect(field).toHaveAttribute('type', 'password')
    })

    it('says how many characters are missing and shows the hint', async () => {
        const user = userEvent.setup()
        render(<Sample />)

        expect(screen.getByText('Entre 12 y 128 caracteres.')).toBeInTheDocument()

        const field = screen.getByLabelText('Contraseña')

        await user.type(field, 'corta')
        tooShort(field, true)
        await user.tab()

        expect(screen.getByRole('alert')).toHaveTextContent('Escribe al menos 12 caracteres (llevas 5).')
    })

    it('asks for the password on submitting it empty', async () => {
        const user = userEvent.setup()
        render(<Sample />)

        await user.click(screen.getByRole('button', { name: 'Enviar' }))

        expect(screen.getByRole('alert')).toHaveTextContent('Rellena este campo.')
        expect(screen.getByLabelText('Contraseña')).toHaveFocus()
    })

    it('the hint and the error describe the field, and the button says which password it is about', async () => {
        const user = userEvent.setup()
        render(<PasswordField label="Repetir contraseña" subject="repetición de la contraseña" hint="Igual que la anterior." name="c" required autoComplete="new-password" />)

        expect(screen.getByRole('button', { name: 'Mostrar repetición de la contraseña' })).toBeInTheDocument()
        const field = screen.getByLabelText('Repetir contraseña')
        expect(document.getElementById(field.getAttribute('aria-describedby') ?? '')?.textContent).toBe('Igual que la anterior.')

        await user.click(field)
        await user.tab()
        field.focus()
        await user.keyboard('x')
        await user.clear(field)
        await user.tab()

        const described = (field.getAttribute('aria-describedby') ?? '').split(' ').map(id => document.getElementById(id)?.textContent)
        expect(described).toEqual(['Igual que la anterior.', 'Rellena este campo.'])
    })

    describe('length bar', () => {
        const bar = () => screen.getByRole('progressbar', { name: 'Longitud de contraseña' })
        /** The bar that is seen: the native `<progress>` goes inside, only for screen readers. */
        const track = () => bar().parentElement as HTMLElement

        it('fills while typing, with the progress told in words, and changes state on reaching the minimum', async () => {
            const user = userEvent.setup()
            render(<PasswordField label="Contraseña" name="p" minLength={12} autoComplete="new-password" progress="always" />)

            expect(bar()).toHaveAttribute('value', '0')
            expect(bar()).toHaveAttribute('max', '12')
            expect(screen.getByText('0 de 12 caracteres como mínimo.')).toBeInTheDocument()

            await user.type(screen.getByLabelText('Contraseña'), 'trenes')

            expect(bar()).toHaveAttribute('value', '6')
            expect((track().firstElementChild as HTMLElement).style.width).toBe('50%')
            expect(screen.getByText('6 de 12 caracteres como mínimo.')).toBeInTheDocument()
            expect(track().className).not.toMatch(/done/)

            await user.type(screen.getByLabelText('Contraseña'), '-puntuales')

            expect(bar()).toHaveAttribute('value', '12')
            expect(screen.getByText('Ya cumple el mínimo de 12 caracteres.')).toBeInTheDocument()
            expect(track().className).toMatch(/done/)
        })

        it('does not go past the goal even if more is typed', async () => {
            const user = userEvent.setup()
            render(<PasswordField label="Contraseña" name="p" minLength={12} autoComplete="new-password" progress="always" />)

            await user.type(screen.getByLabelText('Contraseña'), 'una-contraseña-bastante-larga')

            expect(bar()).toHaveAttribute('value', '12')
            expect((track().firstElementChild as HTMLElement).style.width).toBe('100%')
        })

        it('in "on typing" mode it appears with the first letter and not before', async () => {
            const user = userEvent.setup()
            render(<PasswordField label="Contraseña" name="p" minLength={12} autoComplete="new-password" progress="typing" />)

            expect(screen.queryByRole('progressbar')).not.toBeInTheDocument()

            await user.type(screen.getByLabelText('Contraseña'), 'a')

            expect(bar()).toHaveAttribute('value', '1')
        })

        it('does not appear if it is not requested or if there is no minimum to reach', () => {
            const { unmount } = render(<PasswordField label="Contraseña" name="p" minLength={12} autoComplete="new-password" />)

            expect(screen.queryByRole('progressbar')).not.toBeInTheDocument()

            unmount()
            render(<PasswordField label="Contraseña" name="p" autoComplete="current-password" progress="always" />)

            expect(screen.queryByRole('progressbar')).not.toBeInTheDocument()
        })

        it('has the name of what it measures when the label is not enough', () => {
            render(<PasswordField label="Repetir contraseña" subject="repetición de la contraseña" name="c" minLength={12} autoComplete="new-password" progress="always" />)

            expect(screen.getByRole('progressbar', { name: 'Longitud de repetición de la contraseña' })).toBeInTheDocument()
        })
    })

    it('works without a hint', () => {
        render(<PasswordField label="Contraseña" name="p" autoComplete="current-password" />)

        expect(screen.getByLabelText('Contraseña')).toBeInTheDocument()
    })
})

describe('loading error with and without a connection', () => {
    function setOnline(value: boolean) {
        vi.spyOn(globalThis.navigator, 'onLine', 'get').mockReturnValue(value)
    }

    it('with a connection it shows the error and allows retrying', async () => {
        setOnline(true)
        const retry = vi.fn()
        const user = userEvent.setup()
        render(<Retry error="No se pudo cargar." retry={retry} />)

        await user.click(screen.getByRole('button', { name: 'Volver a cargar' }))

        expect(screen.getByRole('alert')).toHaveTextContent('No se pudo cargar.')
        expect(retry).toHaveBeenCalledOnce()
    })

    it('without a connection it says so clearly and retries by itself when it comes back', () => {
        setOnline(false)
        const retry = vi.fn()
        render(<Retry error="No se pudo cargar." retry={retry} />)

        expect(screen.getByRole('alert')).toHaveTextContent('Sin conexión a internet')

        globalThis.dispatchEvent(new Event('online'))

        expect(retry).toHaveBeenCalledOnce()
    })

    it('changes the notice when the device loses and recovers the connection', async () => {
        setOnline(true)
        render(<Retry error="No se pudo cargar." retry={vi.fn()} />)

        setOnline(false)
        globalThis.dispatchEvent(new Event('offline'))

        expect(await screen.findByText(/Sin conexión a internet/)).toBeInTheDocument()
    })

    it('does not retry once it is no longer shown', () => {
        setOnline(true)
        const retry = vi.fn()
        const { unmount } = render(<Retry error="x" retry={retry} />)

        unmount()
        globalThis.dispatchEvent(new Event('online'))

        expect(retry).not.toHaveBeenCalled()
    })

    it('when rendering on the server a connection is assumed', () => {
        function Probe() {
            return <p>{useOffline() ? 'sin' : 'con'}</p>
        }

        expect(renderToString(<Probe />)).toContain('con')
    })
})

describe('change of password in the account', () => {
    const user = { id: '1', email: 'ana@trainfyre.test', roles: ['USER'], alertSubscriptions: [] } as never

    it('the bar appears when the new password starts to be typed, because leaving it empty keeps the current one', async () => {
        const typing = userEvent.setup()
        renderWithRouter(<AccountForm id="1" own user={user} onSaved={vi.fn()} />)

        expect(screen.queryByRole('progressbar')).not.toBeInTheDocument()

        await typing.type(screen.getByLabelText('Nueva contraseña'), 'abc')

        expect(screen.getByRole('progressbar', { name: 'Longitud de nueva contraseña' })).toHaveAttribute('value', '3')
    })
})
