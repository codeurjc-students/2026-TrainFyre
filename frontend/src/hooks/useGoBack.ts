import { useLocation, useNavigate } from 'react-router'

import { cameFromApp } from '../model'

interface GoBack {
    /** Whether there is a page of the app to go back to. */
    readonly fromApp: boolean
    /** Goes back as the button of the browser does, or to `fallback` if one arrived by a shared link. */
    readonly goBack: (fallback: string) => void
}

/** Going back to the page an incidence was opened from, which keeps its filters and its position. */
export function useGoBack(): GoBack {
    const navigate = useNavigate()
    const fromApp = cameFromApp(useLocation().state)

    function goBack(fallback: string) {
        if (fromApp) navigate(-1)
        else navigate(fallback)
    }

    return { fromApp, goBack }
}
