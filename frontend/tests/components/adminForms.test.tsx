// @vitest-environment jsdom
import { act, cleanup, fireEvent, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { ConfirmDialog } from '../../src/components/ConfirmDialog'
import { Form } from '../../src/components/Form'
import { EMPTY_LINE } from '../../src/model'
import { LineFields } from '../../src/pages/admin/LineFields'
import { MapFields } from '../../src/pages/admin/MapFields'
import { emptyMapDefaults, countryText, mapValues } from '../../src/pages/admin/geo'
import { render } from './render'

import type { LineValues } from '../../src/model'

afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
})

/** The browser takes the focus from a button when it is disabled; jsdom does not, so it is taken away by hand. */
function loseFocus() {
    const other = document.createElement('button')

    document.body.append(other)
    act(() => other.focus())
    other.remove()
}

describe('confirmation dialog', () => {
    function Harness({ requireText, onConfirm = async () => undefined, onCancel = () => undefined }: {
        readonly requireText?: string
        readonly onConfirm?: () => Promise<void>
        readonly onCancel?: () => void
    }) {
        return (
            <>
                <button type="button">Detrás</button>
                <ConfirmDialog title="Borrar" confirmLabel="Borrar ya" requireText={requireText} onConfirm={onConfirm} onCancel={onCancel}>
                    <p>Esto no se puede deshacer.</p>
                </ConfirmDialog>
            </>
        )
    }

    it('is a dialog with title and text, and the focus starts on Cancel if nothing has to be typed', () => {
        render(<Harness />)

        const dialog = screen.getByRole('alertdialog', { name: 'Borrar' })

        expect(dialog).toHaveAttribute('aria-modal', 'true')
        expect(dialog).toHaveAccessibleDescription('Esto no se puede deshacer.')
        expect(within(dialog).getByText('Esto no se puede deshacer.')).toBeInTheDocument()
        expect(within(dialog).getByRole('button', { name: 'Cancelar' })).toHaveFocus()
        expect(within(dialog).getByRole('button', { name: 'Borrar ya' })).toBeEnabled()
        expect(within(dialog).queryByRole('textbox')).not.toBeInTheDocument()
    })

    it('with a required text, the focus starts on the field and confirming waits until it matches', async () => {
        const events = userEvent.setup()

        render(<Harness requireText="Metro" />)

        const field = screen.getByRole('textbox')

        expect(field).toHaveFocus()
        expect(screen.getByRole('button', { name: 'Borrar ya' })).toBeDisabled()

        await events.type(field, 'metr')
        expect(screen.getByRole('button', { name: 'Borrar ya' })).toBeDisabled()

        await events.type(field, 'o')
        expect(screen.getByRole('button', { name: 'Borrar ya' })).toBeEnabled()
    })

    it('closes with Escape and does not let it go further up', async () => {
        const events = userEvent.setup()
        const onCancel = vi.fn()

        render(<Harness onCancel={onCancel} />)
        await events.keyboard('{Escape}')

        expect(onCancel).toHaveBeenCalledOnce()
    })

    it('traps the focus: Tab from the last one goes back to the first and Shift+Tab from the first goes to the last', async () => {
        const events = userEvent.setup()

        render(<Harness />)

        const cancel = screen.getByRole('button', { name: 'Cancelar' })
        const confirm = screen.getByRole('button', { name: 'Borrar ya' })

        await events.tab()
        expect(confirm).toHaveFocus()

        await events.tab()
        expect(cancel).toHaveFocus()

        await events.tab({ shift: true })
        expect(confirm).toHaveFocus()

        await events.tab({ shift: true })
        expect(cancel).toHaveFocus()
    })

    it('other keys do nothing special', async () => {
        const events = userEvent.setup()
        const onCancel = vi.fn()

        render(<Harness onCancel={onCancel} />)
        await events.keyboard('a{ArrowDown}')

        expect(onCancel).not.toHaveBeenCalled()
    })

    it('confirming runs the action, shows that it is busy and does not allow closing halfway', async () => {
        const events = userEvent.setup()
        let finish: () => void = () => undefined
        const onConfirm = vi.fn(() => new Promise<void>(resolve => { finish = resolve }))
        const onCancel = vi.fn()

        render(<Harness onConfirm={onConfirm} onCancel={onCancel} />)
        await events.click(screen.getByRole('button', { name: 'Borrar ya' }))

        const busy = await screen.findByRole('button', { name: 'Procesando…' })

        expect(busy).toBeDisabled()
        expect(busy).toHaveAttribute('aria-busy', 'true')
        expect(screen.getByRole('button', { name: 'Cancelar' })).toBeDisabled()

        await events.keyboard('{Escape}')
        expect(onCancel).not.toHaveBeenCalled()

        finish()
    })

    it('while it is busy Tab does not leave the dialog, and if it fails the focus goes back to the button', async () => {
        const events = userEvent.setup()
        let fail: () => void = () => undefined

        render(<Harness onConfirm={() => new Promise<void>((_, reject) => { fail = () => reject(new Error('No se pudo borrar')) })} />)
        await events.click(screen.getByRole('button', { name: 'Borrar ya' }))
        await events.tab()

        expect(screen.getByRole('button', { name: 'Detrás' })).not.toHaveFocus()

        loseFocus()
        await events.tab()

        expect(document.body).toHaveFocus()

        fail()

        await waitFor(() => expect(screen.getByRole('button', { name: 'Borrar ya' })).toHaveFocus())
    })

    it('if the focus was left outside, Tab brings it back in', async () => {
        const events = userEvent.setup()

        render(<Harness />)
        act(() => screen.getByRole('button', { name: 'Detrás' }).focus())
        await events.tab()

        expect(screen.getByRole('button', { name: 'Cancelar' })).toHaveFocus()
    })

    it('shows the error of the action and lets it be tried again', async () => {
        const events = userEvent.setup()

        render(<Harness onConfirm={async () => { throw new Error('No se pudo borrar') }} />)
        await events.click(screen.getByRole('button', { name: 'Borrar ya' }))

        expect(await screen.findByText('No se pudo borrar')).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Borrar ya' })).toBeEnabled()
    })

    it('on closing, returns the focus to what had it', () => {
        const opener = document.createElement('button')

        document.body.append(opener)
        opener.focus()

        const { unmount } = render(<Harness />)

        expect(opener).not.toHaveFocus()

        unmount()

        expect(opener).toHaveFocus()
        opener.remove()
    })
})

