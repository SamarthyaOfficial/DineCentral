import { beforeEach } from 'vitest'

// Each test starts as a brand-new browser tab (the app keeps a login per tab in sessionStorage).
beforeEach(() => sessionStorage.clear())
