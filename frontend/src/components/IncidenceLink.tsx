import { Link } from 'react-router'

import { FROM_APP } from '../model'

import type { LinkProps } from 'react-router'

interface IncidenceLinkProps extends Omit<LinkProps, 'to' | 'state'> {
    readonly id: string
}

/** The link to an incidence, whose page can go back to the one with the link. */
export function IncidenceLink({ id, ...rest }: IncidenceLinkProps) {
    return <Link to={`/incidencias/${id}`} state={FROM_APP} {...rest} />
}
