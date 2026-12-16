import { useId, useState } from 'react'

/** Lo que comparten las cosas que se abren y se cierran: si están abiertas, cómo alternarlas y el id de su panel. */
export function useDisclosure(initiallyOpen = false) {
    const [open, setOpen] = useState(initiallyOpen)
    const panelId = useId()

    return { open, panelId, toggle: () => setOpen(value => !value), close: () => setOpen(false) }
}
