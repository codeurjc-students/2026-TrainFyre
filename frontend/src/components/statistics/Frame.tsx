import { Card } from '../ui/Card'

import type { ReactNode } from 'react'

interface FrameProps {
    readonly title: string
    /** Sin marco ni título propios: dentro de una sección plegable, que ya los lleva. */
    readonly bare?: boolean
    readonly children: ReactNode
}

/** La tarjeta de una vista con su título; en una sección plegable va sin ella, para no anidar tarjetas. */
export function Frame({ title, bare = false, children }: FrameProps) {
    if (bare) return <div>{children}</div>

    return (
        <Card as="section">
            <h2>{title}</h2>
            {children}
        </Card>
    )
}
