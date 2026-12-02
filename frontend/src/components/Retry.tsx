import { Notice } from './Notice'
import { Button } from './ui/Button'
import { Card } from './ui/Card'

interface RetryProps {
    readonly error: string
    readonly retry: () => void
}

export function Retry({ error, retry }: RetryProps) {
    return (
        <Card>
            <Notice error>{error}</Notice>
            <Button onClick={retry}>Volver a cargar</Button>
        </Card>
    )
}
