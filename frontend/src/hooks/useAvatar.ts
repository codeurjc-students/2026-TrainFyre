import { useSyncExternalStore } from 'react'

import { api, getAvatarVersion, subscribeAvatar } from '../api'
import { blobToDataUrl } from '../lib/browser'
import { useResource } from './useResource'

/**
 * Loads the avatar of `id` (UUID or `me`) and exposes a URL ready for `<img>` (data URI, allowed by the CSP). It
 * reloads when any view uploads or deletes an avatar.
 */
export function useAvatar(id: string) {
    const version = useSyncExternalStore(subscribeAvatar, getAvatarVersion, getAvatarVersion)

    const resource = useResource(`avatar:${id}:${version}`, async signal => {
        const blob = await api.avatar(id, signal)

        return blob ? blobToDataUrl(blob) : undefined
    })

    return {
        url: resource.data,
        error: resource.error,
    }
}
