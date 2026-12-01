import { render as baseRender } from '@testing-library/react'
import { MemoryRouter } from 'react-router'

import type { RenderOptions } from '@testing-library/react'
import type { ReactElement } from 'react'

interface RouterRenderOptions extends Omit<RenderOptions, 'wrapper'> {
    /** Ruta inicial del enrutador de prueba. */
    readonly route?: string
}

/** `render` de Testing Library con un enrutador en memoria, para componentes que navegan. */
export function render(ui: ReactElement, { route = '/', ...options }: RouterRenderOptions = {}) {
    return baseRender(ui, {
        ...options,
        wrapper: ({ children }) => <MemoryRouter initialEntries={[route]}>{children}</MemoryRouter>,
    })
}
