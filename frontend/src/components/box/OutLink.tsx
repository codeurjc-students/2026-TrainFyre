import type { ReactNode } from 'react'

interface OutLinkProps {
    /** An address of this site. */
    readonly to: string
    readonly className?: string
    readonly children: ReactNode
}

/**
 * A link of a box to TrainFyre. It opens apart, so that the reader keeps the page that they were reading, and its
 * address is relative, so that it leads to the site that serves the box.
 */
export function OutLink({ to, className, children }: OutLinkProps) {
    return <a href={to} target="_blank" rel="noopener" className={className}>{children}<span className="sr-only"> (se abre en otra pestaña)</span></a>
}
