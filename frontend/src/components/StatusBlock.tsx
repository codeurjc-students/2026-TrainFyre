import { Card } from './ui/Card'

import type { ReactNode } from 'react'

interface StatusBlockProps {
    readonly children: ReactNode
    readonly card?: boolean
}

/** Estado de carga anunciado a lectores de pantalla. */
export function StatusBlock({ children, card = false }: StatusBlockProps) {
    const content = <output>{children}</output>

    return card ? <Card>{content}</Card> : content
}
