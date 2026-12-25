import { Component, type ErrorInfo, type ReactNode } from 'react'

import { ErrorPage } from '../pages/ErrorPage'

interface ErrorBoundaryProps {
    readonly children: ReactNode
    /** What takes the place of the children when they fail; without it, the error page. */
    readonly fallback?: ReactNode
    readonly onError?: (error: Error) => void
}

interface ErrorBoundaryState {
    readonly error: Error | null
}

/** Prevents an unexpected failure of a page, or of a part of it, from leaving the application blank. */
export class ErrorBoundary extends Component<ErrorBoundaryProps, ErrorBoundaryState> {
    state: ErrorBoundaryState = { error: null }

    static getDerivedStateFromError(error: Error): ErrorBoundaryState {
        return { error }
    }

    componentDidCatch(error: Error, errorInfo: ErrorInfo) {
        // oxlint-disable-next-line no-console
        console.error('Error inesperado al renderizar la página.', error, errorInfo)
        this.props.onError?.(error)
    }

    render() {
        return this.state.error
            ? this.props.fallback ?? <ErrorPage />
            : this.props.children
    }
}
