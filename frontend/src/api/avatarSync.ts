/**
 * Shared signal of "the avatar has changed". It lets every view (header, account page) reload the image after it is
 * uploaded or deleted.
 */
let version = 0

const listeners = new Set<() => void>()

export const getAvatarVersion = () => version

export function subscribeAvatar(listener: () => void) {
    listeners.add(listener)

    return () => {
        listeners.delete(listener)
    }
}

export function avatarChanged() {
    version++

    for (const listener of listeners) listener()
}
