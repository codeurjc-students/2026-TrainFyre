import { useId } from 'react'

import { Heading } from '../../components/Heading'
import { Card } from '../../components/ui/Card'
import styles from './LegalPage.module.css'

import type { ReactNode } from 'react'

const CONTACT = 'privacidad@trainfyre.live'

interface LegalPageProps {
    readonly title: string
    readonly summary: string
    readonly children: ReactNode
}

/** A page to read: a single column of short sections, each one with its title. */
export function LegalPage({ title, summary, children }: LegalPageProps) {
    return (
        <div className={styles.page}>
            <Heading title={title}>{summary}</Heading>
            <Card>{children}</Card>
        </div>
    )
}

export function LegalSection({ title, children }: { readonly title: string, readonly children: ReactNode }) {
    const id = useId()

    return (
        <section className={styles.section} aria-labelledby={id}>
            <h2 id={id}>{title}</h2>
            {children}
        </section>
    )
}

/** Where to write about the data: the address is forwarded to the author. */
export function ContactLink() {
    return <a href={`mailto:${CONTACT}`}>{CONTACT}</a>
}
