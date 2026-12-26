// @vitest-environment jsdom
import { cleanup, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { LineChoice } from '../../src/components/LineChoice'
import { render } from './render'

import type { FormEvent } from 'react'

import type { NetworkLine } from '../../src/model'

const LINES: NetworkLine[] = Array.from({ length: 30 }, (_, index) => ({
    id: index + 1, externalId: String(index + 1), shortName: String(index + 1), longName: `Parada ${index + 1} - Plaza`, type: 'BUS', color: '004B8D', textColor: 'FFFFFF',
}))

const box = (code: number) => screen.queryByRole('checkbox', { name: new RegExp(`^${code}\\s?Parada`) })
const boxes = () => screen.getAllByRole('checkbox')

function Choice({ lines = LINES, initial = [] }: { readonly lines?: NetworkLine[], readonly initial?: number[] }) {
    const [ids, setIds] = useState(initial)

    return (
        <LineChoice
            lines={lines}
            label="Líneas de EMT"
            isSelected={line => ids.includes(line.id)}
            onToggle={line => setIds(ids.includes(line.id) ? ids.filter(id => id !== line.id) : [...ids, line.id])}
            onToggleAll={vi.fn()}
        />
    )
}

afterEach(cleanup)

describe('choice of the lines of a big map', () => {
    it('leaves a map of up to 24 lines as it was, without a search', () => {
        render(<Choice lines={LINES.slice(0, 24)} />)

        expect(boxes()).toHaveLength(24)
        expect(screen.queryByLabelText('Buscar línea')).not.toBeInTheDocument()
        expect(screen.queryByRole('button', { name: /^Ver/ })).not.toBeInTheDocument()
    })

    it('shows the first 24 and all of them on request, without moving the focus', async () => {
        const events = userEvent.setup()

        render(<Choice />)

        expect(boxes()).toHaveLength(24)

        await events.click(screen.getByRole('button', { name: 'Ver las 30 líneas' }))

        expect(boxes()).toHaveLength(30)
        expect(screen.getByRole('button', { name: 'Ver menos líneas' })).toHaveFocus()

        await events.click(screen.getByRole('button', { name: 'Ver menos líneas' }))

        expect(boxes()).toHaveLength(24)
    })

    it('always shows the checked lines, although they are not among the first', () => {
        render(<Choice initial={[29]} />)

        expect(boxes()).toHaveLength(25)
        expect(box(29)).toBeChecked()
    })

    it('finds a line by its code, checks it and keeps it in sight when the search is cleared', async () => {
        const events = userEvent.setup()

        render(<Choice />)
        await events.type(screen.getByLabelText('Buscar línea'), '30')

        expect(boxes()).toHaveLength(1)
        expect(screen.getByRole('status')).toHaveTextContent('1 línea encontrada.')
        expect(screen.queryByRole('button', { name: 'Marcar todas las líneas' })).not.toBeInTheDocument()

        await events.click(box(30)!)
        await events.clear(screen.getByLabelText('Buscar línea'))

        expect(box(30)).toBeChecked()
        expect(screen.getByRole('status')).toBeEmptyDOMElement()
        expect(screen.getByRole('button', { name: 'Marcar todas las líneas' })).toBeInTheDocument()
    })

    it('also shortens the results of a search and says when there are none', async () => {
        const events = userEvent.setup()

        render(<Choice />)
        await events.type(screen.getByLabelText('Buscar línea'), 'plaza')

        expect(boxes()).toHaveLength(24)
        expect(screen.getByRole('status')).toHaveTextContent('30 líneas encontradas.')

        await events.type(screen.getByLabelText('Buscar línea'), ' zaragoza')

        expect(screen.queryByRole('checkbox')).not.toBeInTheDocument()
        expect(screen.getByRole('status')).toHaveTextContent('Ninguna línea coincide con «plaza zaragoza».')
    })

    it('does not send the form that contains it on pressing Enter', async () => {
        const events = userEvent.setup()
        const submit = vi.fn((event: FormEvent) => event.preventDefault())

        render(<form onSubmit={submit}><Choice /><button type="submit">Guardar</button></form>)
        await events.type(screen.getByLabelText('Buscar línea'), '5{Enter}')

        expect(submit).not.toHaveBeenCalled()
        expect(screen.getByLabelText('Buscar línea')).toHaveValue('5')
    })
})
