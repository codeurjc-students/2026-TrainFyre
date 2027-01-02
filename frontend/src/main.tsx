import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'

import './styles/tokens.css'
import './styles/base.css'
import { ErrorBoundary } from './components/ErrorBoundary'
import { boxKindOf } from './model'
import { ErrorPage } from './pages/ErrorPage'

const container = document.querySelector('#root')

if (!container) throw new Error('No se encontró el elemento #root.')

const root = createRoot(container)

// The application is imported lazily to be able to show the startup errors (e.g. an invalid .env configuration) instead
// of a blank screen.
try {
    // A box of another web is a page of its own and does not download the rest of the site.
    const { default: App } = await (boxKindOf(location.pathname) ? import('./Box') : import('./App'))

    root.render(
        <StrictMode>
            <BrowserRouter>
                <ErrorBoundary>
                    <App />
                </ErrorBoundary>
            </BrowserRouter>
        </StrictMode>,
    )
} catch (error: unknown) {
    // oxlint-disable-next-line no-console
    console.error('No se pudo iniciar la aplicación.', error)
    root.render(
        <StrictMode>
            <ErrorPage />
        </StrictMode>,
    )
}
