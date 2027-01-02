import createClient from 'openapi-fetch'

import type { components, paths } from '@/types/api'

type Problem = components['schemas']['Problem']

const GENERIC_MESSAGE = 'Une erreur est survenue. Réessayez dans un instant.'

/** Erreurs détectées par Spring avant notre code : leur message est technique et en anglais. */
const TECHNICAL_CODES = new Set([
  'bad-request',
  'not-found',
  'method-not-allowed',
  'not-acceptable',
  'unsupported-media-type',
  'content-too-large',
])

/** Demande refusée ou impossible. `message` est en français et peut être affiché. */
export class ApiError extends Error {
  override readonly name = 'ApiError'

  constructor(
    /** 0 si le serveur n'a pas répondu. */
    readonly status: number,
    /** Code stable, à utiliser pour réagir à une erreur précise. */
    readonly code: string,
    message: string,
    /** Message de chaque champ invalide. */
    readonly fields: Record<string, string> = {},
  ) {
    super(message)
  }
}

/**
 * Client de l'API, avec ses adresses et ses types. À utiliser avec `send` :
 * `const project = await send(api.GET('/api/v1/projects/{id}', { params: { path: { id } } }))`
 */
export const api = createClient<paths>({ baseUrl: window.location.origin, fetch: exchange })

let signalSignedOut = () => {}

/** Appelle `listener` quand le serveur répond que la personne n'est pas connectée. */
export function onSignedOut(listener: () => void): void {
  signalSignedOut = listener
}

/** Renvoie le contenu de la réponse, ou lance une `ApiError`. */
export async function send<T>(
  call: Promise<{ data?: T; error?: unknown; response: Response }>,
): Promise<T> {
  const { data, error, response } = await call
  if (!response.ok) {
    const failure = toApiError(response.status, error)
    if (failure.code === 'not-authenticated') {
      signalSignedOut()
    }
    throw failure
  }
  return data as T
}

async function exchange(request: Request): Promise<Response> {
  if (request.method === 'GET') {
    return reach(request)
  }
  const copy = request.clone()
  const response = await reach(withCsrfToken(request))
  // Demande refusée avant d'être traitée : la renvoyer avec le nouveau jeton est sans danger.
  return (await hasExpiredToken(response)) ? reach(withCsrfToken(copy)) : response
}

async function reach(request: Request): Promise<Response> {
  try {
    return await fetch(request)
  } catch {
    throw new ApiError(
      0,
      'offline',
      'Connexion impossible. Vérifiez votre réseau, puis réessayez.',
    )
  }
}

/** Le serveur change le jeton à chaque connexion : toujours relire le cookie. */
function withCsrfToken(request: Request): Request {
  const token = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]+)/)?.[1]
  if (token) {
    request.headers.set('X-XSRF-TOKEN', token)
  }
  return request
}

async function hasExpiredToken(response: Response): Promise<boolean> {
  if (response.status !== 403) {
    return false
  }
  const body: unknown = await response
    .clone()
    .json()
    .catch(() => undefined)
  return isProblem(body) && body.code === 'invalid-csrf-token'
}

function toApiError(status: number, body: unknown): ApiError {
  if (!isProblem(body)) {
    return new ApiError(status, 'unexpected', GENERIC_MESSAGE)
  }
  const fields: Record<string, string> = {}
  for (const { field, message } of body.errors ?? []) {
    fields[field] ??= message
  }
  const message = TECHNICAL_CODES.has(body.code) ? GENERIC_MESSAGE : body.detail
  return new ApiError(status, body.code, message, fields)
}

function isProblem(body: unknown): body is Problem {
  return typeof body === 'object' && body !== null && 'code' in body && 'detail' in body
}
