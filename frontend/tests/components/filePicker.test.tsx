// @vitest-environment jsdom
import { cleanup, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it } from 'vitest'

import { Field } from '../../src/components/Field'
import { FilePicker } from '../../src/components/FilePicker'
import { render } from './render'

afterEach(cleanup)

describe('selector de archivo', () => {
    it('habla en español y el control real conserva el nombre del campo', () => {
        render(<Field label="Imagen"><FilePicker name="file" accept="image/png" noun="imagen" /></Field>)

        const input = document.querySelector<HTMLInputElement>('input[type="file"]')!

        expect(input).toHaveAttribute('type', 'file')
        expect(input).toHaveAttribute('name', 'file')
        expect(input).toHaveAttribute('accept', 'image/png')
        expect(input).toHaveAccessibleName('Imagen')
        expect(screen.getByText('Elegir imagen')).toBeInTheDocument()
        expect(screen.getByText('Ninguna imagen elegida')).toBeInTheDocument()
    })

    it('muestra el nombre del archivo elegido y vuelve al aviso si se quita', async () => {
        const user = userEvent.setup()

        render(<Field label="Imagen"><FilePicker name="file" accept="image/png" noun="imagen" /></Field>)
        const input = document.querySelector<HTMLInputElement>('input[type="file"]')!

        await user.upload(input, new File(['x'], 'mi-foto.png', { type: 'image/png' }))
        expect(screen.getByText('mi-foto.png')).toBeInTheDocument()

        await user.upload(input, [])
        expect(screen.getByText('Ninguna imagen elegida')).toBeInTheDocument()
    })
})
