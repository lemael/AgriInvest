// @vitest-environment node
import { execFileSync } from 'node:child_process'

import { it } from 'vitest'

/** Si ce test échoue, l'API a changé : lancer `npm run generate:api`, puis corriger les erreurs de types. */
it("les types correspondent à la documentation de l'API", () => {
  execFileSync(process.execPath, [
    'node_modules/openapi-typescript/bin/cli.js',
    '../backend/openapi.json',
    '--output',
    'src/types/api.ts',
    '--check',
  ])
}, 20_000)
