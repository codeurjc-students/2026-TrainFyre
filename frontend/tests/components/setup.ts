import '@testing-library/jest-dom/vitest'
import { configure } from '@testing-library/react'

// On a busy machine, what is waited for (a pause in the typing, the modules of the map) can take more than the usual second.
configure({ asyncUtilTimeout: 5000 })
