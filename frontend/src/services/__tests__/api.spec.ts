import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { api, ApiError, send } from '@/services/api'

const fetchMock = vi.fn<(request: Request) => Promise<Response>>()
const account = { id: '1', email: 'awa@example.com', role: 'INVESTOR' }

beforeEach(() => vi.stubGlobal('fetch', fetchMock))
afterEach(() => {
  vi.unstubAllGlobals()
  fetchMock.mockReset()
  document.cookie = 'XSRF-TOKEN=; max-age=0'
})

function json(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': status < 400 ? 'application/json' : 'application/problem+json' },
  })
}

function problem(status: number, code: string, detail: string, more = {}) {
  return json({ title: 'Erreur', status, code, detail, ...more }, status)
}

async function failure(call: Promise<unknown>): Promise<ApiError> {
  const error = await call.then(
    () => undefined,
    (reason: unknown) => reason,
  )
  expect(error).toBeInstanceOf(ApiError)
  return error as ApiError
}

const me = () => send(api.GET('/api/v1/auth/me'))
const login = () =>
  send(api.POST('/api/v1/auth/login', { body: { email: 'awa@example.com', password: 'secret' } }))

describe('envoi', () => {
  it('renvoie le contenu de la réponse', async () => {
    fetchMock.mockResolvedValue(json(account))

    expect(await me()).toEqual(account)
    expect(fetchMock.mock.calls[0]![0].url).toBe(`${location.origin}/api/v1/auth/me`)
  })

  it('accepte une réponse sans contenu', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }))

    expect(await send(api.POST('/api/v1/auth/logout'))).toBeUndefined()
  })
})

describe('jeton CSRF', () => {
  it('accompagne chaque modification', async () => {
    document.cookie = 'XSRF-TOKEN=jeton'
    fetchMock.mockResolvedValue(json(account))

    await login()

    expect(fetchMock.mock.calls[0]![0].headers.get('X-XSRF-TOKEN')).toBe('jeton')
  })

  it("n'accompagne pas une lecture", async () => {
    document.cookie = 'XSRF-TOKEN=jeton'
    fetchMock.mockResolvedValue(json(account))

    await me()

    expect(fetchMock.mock.calls[0]![0].headers.has('X-XSRF-TOKEN')).toBe(false)
  })

  it("s'il a expiré, renvoie une fois la demande avec le nouveau", async () => {
    document.cookie = 'XSRF-TOKEN=ancien'
    fetchMock.mockImplementationOnce(async () => {
      document.cookie = 'XSRF-TOKEN=nouveau'
      return problem(403, 'invalid-csrf-token', 'La page a expiré.')
    })
    fetchMock.mockResolvedValueOnce(json(account))

    expect(await login()).toEqual(account)

    const second = fetchMock.mock.calls[1]![0]
    expect(second.headers.get('X-XSRF-TOKEN')).toBe('nouveau')
    expect(await second.json()).toEqual({ email: 'awa@example.com', password: 'secret' })
  })

  it('ne renvoie la demande qu’une fois', async () => {
    fetchMock.mockImplementation(async () =>
      problem(403, 'invalid-csrf-token', 'La page a expiré.'),
    )

    expect((await failure(login())).code).toBe('invalid-csrf-token')
    expect(fetchMock).toHaveBeenCalledTimes(2)
  })
})

describe('erreurs', () => {
  it("garde le code et le message de l'API, sans renvoyer la demande", async () => {
    fetchMock.mockResolvedValue(problem(403, 'access-denied', "Vous n'avez pas accès."))

    const error = await failure(login())

    expect(error).toMatchObject({
      status: 403,
      code: 'access-denied',
      message: "Vous n'avez pas accès.",
      fields: {},
    })
    expect(fetchMock).toHaveBeenCalledTimes(1)
  })

  it('donne le premier message de chaque champ invalide', async () => {
    const errors = [
      { field: 'email', message: 'Adresse invalide.' },
      { field: 'email', message: 'Adresse trop longue.' },
      { field: 'password', message: 'Trop court.' },
    ]
    fetchMock.mockResolvedValue(problem(400, 'validation-failed', 'Invalide.', { errors }))

    expect((await failure(login())).fields).toEqual({
      email: 'Adresse invalide.',
      password: 'Trop court.',
    })
  })

  it('remplace les messages techniques en anglais', async () => {
    fetchMock.mockResolvedValue(problem(400, 'bad-request', 'Failed to read request'))

    expect(await failure(login())).toMatchObject({
      code: 'bad-request',
      message: 'Une erreur est survenue. Réessayez dans un instant.',
    })
  })

  it("comprend une erreur qui ne vient pas de l'API", async () => {
    fetchMock.mockResolvedValue(new Response('<html>Bad Gateway</html>', { status: 502 }))

    expect(await failure(me())).toMatchObject({
      status: 502,
      code: 'unexpected',
      message: 'Une erreur est survenue. Réessayez dans un instant.',
    })
  })

  it('signale une connexion coupée', async () => {
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'))

    expect(await failure(me())).toMatchObject({
      status: 0,
      code: 'offline',
      message: 'Connexion impossible. Vérifiez votre réseau, puis réessayez.',
    })
  })
})
