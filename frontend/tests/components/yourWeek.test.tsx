// @vitest-environment jsdom
import { cleanup, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { clearMapCache, clearStatisticsCache } from '../../src/api'
import { YourWeek } from '../../src/pages/account/YourWeek'
import { render } from './render'

const MAP_ID = '22222222-2222-4222-8222-222222222201'
const summary = { id: MAP_ID, provider: 'renfe', externalId: '10', name: 'Cercanías Madrid', timezone: 'Europe/Madrid', country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z' }
const line = (id: number) => ({ id, externalId: String(id), shortName: `C${id}`, longName: `C${id}: Atocha - Parla`, type: 'RAIL', color: '004B8D', textColor: 'FFFFFF' })

function punctuality(lineId: number, onTime: number, reliability: number) {
    const whole = {
        trips: 100, known: 100, onTime, cancelled: 0, onTimePercentage: onTime, meanLateness: 'PT10M', servicePercentage: 100, reliability,
        delays: { UP_TO_3: onTime, UP_TO_5: 0, UP_TO_10: 100 - onTime, UP_TO_15: 0, OVER_15: 0 },
        affected: { CRITICAL: 0, HIGH: 0, MODERATE: 0, LOW: 0, INFORMATIONAL: 0 },
    }

    return { mapId: MAP_ID, lineId, granularity: 'WEEK', periodStart: '2026-12-21', whole, byDayPart: { EARLY_MORNING: whole, MORNING: whole, AFTERNOON: whole, NIGHT: whole } }
}

/** What the server answers to each path; the ones that are not here fail. */
let answers: Record<string, unknown>
const requests: string[] = []

beforeEach(() => {
    vi.useFakeTimers({ now: new Date('2027-01-01T10:00:00'), toFake: ['Date'] })
    clearMapCache()
    clearStatisticsCache()
    requests.length = 0
    answers = {
        '/maps': { content: [summary], page: 0, hasNext: false },
        [`/maps/${MAP_ID}`]: { ...summary, lines: Array.from({ length: 12 }, (_, index) => line(index + 1)) },
        '/statistics/punctuality/lines': [punctuality(4, 80, 90), punctuality(7, 54, 77)],
        '/statistics/lines': [],
    }
    vi.stubGlobal('fetch', vi.fn(async (url: string) => {
        const { pathname, search } = new URL(url)
        const path = pathname.replace('/api/v2', '')

        requests.push(path + search)

        return path in answers
            ? new Response(JSON.stringify(answers[path]), { headers: { 'Content-Type': 'application/json' } })
            : new Response('{}', { status: 500, headers: { 'Content-Type': 'application/json' } })
    }))
})

afterEach(() => {
    cleanup()
    vi.useRealTimers()
    vi.unstubAllGlobals()
})

describe('«Tu semana»', () => {
    it('has the score of each followed line in the last whole week, the least reliable first, and leads to its statistics', async () => {
        render(<YourWeek lines={[4, 7, 7]} />)

        const rows = within(await screen.findByRole('list', { name: 'Tus líneas, de la menos a la más fiable' })).getAllByRole('listitem')

        expect(screen.getByText('Cómo fueron las líneas de tus alertas en la semana del 21 al 27 de diciembre de 2026.')).toBeInTheDocument()
        expect(rows.map(row => row.textContent)).toEqual([
            'C7Atocha - ParlaCercanías Madrid54\u00a0% a tiempo · 10 min de retraso medio77de 100Ver',
            'C4Atocha - ParlaCercanías Madrid80\u00a0% a tiempo · 10 min de retraso medio90de 100Ver',
        ])
        expect(screen.getByRole('link', { name: 'Ver las estadísticas de la línea C7 de Cercanías Madrid' }))
            .toHaveAttribute('href', `/estadisticas?mapa=${MAP_ID}&linea=7&periodo=semana&fecha=2026-12-21&vista=fiabilidad`)
        expect(requests.filter(path => path.startsWith('/statistics'))).toEqual([
            `/statistics/punctuality/lines?mapId=${MAP_ID}&granularity=WEEK&date=2026-12-21`,
            `/statistics/lines?mapId=${MAP_ID}&granularity=WEEK&date=2026-12-21`,
        ])
    })

    it('says that a line has no score, without a zero nor a bar', async () => {
        render(<YourWeek lines={[7, 1]} />)

        const [, row] = within(await screen.findByRole('list', { name: /Tus líneas/ })).getAllByRole('listitem')

        expect(row).toHaveTextContent('Sin nota: no se sabe cómo llegan sus trenes')
        expect(row).not.toHaveTextContent('de 100')
        expect(row.querySelector('[style*="width"]')).toBeNull()
    })

    it('shows the first ten lines and the rest when asked', async () => {
        const user = userEvent.setup()
        answers['/statistics/punctuality/lines'] = Array.from({ length: 12 }, (_, index) => punctuality(index + 1, 50, 50 + index))
        render(<YourWeek lines={Array.from({ length: 12 }, (_, index) => index + 1)} />)

        const list = await screen.findByRole('list', { name: /Tus líneas/ })
        expect(within(list).getAllByRole('listitem')).toHaveLength(10)

        await user.click(screen.getByRole('button', { name: 'Ver las 12 líneas' }))
        expect(within(list).getAllByRole('listitem')).toHaveLength(12)

        await user.click(screen.getByRole('button', { name: 'Ver solo las primeras' }))
        expect(within(list).getAllByRole('listitem')).toHaveLength(10)
    })

    it('says so if nothing is known of that week yet', async () => {
        answers['/statistics/punctuality/lines'] = []
        render(<YourWeek lines={[7]} />)

        expect(await screen.findByText('Todavía no hay datos de esa semana.')).toBeInTheDocument()
        expect(screen.queryByRole('list')).not.toBeInTheDocument()
    })

    it('offers to load it again if it fails, without breaking the rest of the account', async () => {
        const user = userEvent.setup()
        const found = answers['/statistics/lines']
        delete answers['/statistics/lines']
        render(<YourWeek lines={[7]} />)

        expect(screen.getByText('Cargando tu semana…')).toBeInTheDocument()
        const retry = await screen.findByRole('button', { name: 'Volver a cargar' })
        answers['/statistics/lines'] = found
        await user.click(retry)

        await waitFor(() => expect(screen.getByRole('list', { name: /Tus líneas/ })).toBeInTheDocument())
    })
})
