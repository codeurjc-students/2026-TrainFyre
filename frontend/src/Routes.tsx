import { Navigate, Route, Routes, useParams } from 'react-router'

import { Heading } from './components/Heading'
import { Require } from './components/Require'
import { isUuid } from './model'
import { Access } from './pages/Access'
import { ConfirmEmail } from './pages/ConfirmEmail'
import { AdminUsers } from './pages/AdminUsers'
import { MapCreate } from './pages/admin/MapCreate'
import { MapDetail } from './pages/admin/MapDetail'
import { MapsAdmin } from './pages/admin/MapsAdmin'
import { SourcesAdmin } from './pages/admin/SourcesAdmin'
import { BoxGuide } from './pages/BoxGuide'
import { Home } from './pages/Home'
import { Statistics } from './pages/Statistics'
import { NotFound } from './pages/NotFound'
import { RecoverPassword } from './pages/RecoverPassword'
import { ResetPassword } from './pages/ResetPassword'
import { UserPage } from './pages/account/UserPage'
import { LegalNotice } from './pages/legal/LegalNotice'
import { Privacy } from './pages/legal/Privacy'
import { IncidenceEditor } from './pages/incidences/IncidenceEditor'
import { IncidenceList } from './pages/incidences/IncidenceList'
import { IncidencePage } from './pages/incidences/IncidencePage'

function NewIncidence() {
    return (
        <Require admin>
            <Heading title="Nueva incidencia">Publica una actualización de la red.</Heading>
            <IncidenceEditor />
        </Require>
    )
}

/** Route with an `:id` that must be a UUID; any other value is an address that does not exist. */
function WithUuid({ render }: { readonly render: (id: string) => React.ReactNode }) {
    const { id } = useParams()

    return id && isUuid(id) ? render(id) : <NotFound />
}

export function AppRoutes() {
    return (
        <Routes>
            <Route path="/" element={<Home />} />
            <Route path="/acceso" element={<Access />} />
            <Route path="/registro" element={<Access register />} />
            <Route path="/confirmar-correo" element={<ConfirmEmail />} />
            <Route path="/recuperar-contrasena" element={<RecoverPassword />} />
            <Route path="/nueva-contrasena" element={<ResetPassword />} />
            <Route path="/incidencias" element={<IncidenceList />} />
            <Route path="/estadisticas" element={<Statistics />} />
            <Route path="/incidencias/nueva" element={<NewIncidence />} />
            <Route
                path="/incidencias/:id"
                element={<WithUuid render={id => <IncidencePage id={id} edit={false} />} />}
            />
            <Route
                path="/incidencias/:id/editar"
                element={<WithUuid render={id => <Require admin><IncidencePage id={id} edit /></Require>} />}
            />
            <Route path="/insertar" element={<BoxGuide />} />
            <Route path="/privacidad" element={<Privacy />} />
            <Route path="/aviso-legal" element={<LegalNotice />} />
            <Route path="/cuenta" element={<Require><UserPage /></Require>} />
            {/* «Administración» is not a page itself: it leads to its first section. */}
            <Route path="/admin" element={<Navigate to="/admin/usuarios" replace />} />
            <Route path="/admin/usuarios" element={<Require admin><AdminUsers /></Require>} />
            <Route
                path="/admin/usuarios/:id"
                element={<WithUuid render={id => <Require admin><UserPage id={id} /></Require>} />}
            />
            <Route path="/admin/mapas" element={<Require admin><MapsAdmin /></Require>} />
            <Route path="/admin/mapas/nuevo" element={<Require admin><MapCreate /></Require>} />
            <Route
                path="/admin/mapas/:id"
                element={<WithUuid render={id => <Require admin><MapDetail id={id} /></Require>} />}
            />
            <Route path="/admin/fuentes" element={<Require admin><SourcesAdmin /></Require>} />
            <Route path="*" element={<NotFound />} />
        </Routes>
    )
}