describe('fields of a map', () => {
    const defaults = { provider: 'seed', externalId: '1', name: 'Metro', timezone: 'Europe/Madrid', country: 'España (ES)', website: 'https://m.example' }

    it('offers lists of countries and time zones to autocomplete', () => {
        const { container } = render(<MapFields defaults={defaults} />)
        const lists = container.querySelectorAll('datalist')

        expect(lists).toHaveLength(2)
        expect(lists[0].querySelectorAll('option').length).toBeGreaterThan(240)
        expect([...lists[1].querySelectorAll('option')].some(option => option.getAttribute('value') === 'Europe/Madrid')).toBe(true)
        expect(screen.getByRole('combobox', { name: /^País/ })).toHaveValue('España (ES)')
    })

    it('when creating, the source is editable from the start', () => {
        render(<MapFields defaults={defaults} />)

        expect(screen.getByRole('textbox', { name: 'Proveedor' })).not.toHaveAttribute('readonly')
        expect(screen.queryByRole('button', { name: /Cambiar origen/ })).not.toBeInTheDocument()
        expect(screen.queryByText(/dejarán de encontrarlo/)).not.toBeInTheDocument()
    })

    it('when editing, the source is locked and is unlocked with a warning', async () => {
        const events = userEvent.setup()

        render(<MapFields defaults={defaults} lockOrigin />)

        expect(screen.getByRole('textbox', { name: 'Identificador del mapa' })).toHaveAttribute('readonly')

        await events.click(screen.getByRole('button', { name: 'Cambiar origen (avanzado)' }))

        expect(screen.getByRole('textbox', { name: 'Identificador del mapa' })).not.toHaveAttribute('readonly')
        expect(screen.getByText(/dejarán de encontrarlo/)).toBeInTheDocument()
    })

    it('the default values of a new map have the time zone of the browser and nothing else', () => {
        expect(emptyMapDefaults()).toEqual({ provider: '', externalId: '', name: '', timezone: Intl.DateTimeFormat().resolvedOptions().timeZone, country: '', website: '' })
    })

    it('reads the values of the form and tolerates the missing ones', () => {
        const data = new FormData()

        data.set('name', 'Metro')

        expect(mapValues(data)).toEqual({ provider: '', externalId: '', name: 'Metro', timezone: '', country: '', website: '' })
    })

    it('writes the country from its code, and leaves the code if it does not know it', () => {
        const countries = [{ code: 'ES', name: 'España' }]

        expect(countryText('es', countries)).toBe('España (ES)')
        expect(countryText('ZZ', countries)).toBe('ZZ')
        expect(countryText(null, countries)).toBe('')
        expect(countryText(undefined, countries)).toBe('')
    })
})

