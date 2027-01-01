// @vitest-environment jsdom
import { cleanup, fireEvent, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { api } from '../../src/api'
import { LinePanel } from '../../src/components/network/LinePanel'
import { useResource } from '../../src/hooks/useResource'
import { LOCAL_ZONE } from '../../src/lib/browser'
import { lineStatuses } from '../../src/model'
import { IncidenceEditor } from '../../src/pages/incidences/IncidenceEditor'
import { IncidencePage } from '../../src/pages/incidences/IncidencePage'
import { IncidenceTable } from '../../src/pages/incidences/IncidenceTable'
import { render } from './render'

import type { Incidence, TransportMap } from '../../src/model'

vi.mock('../../src/hooks/useResource', () => ({ useResource: vi.fn() }))

function network(id: string, name: string, externalId: string, timezone: string): TransportMap {
    return {
        id, provider: 'seed', externalId, name, timezone, country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z',
        lines: [{ id: 1, externalId: '101', shortName: 'L1', longName: 'Línea 1: Norte - Sur', type: 'METRO', color: '004B8D', textColor: 'FFFFFF' }],
    }
}

const madrid = network('m1', 'Cercanías Madrid', '1', 'Europe/Madrid')
const subway = network('m2', 'Subway', '2', 'America/New_York')

const incidence: Incidence = {
    id: '00000000-0000-4000-8000-000000000001',
    affectedNetwork: { provider: 'seed', mapExternalId: '1', lineExternalIds: ['101'] },
    occurrence: { timestamp: '2026-12-25T09:00:00Z', duration: 'PT2H' },
    description: { name: 'Avería', summary: 'Tren averiado' },
    classification: { severity: 'HIGH', cause: 'OTHER' },
}

function provide(maps: TransportMap[] = [madrid], shown = incidence) {
    const answers: Record<string, unknown> = {
        [`incidence:${incidence.id}`]: shown,
        'map-summaries': [madrid, subway],
        [`map:${madrid.id}`]: madrid,
        [`map:${subway.id}`]: subway,
    }

    vi.mocked(useResource).mockImplementation(((key: string) => ({
        data: key.startsWith('network:') ? maps : answers[key],
        error: '',
        loading: false,
        reload: vi.fn(),
    })) as typeof useResource)
}

// Whoever looks at Madrid from the Canary Islands has the clock one hour behind.
beforeEach(() => {
    vi.stubEnv('TZ', 'Atlantic/Canary')
    provide()
})

afterEach(() => {
    cleanup()
    vi.useRealTimers()
    vi.restoreAllMocks()
    vi.unstubAllEnvs()
})

describe('the times of an incidence, seen from another zone', () => {
    it('are the ones of its network in the detail', () => {
        vi.useFakeTimers({ now: new Date('2026-12-25T10:00:00Z'), toFake: ['Date'] })
        render(<IncidencePage id={incidence.id} />)

        expect(screen.getByText('25 dic 2026, 10:00 (hora de Madrid)')).toBeInTheDocument()
        expect(screen.getByText('Hasta las 12:00 (hora de Madrid)')).toBeInTheDocument()
        expect(screen.getAllByRole('term').map(term => term.textContent)).toEqual(['Red', 'Causa', 'Desde', 'Hasta', 'Duración', 'Parte del mapa', 'Parte del día'])
        expect(screen.getByText('25 dic 2026, 12:00 (hora de Madrid)')).toBeInTheDocument()
    })

    it('tell which part of the map and of the day it takes, except for a notice', () => {
        vi.useFakeTimers({ now: new Date('2026-12-25T10:00:00Z'), toFake: ['Date'] })
        const { unmount } = render(<IncidencePage id={incidence.id} />)

        expect(screen.getByText('100 %: su única línea')).toBeInTheDocument()
        expect(screen.getByText('8 %: 2 h de hoy')).toBeInTheDocument()

        unmount()
        provide([madrid], { ...incidence, classification: { severity: 'INFORMATIONAL', cause: 'OTHER' } })
        render(<IncidencePage id={incidence.id} />)

        expect(screen.getAllByRole('term').map(term => term.textContent)).toEqual(['Red', 'Causa', 'Desde', 'Hasta', 'Duración'])
    })

    it('say nothing of the map nor of the day if neither is known', () => {
        vi.useFakeTimers({ now: new Date('2026-12-26T10:00:00Z'), toFake: ['Date'] })
        provide([])
        render(<IncidencePage id={incidence.id} />)

        expect(screen.queryByText('Parte del mapa')).not.toBeInTheDocument()
        expect(screen.queryByText('Parte del día')).not.toBeInTheDocument()
    })

    it('are the ones of its network in the list, and the ones of the device if there is no map', () => {
        const { rerender } = render(<IncidenceTable rows={[incidence]} total={1} filteredCount={1} page={0} lastPage={0} onPageChange={vi.fn()} maps={[madrid]} />)

        expect(screen.getByText('25 dic 2026, 10:00 (hora de Madrid)')).toBeInTheDocument()

        rerender(<IncidenceTable rows={[incidence]} total={1} filteredCount={1} page={0} lastPage={0} onPageChange={vi.fn()} maps={[]} />)

        expect(screen.getByText('25 dic 2026, 09:00 (hora de tu dispositivo)')).toBeInTheDocument()
    })

    it('are the ones of its network in the panel of a line', () => {
        const start = new Date(Date.now() - 60_000)
        const [status] = lineStatuses(madrid, [{ ...incidence, occurrence: { timestamp: start.toISOString(), duration: 'PT2H' } }], new Date())

        render(<LinePanel status={status} />)

        expect(screen.getByText(/^Hasta .*\(hora de Madrid\)$/)).toBeInTheDocument()
    })
})

describe('the text of an incidence', () => {
    it('can be followed to the page it links to', () => {
        const plan = 'https://www.renfe.com/es/es/avisos/plan-alternativo'
        provide([madrid], { ...incidence, description: { name: 'Plan alternativo', summary: `Consulte los horarios: ${plan}.` } })
        render(<IncidencePage id={incidence.id} />)

        const link = screen.getByRole('link', { name: plan })

        expect(link).toHaveAttribute('href', plan)
        expect(link).toHaveAttribute('rel', 'noreferrer noopener')
        expect(link.closest('p')).toHaveTextContent(`Consulte los horarios: ${plan}.`)
    })

    it('is limited in its form to what the server accepts', () => {
        render(<IncidenceEditor initial={incidence} />)

        expect(screen.getByRole('textbox', { name: 'Nombre' })).toHaveAttribute('maxlength', '255')
        expect(screen.getByRole('textbox', { name: 'Descripción' })).toHaveAttribute('maxlength', '2000')
    })
})

describe('an incidence whose end nobody has announced', () => {
    const openEnded: Incidence = { ...incidence, occurrence: { ...incidence.occurrence, openEnded: true } }

    beforeEach(() => vi.useFakeTimers({ now: new Date('2026-12-25T10:00:00Z'), toFake: ['Date'] }))

    it('says it in the detail, with how long it has been going on', () => {
        provide([madrid], openEnded)
        render(<IncidencePage id={incidence.id} />)

        // In the verdict and next to «Hasta».
        expect(screen.getAllByText('Sin fecha de fin prevista')).toHaveLength(2)
        expect(screen.getByText('En curso desde hoy')).toBeInTheDocument()
        expect(screen.queryByText(/^Hasta /)).not.toBeInTheDocument()
    })

    it('says it in the list and in the panel of a line', () => {
        const [status] = lineStatuses(madrid, [openEnded], new Date())

        render(<><IncidenceTable rows={[openEnded]} total={1} filteredCount={1} page={0} lastPage={0} onPageChange={vi.fn()} maps={[madrid]} /><LinePanel status={status} /></>)

        expect(screen.getAllByText('Sin fecha de fin prevista')).toHaveLength(2)
    })
})

describe('the time in the incidence form', () => {
    const field = () => screen.getByLabelText<HTMLInputElement>('Fecha y hora')

    async function chooseMap(name: string) {
        const user = userEvent.setup()

        await user.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await user.click(await screen.findByRole('option', { name: new RegExp(name) }))
    }

    it('is written and saved in the zone of the network that is being edited', async () => {
        const update = vi.spyOn(api, 'updateIncidence').mockResolvedValue(undefined)

        render(<IncidenceEditor initial={incidence} />)

        expect(field()).toHaveValue('2026-12-25T10:00')
        expect(field()).toHaveAccessibleDescription('Zona horaria del mapa: Europe/Madrid.')

        fireEvent.change(field(), { target: { value: '2026-12-25T11:30' } })
        await userEvent.setup().click(screen.getByRole('button', { name: 'Guardar incidencia' }))

        await waitFor(() => expect(update).toHaveBeenCalledWith(incidence.id, expect.objectContaining({
            occurrence: { timestamp: '2026-12-25T10:30:00.000Z', duration: 'PT2H' },
        })))
    })

    it('uses the zone of the device until a map is chosen, and then shows the same instant in the one of the map', async () => {
        vi.useFakeTimers({ now: new Date('2026-12-25T09:00:00Z'), toFake: ['Date'] })
        render(<IncidenceEditor />)

        expect(field()).toHaveValue('2026-12-25T09:00')
        expect(field()).toHaveAccessibleDescription(`Zona horaria de tu dispositivo: ${LOCAL_ZONE}.`)

        await chooseMap('Subway')

        expect(field()).toHaveValue('2026-12-25T04:00')
        expect(field()).toHaveAccessibleDescription('Zona horaria del mapa: America/New_York.')
    })

    it('keeps the time that was already typed when the map is chosen, because it is the one of the place', async () => {
        render(<IncidenceEditor />)
        fireEvent.change(field(), { target: { value: '2026-12-25T18:00' } })

        await chooseMap('Subway')

        expect(field()).toHaveValue('2026-12-25T18:00')
    })
})

describe('the duration of a notice in the form', () => {
    it('can be written, because a notice can apply to several days', async () => {
        const user = userEvent.setup()

        render(<IncidenceEditor initial={incidence} />)
        await user.selectOptions(screen.getByLabelText('Gravedad'), 'INFORMATIONAL')

        expect(screen.getByLabelText('Horas')).toBeEnabled()
        expect(screen.getByRole('checkbox', { name: 'Sin retraso / instantánea' })).toBeEnabled()
        expect(screen.getByRole('checkbox', { name: 'Sin retraso / instantánea' })).not.toBeChecked()
    })
})
