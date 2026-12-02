import { Link } from 'react-router'

import { buttonClasses } from './buttonClasses'

import type { ButtonHTMLAttributes, ReactNode } from 'react'
import type { LinkProps } from 'react-router'
import type { ButtonStyle } from './buttonClasses'

type ButtonProps = ButtonStyle & Omit<ButtonHTMLAttributes<HTMLButtonElement>, 'className'> & {
    readonly children: ReactNode
}

export function Button({ variant, compact, type = 'button', children, ...rest }: ButtonProps) {
    return (
        <button type={type} className={buttonClasses({ variant, compact })} {...rest}>
            {children}
        </button>
    )
}

type ButtonLinkProps = ButtonStyle & Omit<LinkProps, 'className'>

export function ButtonLink({ variant, compact, ...rest }: ButtonLinkProps) {
    return <Link className={buttonClasses({ variant, compact })} {...rest} />
}
