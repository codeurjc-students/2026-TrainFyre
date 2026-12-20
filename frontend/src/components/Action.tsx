import { useGuardedTask } from '../hooks/useGuardedTask'
import { Notice } from './Notice'
import { Button } from './ui/Button'

import type { ReactNode } from 'react'

interface ActionProps {
    readonly children: ReactNode
    readonly danger?: boolean
    readonly onClick: () => Promise<void>
}

export function Action({ children, danger = false, onClick }: ActionProps) {
    const { busy, error, run } = useGuardedTask()

    return (
        <div>
            <Button variant={danger ? 'danger' : 'secondary'} disabled={busy} aria-busy={busy} onClick={() => run(onClick)}>
                {busy ? 'Procesando…' : children}
            </Button>
            <Notice error>{error}</Notice>
        </div>
    )
}
