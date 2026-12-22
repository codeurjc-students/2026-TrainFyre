import { useId, useState } from 'react'

/** What the things that open and close share: whether they are open, how to toggle them and the id of their panel. */
export function useDisclosure(initiallyOpen = false) {
    const [open, setOpen] = useState(initiallyOpen)
    const panelId = useId()

    return { open, panelId, toggle: () => setOpen(value => !value), close: () => setOpen(false) }
}
