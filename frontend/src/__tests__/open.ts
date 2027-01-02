import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { afterEach, vi } from 'vitest'
import { createMemoryHistory } from 'vue-router'

import App from '@/App.vue'
import { createAppRouter } from '@/router'
import type { components } from '@/types/api'

type Account = components['schemas']['AccountSummary']
type Answer = (body: unknown, query: URLSearchParams) => Response | Promise<Response>

export const PASSWORD = 'un-mot-de-passe-solide'

let unmount = () => {}
afterEach(() => {
  unmount()
  vi.unstubAllGlobals()
})

export function json(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), { status })
}

export function problem(status: number, code: string, detail: string, errors?: object[]) {
  return json({ title: 'Erreur', status, code, detail, errors }, status)
}

/** Imite les routes du compte et des listes vides. `answers` en remplace ou en ajoute. */
export function fakeServer(role?: Account['role'], answers: Record<string, Answer> = {}) {
  const requests: { route: string; query: string; body: unknown }[] = []
  let account: Account | undefined = role && { id: '1', email: 'awa@example.com', role }
  const routes: Record<string, Answer> = {
    'GET /api/v1/auth/me': () =>
      account ? json(account) : problem(401, 'not-authenticated', 'Vous devez être connecté.'),
    'POST /api/v1/auth/register': (body) => {
      registered = (body as Account).role
      return json({ id: '1', ...(body as object) }, 201)
    },
    'POST /api/v1/auth/login': (body) => {
      const { email, password } = body as { email: string; password: string }
      if (password !== PASSWORD) {
        return problem(401, 'invalid-credentials', 'Adresse e-mail ou mot de passe incorrect.')
      }
      account = { id: '1', email, role: registered }
      return json(account)
    },
    'POST /api/v1/auth/logout': () => {
      account = undefined
      return new Response(null, { status: 204 })
    },
    'GET /api/v1/projects': () => json({ items: [], page: 0, size: 20, totalItems: 0 }),
    'GET /api/v1/investors/me/investment-requests': () =>
      json({ items: [], page: 0, size: 5, totalItems: 0 }),
    'GET /api/v1/companies/me': () =>
      problem(404, 'company-not-found', "Vous n'avez pas encore créé le profil."),
    'GET /api/v1/admin/companies': () => json({ items: [], page: 0, size: 20, totalItems: 0 }),
    ...answers,
  }
  let registered: Account['role'] = 'INVESTOR'
  vi.stubGlobal('fetch', async (request: Request) => {
    const { pathname, searchParams } = new URL(request.url)
    const route = `${request.method} ${pathname}`
    const text = await request.text()
    const body: unknown = text ? JSON.parse(text) : undefined
    requests.push({ route, query: searchParams.toString(), body })
    const answer = routes[route]
    if (!answer) throw new Error(`Route inattendue : ${route}`)
    return answer(body, searchParams)
  })
  return requests
}

/** Ouvre l'application à cette adresse, comme un navigateur. */
export async function open(path: string) {
  vi.stubGlobal('scrollTo', () => {})
  const history = createMemoryHistory()
  history.replace(path)
  const router = createAppRouter(history)
  const app = mount(App, {
    global: { plugins: [createPinia(), router] },
    attachTo: document.body,
  })
  unmount = () => app.unmount()
  await settle()
  return { app, router, path: () => router.currentRoute.value.fullPath }
}

/** Attend la fin des réponses, des changements de page et de l'affichage. */
export async function settle() {
  for (let turn = 0; turn < 3; turn++) {
    await flushPromises()
    await vi.dynamicImportSettled()
  }
}