describe('fields of a line', () => {
    function Harness({ initial = EMPTY_LINE, lockId = false }: { readonly initial?: LineValues, readonly lockId?: boolean }) {
        const [values, setValues] = useState(initial)

        return <LineFields values={values} onChange={setValues} lockId={lockId} />
    }

    it('shows the plate with the typed values and the contrast of the text', async () => {
        const events = userEvent.setup()

        render(<Harness />)

        expect(screen.getByText('?')).toBeInTheDocument()
        expect(screen.getByText(/^El texto se lee bien \(\d+\.\d:1\)\.$/)).toBeInTheDocument()

        await events.type(screen.getByRole('textbox', { name: /^Nombre corto/ }), 'L7')

        expect(screen.getByText('L7')).toBeInTheDocument()
    })

    it('warns that an unreadable pair of colors will be drawn with ink on white, without preventing anything', async () => {
        const events = userEvent.setup()

        render(<Harness />)

        const color = screen.getAllByRole('textbox', { name: /Color de la placa/ })[0]

        await events.clear(color)
        await events.type(color, 'ffd400')

        expect(screen.getByText('El texto se lee con 1.4:1; se mostrará en tinta sobre blanco con borde.')).toBeInTheDocument()
        expect(screen.getByRole('textbox', { name: /Nombre corto/ })).toBeEnabled()
    })

    it('an incomplete color is flagged and the preview uses a neutral gray', async () => {
        const events = userEvent.setup()

        render(<Harness />)

        const color = screen.getAllByRole('textbox', { name: /Color de la placa/ })[0]

        await events.clear(color)
        await events.type(color, '12')

        expect(color).toHaveAttribute('aria-invalid', 'true')
        expect(screen.getByText('Seis dígitos hexadecimales, por ejemplo 004B8D.')).toBeInTheDocument()
        expect(screen.getByText('Escribe los dos colores para ver la placa.')).toBeInTheDocument()
    })

    it('the color picker of the browser and the text field go together', async () => {
        const events = userEvent.setup()

        render(<Harness />)

        const picker = screen.getByLabelText('Color de la placa: elegir con el selector') as HTMLInputElement

        expect(picker.value).toBe('#004b8d')

        fireEvent.change(picker, { target: { value: '#ff0000' } })

        expect(screen.getAllByRole('textbox', { name: /Color de la placa/ })[0]).toHaveValue('FF0000')

        const text = screen.getAllByRole('textbox', { name: /Color del texto/ })[0]

        await events.clear(text)
        await events.type(text, 'zz')

        expect((screen.getByLabelText('Color del texto: elegir con el selector') as HTMLInputElement).value).toBe('#000000')
    })

    it('offers the line types with their names in Spanish', async () => {
        const events = userEvent.setup()

        render(<Harness />)

        const select = screen.getByRole('combobox', { name: 'Tipo' })

        expect(within(select).getAllByRole('option').map(option => option.textContent)).toEqual(['Tranvía', 'Metro', 'Tren', 'Autobús', 'Ferri', 'Otro'])

        await events.selectOptions(select, 'BUS')

        expect(select).toHaveValue('BUS')
    })

    it('when editing, the identifier is locked and says so', () => {
        render(<Harness initial={{ ...EMPTY_LINE, externalId: 'L1' }} lockId />)

        expect(screen.getByRole('textbox', { name: /^Identificador de la línea/ })).toHaveAttribute('readonly')
        expect(screen.getByText('No se puede cambiar una vez creada.')).toBeInTheDocument()
    })

    it('when creating, the identifier is typed and the help explains it', async () => {
        const events = userEvent.setup()

        render(<Harness />)
        await events.type(screen.getByRole('textbox', { name: /^Identificador de la línea/ }), 'L9')

        expect(screen.getByRole('textbox', { name: /^Identificador de la línea/ })).toHaveValue('L9')
        expect(screen.getByText('Cómo la nombra tu fuente de datos.')).toBeInTheDocument()
    })
})

describe('time zones by country', () => {
    const original = Intl.Locale

    afterEach(() => {
        Object.defineProperty(Intl, 'Locale', { value: original, configurable: true })
    })

    it('on choosing a country, its zones go first and the field says so', async () => {
        const events = userEvent.setup()

        Object.defineProperty(Intl, 'Locale', { value: function Locale() { return { getTimeZones: () => ['Atlantic/Canary'] } }, configurable: true })

        const { container } = render(<MapFields defaults={{ provider: '', externalId: '', name: '', timezone: '', country: '', website: '' }} />)
        const firstZone = () => container.querySelectorAll('datalist')[1].querySelector('option')?.getAttribute('value')

        expect(firstZone()).not.toBe('Atlantic/Canary')

        await events.type(screen.getByRole('combobox', { name: /^País/ }), 'España (ES)')

        expect(firstZone()).toBe('Atlantic/Canary')
        expect(screen.getByText('Primero, las zonas de España.')).toBeInTheDocument()
    })
})

describe('form with a second button', () => {
    it('each button runs its own action', async () => {
        const events = userEvent.setup()
        const main = vi.fn(async () => undefined)
        const other = vi.fn(async () => undefined)

        render(<Form label="Guardar" onSubmit={main} alternate={{ label: 'Guardar y seguir', onSubmit: other }}><input name="x" /></Form>)
        await events.click(screen.getByRole('button', { name: 'Guardar y seguir' }))

        expect(other).toHaveBeenCalledOnce()
        expect(main).not.toHaveBeenCalled()

        await events.click(screen.getByRole('button', { name: 'Guardar' }))

        expect(main).toHaveBeenCalledOnce()
    })
})
