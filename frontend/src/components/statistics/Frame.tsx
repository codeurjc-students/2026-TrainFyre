import { Card } from '../ui/Card'

import type { ReactNode } from 'react'

interface FrameProps {
    readonly title: string
    /** Without its own frame or title: inside a folding section, which already has them. */
    readonly bare?: boolean
    readonly children: ReactNode
}

/** The card of a view with its title; in a folding section it goes without it, so as not to nest cards. */
export function Frame({ title, bare = false, children }: FrameProps) {
    if (bare) return <div>{children}</div>

    return (
        <Card as="section">
            <h2>{title}</h2>
            {children}
        </Card>
    )
}
