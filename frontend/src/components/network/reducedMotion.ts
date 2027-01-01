/** Whether the device asks for less motion, now. For what is moved without CSS, which `base.css` does not stop. */
export function reducedMotion(): boolean {
    return globalThis.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false
}
