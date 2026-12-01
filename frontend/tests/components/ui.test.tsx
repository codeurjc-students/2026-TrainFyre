// @vitest-environment jsdom
import { cleanup, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { LinePicker } from '../../src/components/LinePicker'
import { StatusBlock } from '../../src/components/StatusBlock'
import { Badge, SeverityBadge } from '../../src/components/ui/Badge'
import { Button, ButtonLink } from '../../src/components/ui/Button'
import { buttonClasses } from '../../src/components/ui/buttonClasses'
import { Card } from '../../src/components/ui/Card'
import { useResource } from '../../src/hooks/useResource'
import { severityOrder } from '../../src/model'
import { render } from './render'

import type { TransportMap } from '../../src/model'

vi.mock('../../src/hooks/useResource', () => ({ useResource: vi.fn() }))

const resource = vi.mocked(useResource)

const metro: TransportMap = {
    id: '22222222-2222-4222-8222-222222222201',
    provider: 'seed',
    externalId: '1',
    name: 'Metro',
    timezone: 'Europe/Madrid',
    country: 'ES',
    website: null,
    lastUpdatedAt: '2026-10-02T00:00:00Z',
    lines: [
        { id: 1, externalId: '101', shortName: 'L1', longName: 'Línea 1: Norte - Sur', type: 'METRO', color: '2DBEF0', textColor: 'FFFFFF' },
        { id: 6, externalId: '106', shortName: 'L6', longName: 'Línea 6: Circular', type: 'METRO', color: '9A9A9A', textColor: 'FFFFFF' },
    ],
}

function catalog(data: TransportMap[] | undefined, options: { loading?: boolean, error?: string } = {}) {
    resource.mockReturnValue({
        data,
        error: options.error ?? '',
        loading: options.loading ?? false,
        reload: vi.fn(),
    })
}

/** Valores que enviaría el formulario con ese nombre. */
function submitted(container: HTMLElement, name: string): string[] {
    const form = container.querySelector('form')!

    return new FormData(form).getAll(name).map(String)
}

afterEach(() => {
    cleanup()
    resource.mockReset()
})

describe('selector de líneas', () => {
    it('ofrece las líneas por nombre, agrupadas por red, con las suscritas marcadas', () => {
        catalog([metro])

        render(<LinePicker selected={[6]} />)

        expect(screen.getByRole('group', { name: 'Líneas que quieres seguir' })).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Metro' })).toBeInTheDocument()
        expect(screen.getByRole('checkbox', { name: /L1.*Norte - Sur/ })).not.toBeChecked()
        expect(screen.getByRole('checkbox', { name: /L6.*Circular/ })).toBeChecked()
    })

    it('envía los identificadores de las líneas marcadas', async () => {
        const events = userEvent.setup()
        catalog([metro])

        const { container } = render(<form><LinePicker selected={[6]} /></form>)

        await events.click(screen.getByRole('checkbox', { name: /L1.*Norte - Sur/ }))

        expect(submitted(container, 'lines')).toEqual(['1', '6'])
    })

    it('conserva las líneas suscritas que ya no están en el catálogo', () => {
        catalog([metro])

        const { container } = render(<form><LinePicker selected={[6, 99]} /></form>)

        expect(submitted(container, 'lines')).toEqual(['6', '99'])
    })

    it('indica la carga del catálogo', () => {
        catalog(undefined, { loading: true })

        render(<LinePicker selected={[]} />)

        expect(screen.getByText('Cargando las líneas…')).toBeInTheDocument()
    })

    it.each([
        ['falla la carga', undefined, 'Sin conexión'],
        ['el catálogo está vacío', [] as TransportMap[], ''],
    ])('permite escribir los identificadores a mano cuando %s', (_name, data, error) => {
        catalog(data, { error })

        const { container } = render(<form><LinePicker selected={[3, 4]} /></form>)

        expect(screen.getByRole('alert')).toHaveTextContent(error || 'No hay líneas disponibles.')
        expect(screen.getByRole('textbox', { name: /IDs de líneas/ })).toHaveValue('3, 4')
        expect(submitted(container, 'lines')).toEqual(['3, 4'])
    })
})

describe('piezas de interfaz', () => {
    it.each([
        ['secundario por defecto', undefined, false, /secondary/],
        ['primario', 'primary' as const, false, /primary/],
        ['de peligro compacto', 'danger' as const, true, /danger.*compact/],
    ])('compone las clases de un botón %s', (_name, variant, compact, expected) => {
        expect(buttonClasses({ variant, compact })).toMatch(expected)
    })

    it('muestra un botón y un enlace con aspecto de botón', () => {
        render(
            <>
                <Button variant="primary" type="submit">Enviar</Button>
                <ButtonLink to="/cuenta">Cuenta</ButtonLink>
            </>,
        )

        expect(screen.getByRole('button', { name: 'Enviar' })).toHaveAttribute('type', 'submit')
        expect(screen.getByRole('link', { name: 'Cuenta' })).toHaveAttribute('href', '/cuenta')
    })

    it.each([
        ['con borde de peligro', { danger: true }, /danger/],
        ['estrecha', { narrow: true }, /narrow/],
        ['sin relleno', { flush: true }, /flush/],
    ])('da a una tarjeta el aspecto %s', (_name, props, expected) => {
        const { container } = render(<Card {...props}>Contenido</Card>)

        expect(container.firstElementChild?.className).toMatch(expected)
    })

    it.each(severityOrder)('rotula la gravedad %s con su palabra y su marca', severity => {
        const { container } = render(<SeverityBadge severity={severity} />)

        expect(container.querySelector('svg')).toHaveAttribute('aria-hidden', 'true')
        expect(container.textContent).not.toBe('')
    })

    it('muestra una etiqueta neutra y un estado de carga anunciado', () => {
        render(<><Badge>MVP</Badge><StatusBlock card>Cargando…</StatusBlock><StatusBlock>Otro</StatusBlock></>)

        expect(screen.getByText('MVP')).toBeInTheDocument()
        expect(screen.getByText('Cargando…')).toBeInTheDocument()
        expect(screen.getByText('Otro')).toBeInTheDocument()
    })
})
