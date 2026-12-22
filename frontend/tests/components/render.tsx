import { render as baseRender } from '@testing-library/react'
import { MemoryRouter } from 'react-router'

import type { RenderOptions } from '@testing-library/react'
import type { ReactElement } from 'react'

interface RouterRenderOptions extends Omit<RenderOptions, 'wrapper'> {
    /** Initial route of the test router. */
    readonly route?: string
}

/** `render` of Testing Library with an in-memory router, for components that navigate. */
export function render(ui: ReactElement, { route = '/', ...options }: RouterRenderOptions = {}) {
    return baseRender(ui, {
        ...options,
        wrapper: ({ children }) => <MemoryRouter initialEntries={[route]}>{children}</MemoryRouter>,
    })
}
