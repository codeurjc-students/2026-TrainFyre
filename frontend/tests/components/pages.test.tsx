// @vitest-environment jsdom
import { cleanup, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { getAuthState, publishSession, logout } from '../../src/api/session'
import { LOCAL_ZONE } from '../../src/lib/browser'
import { api, ApiError } from '../../src/api'
import { AdminUsers } from '../../src/pages/AdminUsers'
import { AccountForm } from '../../src/pages/account/AccountForm'
import { DeleteAccount } from '../../src/pages/account/DeleteAccount'
import { SubscriptionEditor } from '../../src/pages/account/SubscriptionEditor'
import { SubscriptionsSection } from '../../src/pages/account/SubscriptionsSection'
import { IncidenceEditor } from '../../src/pages/incidences/IncidenceEditor'
import { IncidencePage } from '../../src/pages/incidences/IncidencePage'
import { IncidenceList } from '../../src/pages/incidences/IncidenceList'
import { useIncidences } from '../../src/hooks/useIncidences'
import { useResource } from '../../src/hooks/useResource'
import { UserPage } from '../../src/pages/account/UserPage'
import { Access } from '../../src/pages/Access'
import { AppRoutes } from '../../src/Routes'
import { IncidenceFilters } from '../../src/pages/incidences/IncidenceFilters'
import { IncidenceTable } from '../../src/pages/incidences/IncidenceTable'
import { emptyFilters, MAX_ALERTS } from '../../src/model'

import type { Incidence, Subscription, UserDetails } from '../../src/model'
import { render } from './render'
import { incidenceStream, resourceData } from './resources'

vi.mock('../../src/hooks/useResource', () => ({
    useResource: vi.fn(),
}))
vi.mock('../../src/hooks/useIncidences', () => ({ useIncidences: vi.fn() }))

const resource = vi.mocked(useResource)
const id = '00000000-0000-4000-8000-000000000001'

const subscription: Subscription = {
    lines: [1, 2],
    startTime: '07:00',
    endTime: '09:00',
    // The zone of the viewer: this way the test does not depend on the time zone of the machine that runs it.
    zone: LOCAL_ZONE,
    daysOfTheWeek: ['MONDAY'],
    expiration: '2099-12-03T10:00:00Z',
}

const user: UserDetails = {
    email: 'pablo@trainfyre.test',
    roles: ['ADMIN'],
    alertSubscriptions: [subscription],
}

const incidence: Incidence = {
    id,
    affectedNetwork: { provider: 'renfe', mapExternalId: 'map-1', lineExternalIds: ['C4'] },
    occurrence: { timestamp: '2026-11-03T12:00:00Z', duration: 'PT15M' },
    description: { name: 'Mantenimiento', summary: 'Trabajos programados' },
    classification: { severity: 'LOW', cause: 'MAINTENANCE' },
}

beforeEach(() => {
    vi.mocked(useIncidences).mockReturnValue(incidenceStream())
    resource.mockImplementation(((key: string) => ({
        data: resourceData(key, undefined),
        error: '',
        loading: false,
        reload: vi.fn(),
    })) as typeof useResource)
})

afterEach(() => {
    cleanup()
    resource.mockReset()
    logout('')
    vi.restoreAllMocks()
})

/** Every resource returns `data`, except the catalogue of the network, which arrives empty. */
function loaded<T>(data: T) {
    resource.mockImplementation(((key: string) => ({
        data: resourceData(key, data),
        error: '',
        loading: false,
        reload: vi.fn(),
    })) as typeof useResource)
}

/** The catalogue has a single map, Metro, with a line. */
function withMetro() {
    const { lines, ...summary } = {
        id: '22222222-2222-4222-8222-222222222201', provider: 'seed', externalId: '1', name: 'Metro', timezone: 'Europe/Madrid',
        country: 'ES', website: null, lastUpdatedAt: '2026-10-02T00:00:00Z',
        lines: [{ id: 3, externalId: '103', shortName: 'L3', longName: 'Línea 3: Norte - Sur', type: 'METRO', color: 'FFD400', textColor: '000000' }],
    }
    const table: Record<string, unknown> = { 'map-summaries': [summary], [`map:${summary.id}`]: { ...summary, lines } }

    resource.mockImplementation(((key: string) => ({ data: table[key], error: '', loading: false, reload: vi.fn() })) as typeof useResource)
}

describe('account and administration pages', () => {
    it('renders administration and account forms', () => {
        loaded(user)
        render(<AdminUsers />)

        expect(screen.getByRole('heading', { name: 'Administrar usuarios' })).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Crear usuario' })).toBeInTheDocument()
        expect(screen.getByLabelText('UUID del usuario')).toBeInTheDocument()
    })

    it('renders edition, subscriptions and account deletion', () => {
        publishSession({
            id,
            token: 'token',
            deadline: Date.now() + 60_000,
            user,
        })
        loaded(user)

        render(
            <>
                <AccountForm id={id} own user={user} onSaved={() => {}} />
                <SubscriptionEditor initial={subscription} onSave={async () => {}} />
                <SubscriptionsSection id={id} user={user} onChanged={() => {}} />
                <DeleteAccount targetId={id} own={false} />
            </>,
        )

        expect(screen.getAllByRole('textbox')[0]).toHaveValue('pablo@trainfyre.test')
        expect(screen.getByRole('button', { name: 'Guardar alerta' })).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Eliminar esta cuenta' })).toBeInTheDocument()
        expect(screen.getByText('Línea 1')).toBeInTheDocument()
        expect(screen.getByText('Línea 2')).toBeInTheDocument()
        expect(screen.getAllByText(/Horas de tu zona horaria \(.+\)\. Para una franja nocturna, crea dos alertas: una hasta las 23:59 y otra, el día siguiente, desde las 00:00\./)).toHaveLength(2)
        expect(screen.queryByText(/backend compara las horas/)).not.toBeInTheDocument()
    })

    it('validates and submits the creation of users from administration', async () => {
        const user = userEvent.setup()
        const register = vi.spyOn(api, 'register').mockResolvedValue(id)
        render(<AdminUsers />)

        const fields = screen.getAllByRole('textbox')
        await user.type(fields[1], 'nuevo@trainfyre.test')
        await user.type(document.querySelector('input[name="password"]')!, 'contraseña-segura')
        await user.type(screen.getByLabelText('Repetir contraseña'), 'contraseña-segura')
        await user.click(screen.getByRole('button', { name: 'Crear usuario' }))

        await waitFor(() => expect(register).toHaveBeenCalledWith('nuevo@trainfyre.test', 'contraseña-segura'))
    })

    it('updates the account, shows the profile and runs the deletion', async () => {
        const userEventApi = userEvent.setup()
        const update = vi.spyOn(api, 'updateUser').mockResolvedValue(undefined)
        const remove = vi.spyOn(api, 'deleteUser').mockResolvedValue(undefined)
        publishSession({
            id,
            token: 'token',
            deadline: Date.now() + 60_000,
            user,
        })
        loaded(user)

        render(<UserPage />)

        expect(await screen.findByRole('heading', { name: 'Mi cuenta' })).toBeInTheDocument()
        expect(screen.getByRole('heading', { name: 'Avisos por correo' })).toBeInTheDocument()
        expect(screen.getByText(/te escribimos a pablo@trainfyre.test: al publicarse y cada vez que cambie/)).toBeInTheDocument()
        expect(screen.getByText('Tipo de cuenta: Administrador')).toBeInTheDocument()
        expect(screen.queryByText(/Identificador:/)).not.toBeInTheDocument()
        expect(screen.queryByText(/backend|API|UUID/)).not.toBeInTheDocument()
        expect(screen.queryByText(/aún no incluye el mapa/)).not.toBeInTheDocument()
        const email = screen.getByRole('textbox', { name: 'Correo electrónico' })
        await userEventApi.clear(email)
        await userEventApi.type(email, 'nuevo@trainfyre.test')
        await userEventApi.type(screen.getByLabelText('Contraseña actual'), 'la-de-siempre')
        await userEventApi.click(screen.getByRole('button', { name: 'Guardar cambios' }))

        await waitFor(() => expect(update).toHaveBeenCalled())
        expect(screen.getByText('Se eliminarán la cuenta, sus alertas y su foto. Esta acción no se puede deshacer.')).toBeInTheDocument()
        await userEventApi.type(screen.getByLabelText('Tu contraseña'), 'la-de-siempre')
        await userEventApi.dblClick(screen.getByRole('button', { name: 'Eliminar mi cuenta' }))
        await waitFor(() => expect(remove).toHaveBeenCalledWith(id, 'la-de-siempre'))
    })

    it('does not delete the account without its password', async () => {
        const events = userEvent.setup()
        const remove = vi.spyOn(api, 'deleteUser')
        render(<DeleteAccount targetId={id} own />)

        await events.dblClick(screen.getByRole('button', { name: 'Eliminar mi cuenta' }))

        expect(await screen.findByRole('alert')).toHaveTextContent('Escribe tu contraseña para eliminar la cuenta.')
        expect(screen.getByLabelText('Tu contraseña')).toHaveFocus()
        expect(remove).not.toHaveBeenCalled()
    })

    it('explains that the password is another and lets it be written again', async () => {
        const events = userEvent.setup()
        vi.spyOn(api, 'deleteUser').mockRejectedValue(new ApiError(403, 'La contraseña actual no es correcta.'))
        render(<DeleteAccount targetId={id} own />)

        await events.type(screen.getByLabelText('Tu contraseña'), 'otra{Enter}')
        await events.dblClick(screen.getByRole('button', { name: 'Eliminar mi cuenta' }))

        expect(await screen.findByRole('alert')).toHaveTextContent('La contraseña actual no es correcta.')
        expect(screen.getByLabelText('Tu contraseña')).toHaveValue('otra')
    })

    it('rejects saving an account without changes and a single press does not delete the account', async () => {
        const userEventApi = userEvent.setup()
        const remove = vi.spyOn(api, 'deleteUser')
        render(
            <>
                <AccountForm id={id} own={false} user={user} onSaved={() => {}} />
                <DeleteAccount targetId={id} own={false} />
            </>,
        )

        await userEventApi.type(screen.getByLabelText('Contraseña actual'), 'la-de-siempre')
        await userEventApi.click(screen.getByRole('button', { name: 'Guardar cambios' }))
        expect(await screen.findByRole('alert')).toHaveTextContent(/cambios/)
        await userEventApi.click(screen.getByRole('button', { name: 'Eliminar esta cuenta' }))
        expect(remove).not.toHaveBeenCalled()
    })

    it.each([
        ['confirmed', true, 'Alerta guardada. Te escribiremos si una incidencia le afecta en su horario.'],
        ['not confirmed', false, 'Alerta guardada. Confirma tu correo para recibir sus avisos.'],
    ])('on saving an alert with the email %s it says what will happen with its notices', async (_case, emailConfirmed, notice) => {
        const userEventApi = userEvent.setup()
        vi.spyOn(api, 'updateUser').mockResolvedValue(undefined)
        const owner = { ...user, alertSubscriptions: [], emailConfirmed }
        withMetro()
        render(<SubscriptionsSection id={id} user={owner} onChanged={() => {}} />)

        await userEventApi.click(screen.getByRole('combobox', { name: 'Mapa' }))
        await userEventApi.click(screen.getByRole('option', { name: /Metro/ }))
        await userEventApi.click(screen.getByRole('checkbox', { name: /Norte - Sur/ }))
        await userEventApi.click(screen.getByRole('button', { name: 'Añadir alerta' }))

        await waitFor(() => expect(getAuthState().notice).toBe(notice))
    })

    it('edits, deletes and rejects duplicate subscriptions', async () => {
        const userEventApi = userEvent.setup()
        const update = vi.spyOn(api, 'updateUser').mockResolvedValue(undefined)
        Element.prototype.scrollIntoView = vi.fn()
        loaded(user)
        render(<SubscriptionsSection id={id} user={user} onChanged={() => {}} />)

        await userEventApi.click(screen.getByRole('button', { name: 'Editar' }))
        await userEventApi.click(screen.getByRole('button', { name: 'Cancelar edición' }))
        await userEventApi.dblClick(screen.getByRole('button', { name: 'Eliminar' }))
        await waitFor(() => expect(update).toHaveBeenCalled())

        cleanup()
        const save = vi.fn(async () => {})
        render(<SubscriptionEditor initial={subscription} onSave={save} />)
        await userEventApi.click(screen.getByRole('button', { name: 'Quitar la línea #2' }))
        await userEventApi.click(screen.getByRole('button', { name: 'Guardar alerta' }))
        await waitFor(() => expect(save).toHaveBeenCalledWith(expect.objectContaining({ lines: [1] })))
    })

    it('says until when each alert notifies, and what happens if no date is chosen', () => {
        loaded(user)
        render(<SubscriptionsSection id={id} user={user} onChanged={() => {}} />)

        expect(screen.getByRole('heading', { name: 'Alertas (1)' })).toBeInTheDocument()
        expect(screen.getByText(/^Avisa hasta el 3 dic 2099, /)).toBeInTheDocument()
        expect(screen.getByLabelText('Dejar de avisarme el (opcional)')).toHaveAccessibleDescription(
            /^Si no eliges fecha, te avisaremos durante 30 días\. Después, la alerta se borra\./,
        )
    })

    it('with all the alerts of an account it asks to delete one before adding another, and they can still be edited', async () => {
        const events = userEvent.setup()
        const alerts = Array.from({ length: MAX_ALERTS }, (_, line) => ({ ...subscription, lines: [line + 1] }))
        Element.prototype.scrollIntoView = vi.fn()
        loaded(user)
        render(<SubscriptionsSection id={id} user={{ ...user, alertSubscriptions: alerts }} onChanged={() => {}} />)

        expect(screen.getByText('Ya tienes 20 alertas, el máximo de una cuenta. Para añadir otra, elimina antes una.')).toBeInTheDocument()
        expect(screen.queryByRole('button', { name: 'Añadir alerta' })).not.toBeInTheDocument()

        await events.click(screen.getAllByRole('button', { name: 'Editar' })[0])

        expect(screen.getByRole('button', { name: 'Guardar alerta' })).toBeInTheDocument()
    })

    it('deleting another alert does not lose the one that is being edited; deleting that one closes its form', async () => {
        const events = userEvent.setup()
        const other = { ...subscription, lines: [1] }
        vi.spyOn(api, 'updateUser').mockResolvedValue(undefined)
        Element.prototype.scrollIntoView = vi.fn()
        loaded(user)
        render(<SubscriptionsSection id={id} user={{ ...user, alertSubscriptions: [subscription, other] }} onChanged={() => {}} />)

        await events.click(screen.getAllByRole('button', { name: 'Editar' })[0])
        await events.dblClick(screen.getAllByRole('button', { name: 'Eliminar' })[1])
        await waitFor(() => expect(getAuthState().notice).toBe('Alerta eliminada.'))

        expect(screen.getByRole('button', { name: 'Cancelar edición' })).toBeInTheDocument()

        await events.dblClick(screen.getAllByRole('button', { name: 'Eliminar' })[0])

        await waitFor(() => expect(screen.queryByRole('button', { name: 'Cancelar edición' })).not.toBeInTheDocument())
    })

    it('if the account cannot be refreshed it says so and keeps what is typed', async () => {
        const events = userEvent.setup()
        const answer = { data: user, error: '', loading: false, reload: vi.fn(), refreshError: '' }
        publishSession({ id, token: 'token', deadline: Date.now() + 60_000, user })
        resource.mockImplementation(((key: string) => ({ ...answer, data: resourceData(key, user) })) as typeof useResource)
        const { rerender } = render(<UserPage />)

        expect(resource.mock.calls[0][2]).toEqual({ keepPrevious: true })

        await events.type(screen.getByLabelText('Contraseña actual'), 'la-de-siempre')
        resource.mockImplementation(((key: string) => ({ ...answer, data: resourceData(key, user), refreshError: key.startsWith('user:') ? 'Sin red.' : '' })) as typeof useResource)
        rerender(<UserPage />)

        expect(screen.getByText('Sin red.')).toBeInTheDocument()
        expect(screen.getByLabelText('Contraseña actual')).toHaveValue('la-de-siempre')
    })

    it('after saving the access data its form starts again, without the password', async () => {
        const events = userEvent.setup()
        vi.spyOn(api, 'updateUser').mockResolvedValue(undefined)
        publishSession({ id, token: 'token', deadline: Date.now() + 60_000, user })
        loaded(user)
        render(<UserPage id="00000000-0000-4000-8000-000000000002" />)

        const email = screen.getByRole('textbox', { name: 'Correo electrónico' })
        await events.clear(email)
        await events.type(email, 'nuevo@trainfyre.test')
        await events.type(screen.getByLabelText('Contraseña actual'), 'la-de-siempre')
        await events.click(screen.getByRole('button', { name: 'Guardar cambios' }))

        await waitFor(() => expect(screen.getByLabelText('Contraseña actual')).toHaveValue(''))
    })

    it('does not save an alert that is the same as another one', async () => {
        const userEventApi = userEvent.setup()
        const update = vi.spyOn(api, 'updateUser').mockResolvedValue(undefined)
        const other = { ...subscription, lines: [1] }
        Element.prototype.scrollIntoView = vi.fn()
        loaded(user)
        render(<SubscriptionsSection id={id} user={{ ...user, alertSubscriptions: [subscription, other] }} onChanged={() => {}} />)

        await userEventApi.click(screen.getAllByRole('button', { name: 'Editar' })[0])
        await userEventApi.click(screen.getByRole('button', { name: 'Quitar la línea #2' }))
        await userEventApi.click(screen.getByRole('button', { name: 'Guardar alerta' }))

        expect(screen.getByRole('heading', { name: 'Alerta de 1 línea' })).toBeInTheDocument()
        expect(await screen.findByText('Ya tienes una alerta igual.')).toBeInTheDocument()
        expect(update).not.toHaveBeenCalled()
    })

    it.each([
        ['own', 'me', true],
        ['of someone else', '00000000-0000-4000-8000-000000000002', false],
        ['own given by UUID', id, true],
    ])('the loader of an account %s %s the session', async (_name, userId, updatesSession) => {
        publishSession({ id, token: 'token', deadline: Date.now() + 60_000, user })
        const renamed = { ...user, email: 'renombrado@trainfyre.test' }
        vi.spyOn(api, 'user').mockResolvedValue(renamed)
        loaded(renamed)

        render(<UserPage id={userId} />)

        const load = resource.mock.calls[0][1]
        await expect(load(new AbortController().signal)).resolves.toBe(renamed)
        expect(getAuthState().session?.user.email).toBe(updatesSession ? 'renombrado@trainfyre.test' : 'pablo@trainfyre.test')
    })

    it('does not update the session if the load was cancelled', async () => {
        publishSession({ id, token: 'token', deadline: Date.now() + 60_000, user })
        vi.spyOn(api, 'user').mockResolvedValue({ ...user, email: 'renombrado@trainfyre.test' })
        loaded(user)

        render(<UserPage />)

        const controller = new AbortController()
        const pending = resource.mock.calls[0][1](controller.signal)
        controller.abort()
        await pending
        expect(getAuthState().session?.user.email).toBe('pablo@trainfyre.test')
    })

    it.each([
        ['the own account with alerts', 'me', user, 1],
        ['the own account without alerts', 'me', { ...user, alertSubscriptions: [] }, 0],
        ['the account of someone else', '00000000-0000-4000-8000-000000000002', user, 0],
    ])('shows how the followed lines were last week only in the own account: %s', (_name, shown, account, times) => {
        publishSession({ id, token: 'token', deadline: Date.now() + 60_000, user })
        loaded(account)

        render(<UserPage id={shown} />)

        expect(screen.queryAllByRole('heading', { name: 'Tu semana' })).toHaveLength(times)
    })

    it('shows profiles of others without the roles given', () => {
        const other = { ...user, email: 'otro@trainfyre.test', roles: undefined }
        publishSession({
            id,
            token: 'token',
            deadline: Date.now() + 60_000,
            user,
        })
        loaded(other)

        render(<UserPage id="00000000-0000-4000-8000-000000000002" />)

        expect(screen.getByRole('heading', { name: 'Cuenta de otro@trainfyre.test' })).toBeInTheDocument()
        expect(screen.getByText('Tipo de cuenta: Sin datos')).toBeInTheDocument()
        expect(screen.getByText('Identificador: 00000000-0000-4000-8000-000000000002')).toBeInTheDocument()
    })

    it('an account of someone else that does not exist leads back to users; the own one still offers to retry', () => {
        publishSession({ id, token: 'token', deadline: Date.now() + 60_000, user })
        resource.mockReturnValue({ data: undefined, error: 'No existe.', missing: true, loading: false, reload: vi.fn() })

        render(<UserPage id="00000000-0000-4000-8000-000000000002" />)
        expect(screen.getByRole('link', { name: 'Volver a usuarios' })).toHaveAttribute('href', '/admin/usuarios')

        cleanup()
        render(<UserPage />)
        expect(screen.getByRole('button', { name: 'Volver a cargar' })).toBeInTheDocument()
    })

    it.each([
        ['a new alert', undefined, '07:00', '09:00', null],
        ['an alert stored in minutes', subscription, '07:00', '09:00', null],
        ['an alert stored with seconds', { ...subscription, startTime: '07:00:30' }, '07:00:30', '09:00', '1'],
    ])('the times of %s are shown without seconds unless it has them', (_case, initial, start, end, step) => {
        loaded(user)
        render(<SubscriptionEditor initial={initial} onSave={async () => {}} />)

        expect(screen.getByLabelText('Desde las')).toHaveValue(start)
        expect(screen.getByLabelText('Desde las').getAttribute('step')).toBe(step)
        expect(screen.getByLabelText('Hasta las')).toHaveValue(end)
    })

    it('an alert of another time zone says which zone its times are from, in the list and on editing it', () => {
        const elsewhere: Subscription = { ...subscription, zone: 'Pacific/Chatham' }
        const owner = { ...user, alertSubscriptions: [elsewhere] }

        loaded(owner)
        render(<SubscriptionsSection id={id} user={owner} onChanged={() => {}} />)
        expect(screen.getByText('07:00 – 09:00 (hora de Pacific/Chatham)')).toBeInTheDocument()

        cleanup()
        render(<SubscriptionEditor initial={elsewhere} onSave={async () => {}} />)
        expect(screen.getByRole('group', { name: 'Franja horaria' }))
            .toHaveAccessibleDescription(/zona horaria de esta alerta \(Pacific\/Chatham\)/)
    })

    it('from and to form the time window, with the time zone as the explanation of the group', () => {
        loaded(user)
        render(<SubscriptionEditor onSave={async () => {}} />)

        const range = screen.getByRole('group', { name: 'Franja horaria' })

        expect(range).toHaveAccessibleDescription(/zona horaria .*Para una franja nocturna, crea dos alertas/)
        expect(within(range).getByLabelText('Desde las')).toBeInTheDocument()
        expect(within(range).getByLabelText('Hasta las')).toBeInTheDocument()
    })
})

describe('incidence pages', () => {
    it('renders list, editor and detail', () => {
        loaded([incidence])
        vi.mocked(useIncidences).mockReturnValue(incidenceStream({ rows: [incidence] }))

        render(
            <>
                <IncidenceList />
                <IncidenceEditor initial={incidence} />
            </>,
        )

        expect(screen.getByRole('heading', { name: 'Incidencias' })).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Guardar incidencia' })).toBeInTheDocument()
        expect(screen.getAllByText('Mantenimiento').length).toBeGreaterThan(0)

        cleanup()
        loaded(incidence)
        render(<IncidencePage id={id} />)

        expect(screen.getByRole('heading', { name: 'Qué está ocurriendo' })).toBeInTheDocument()
    })

    it('asks for the duration in hours and minutes, without technical formats, and the date up to the minute', () => {
        render(<IncidenceEditor initial={{ ...incidence, occurrence: { timestamp: '2026-11-03T12:00:00Z', duration: 'PT1H30M' } }} />)

        // Hours, minutes and «sin retraso» form a group with a name and its explanation.
        const duration = screen.getByRole('group', { name: 'Duración o retraso' })

        expect(duration).toHaveAccessibleDescription(/Para incidencias pasadas/)
        expect(within(duration).getByLabelText('Horas')).toHaveValue(1)
        expect(within(duration).getByLabelText('Minutos')).toHaveValue(30)
        expect(within(duration).getByRole('checkbox', { name: 'Sin retraso / instantánea' })).toBeInTheDocument()
        expect(screen.queryByText(/ISO|PT15M/)).not.toBeInTheDocument()
        expect(screen.getByLabelText('Fecha y hora')).not.toHaveAttribute('step')

        cleanup()
        render(<IncidenceEditor initial={{ ...incidence, occurrence: { timestamp: '2026-11-03T12:00:30Z', duration: 'PT15M' } }} />)

        // If the stored time has seconds, they are shown so as not to lose them on saving.
        expect(screen.getByLabelText('Fecha y hora')).toHaveAttribute('step', '1')
    })

    it('an incidence that does not exist offers to go back to the list instead of retrying', () => {
        resource.mockReturnValue({
            data: undefined,
            error: 'La incidencia no existe o ya no está disponible.',
            missing: true,
            loading: false,
            reload: vi.fn(),
        })

        render(<IncidencePage id={id} />)

        expect(screen.getByRole('heading', { level: 1, name: 'Incidencia' })).toBeInTheDocument()
        expect(screen.getByRole('alert')).toHaveTextContent('no existe')
        expect(screen.getByRole('link', { name: 'Ver todas las incidencias' })).toHaveAttribute('href', '/incidencias')
        expect(screen.queryByRole('button', { name: 'Volver a cargar' })).not.toBeInTheDocument()
    })

    it('shows the error state of the pages', () => {
        vi.mocked(useIncidences).mockReturnValue(incidenceStream({ error: 'No disponible' }))
        resource.mockReturnValue({
            data: undefined,
            error: 'No disponible',
            loading: false,
            reload: vi.fn(),
        })

        render(
            <>
                <IncidenceList />
                <IncidencePage id={id} />
            </>,
        )

        // The list of incidences also has the notice of the map catalogue of its filters.
        expect(screen.getAllByRole('alert')).toHaveLength(3)
        expect(screen.getAllByRole('button', { name: 'Volver a cargar' })).toHaveLength(2)
    })

    it('submits the creation of an incidence from the editor', async () => {
        const user = userEvent.setup()
        const create = vi.spyOn(api, 'createIncidence').mockResolvedValue(id)

        render(<IncidenceEditor />)

        await user.type(screen.getByRole('textbox', { name: 'Nombre' }), 'Nueva')
        await user.type(screen.getByRole('textbox', { name: 'Descripción' }), 'Descripción')
        await user.type(screen.getByRole('textbox', { name: 'Proveedor' }), 'renfe')
        await user.type(screen.getByRole('textbox', { name: 'ID externo del mapa' }), 'map-1')
        await user.type(screen.getByRole('textbox', { name: /IDs externos de líneas/ }), 'C4, C5')
        await user.click(screen.getByRole('button', { name: 'Crear incidencia' }))

        await waitFor(() => expect(create).toHaveBeenCalledWith(expect.objectContaining({
            affectedNetwork: { provider: 'renfe', mapExternalId: 'map-1', lineExternalIds: ['C4', 'C5'] },
        })))
    })

    it('submits the update of an incidence and lets destructive actions be cancelled', async () => {
        const userEventApi = userEvent.setup()
        const update = vi.spyOn(api, 'updateIncidence').mockResolvedValue(undefined)
        const remove = vi.spyOn(api, 'deleteIncidence')

        publishSession({
            id,
            token: 'token',
            deadline: Date.now() + 60_000,
            user,
        })
        loaded(incidence)
        render(<IncidencePage id={id} />)

        expect(screen.getByRole('button', { name: 'Eliminar' })).toBeInTheDocument()
        await userEventApi.click(screen.getByRole('button', { name: 'Eliminar' }))
        expect(remove).not.toHaveBeenCalled()

        cleanup()
        render(<IncidenceEditor initial={incidence} />)
        await userEventApi.clear(screen.getByRole('textbox', { name: 'Nombre' }))
        await userEventApi.type(screen.getByRole('textbox', { name: 'Nombre' }), 'Actualizada')
        await userEventApi.click(screen.getByRole('button', { name: 'Guardar incidencia' }))
        await waitFor(() => expect(update).toHaveBeenCalledWith(incidence.id, expect.anything()))
    })

    it('for an administrator, the main action of the list goes before the secondary ones', () => {
        publishSession({ id, token: 'token', deadline: Date.now() + 60_000, user })
        vi.mocked(useIncidences).mockReturnValue(incidenceStream({ rows: [incidence] }))

        render(<IncidenceList />)

        const actions = screen.getAllByRole('link', { name: 'Nueva incidencia' }).concat(screen.getAllByRole('button', { name: /Ver el historial|Actualizar/ }))
        const [create, ...secondary] = actions

        for (const other of secondary) {
            expect(create.compareDocumentPosition(other) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
        }
    })

    it('applies filters and shows more results in the list', async () => {
        const userEventApi = userEvent.setup()
        const many = Array.from({ length: 11 }, (_, index) => ({
            ...incidence,
            id: `00000000-0000-4000-8000-${String(index + 10).padStart(12, '0')}`,
        }))
        vi.mocked(useIncidences).mockReturnValue(incidenceStream({ rows: many }))

        render(<IncidenceList />)

        await userEventApi.click(screen.getByRole('button', { name: 'Ver el historial' }))
        await userEventApi.type(screen.getByRole('searchbox', { name: 'Buscar' }), 'Mantenimiento')
        await userEventApi.click(screen.getByRole('button', { name: 'Más resultados' }))
        expect(within(screen.getByRole('table')).getAllByRole('link')).toHaveLength(11)
        await userEventApi.click(screen.getByRole('button', { name: 'Limpiar filtros' }))
        expect(screen.getByRole('searchbox', { name: 'Buscar' })).toHaveValue('')
    })
})

describe('access and filter components', () => {
    it('shows the sign-up form and lets one go back to sign-in', () => {
        render(<Access register />)

        expect(screen.getByRole('heading', { name: 'Tu próximo viaje empieza aquí.' })).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Inicia sesión' })).toHaveAttribute('href', '/acceso')
        // It says that alerts arrive by email, and does not repeat the minimum that the bar already says.
        expect(screen.getByText('Crea una cuenta para elegir tus líneas y recibir avisos por correo cuando les afecte una incidencia.')).toBeInTheDocument()
        expect(screen.queryByText(/Entre 12/)).not.toBeInTheDocument()
        expect(screen.getByText('Como máximo 128 caracteres.')).toBeInTheDocument()
    })

    it('on signing up the password has its length bar, and on signing in it does not', () => {
        const { unmount } = render(<Access register />)

        expect(screen.getByRole('progressbar', { name: 'Longitud de contraseña' })).toHaveAttribute('max', '12')

        unmount()
        render(<Access />)

        expect(screen.queryByRole('progressbar')).not.toBeInTheDocument()
    })

    it('completes a sign-up and shows the later login error', async () => {
        const userEventApi = userEvent.setup()
        const register = vi.spyOn(api, 'register').mockResolvedValue(id)
        const token = btoa(JSON.stringify({
            sub: id,
            roles: ['USER'],
            exp: Math.floor(Date.now() / 1000) + 900,
        }))
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(new Response(JSON.stringify({
                accessToken: `header.${token}.signature`,
                tokenType: 'Bearer',
                expiresIn: 900,
            })))
            .mockResolvedValueOnce(new Response('{}', { status: 401 }))
        vi.stubGlobal('fetch', fetchMock)

        render(<Access register />)
        await userEventApi.type(screen.getByRole('textbox', { name: /Correo electrónico/ }), 'nuevo@trainfyre.test')
        await userEventApi.type(document.querySelector('input[name="password"]')!, 'contraseña-segura')
        await userEventApi.type(screen.getByLabelText('Repetir contraseña'), 'contraseña-segura')
        await userEventApi.click(screen.getByRole('button', { name: 'Crear cuenta y entrar' }))

        await waitFor(() => expect(register).toHaveBeenCalled())
        expect(await screen.findByText(/Cuenta creada, pero no se pudo iniciar sesión/)).toBeInTheDocument()
        expect(screen.getByText(/Tu cuenta ya está creada/)).toBeInTheDocument()
    })

    it('shows the restricted access for users without permissions', () => {
        publishSession({
            id,
            token: 'token',
            deadline: Date.now() + 60_000,
            user: { email: 'user@trainfyre.test', roles: ['USER'], alertSubscriptions: [] },
        })

        render(<Access />)

        expect(screen.getByRole('heading', { name: 'Ya has iniciado sesión' })).toBeInTheDocument()
        expect(screen.getByRole('link', { name: 'Ir a mi cuenta' })).toBeInTheDocument()
    })

    it('renders filters and an empty table', async () => {
        const onChange = vi.fn()
        const onClear = vi.fn()
        const user = userEvent.setup()

        loaded([])

        render(
            <>
                <IncidenceFilters filters={emptyFilters} onChange={onChange} onClear={onClear} />
                <IncidenceTable
                    rows={[]}
                    total={0}
                    filteredCount={0}
                    page={0}
                    lastPage={0}
                    onPageChange={vi.fn()}
                />
            </>,
        )

        await user.type(screen.getByRole('searchbox', { name: 'Buscar' }), 'texto')
        await user.click(screen.getByRole('button', { name: 'Limpiar filtros' }))
        expect(onChange).toHaveBeenCalledWith('text', 't')
        expect(onClear).toHaveBeenCalled()
        expect(screen.getByRole('heading', { name: 'No hay incidencias para esta consulta' })).toBeInTheDocument()
    })

    it('resolves valid dynamic routes', () => {
        publishSession({
            id,
            token: 'token',
            deadline: Date.now() + 60_000,
            user,
        })
        loaded(incidence)
        render(<AppRoutes />, { route: `/incidencias/${id}` })
        render(<AppRoutes />, { route: `/incidencias/${id}/editar` })

        expect(screen.getByRole('heading', { name: 'Qué está ocurriendo' })).toBeInTheDocument()
        expect(screen.getByRole('button', { name: 'Guardar incidencia' })).toBeInTheDocument()

        cleanup()
        loaded(user)
        render(<AppRoutes />, { route: `/admin/usuarios/${id}` })
        expect(screen.getByRole('heading', { name: 'Mi cuenta' })).toBeInTheDocument()
    })
})
