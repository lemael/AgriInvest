import { api, send } from '@/services/api'
import type { components } from '@/types/api'

export type CompanyReview = components['schemas']['CompanyReview']
type Status = CompanyReview['verificationStatus']

/** État tel qu'écrit dans l'adresse de la page. Le premier est celui par défaut. */
export const reviewStates = {
  'a-verifier': { label: 'À vérifier', status: 'PENDING' },
  verifies: { label: 'Vérifiées', status: 'VERIFIED' },
  refuses: { label: 'Refusées', status: 'REJECTED' },
} satisfies Record<string, { label: string; status: Status }>
export type ReviewState = keyof typeof reviewStates

/** Une adresse peut être modifiée à la main. */
export function readState(value: unknown): ReviewState {
  return typeof value === 'string' && Object.hasOwn(reviewStates, value)
    ? (value as ReviewState)
    : 'a-verifier'
}

export function listCompanies(status: Status, page: { page: number; size: number }) {
  return send(api.GET('/api/v1/admin/companies', { params: { query: { status, ...page } } }))
}

export function readCompany(id: string) {
  return send(api.GET('/api/v1/admin/companies/{id}', { params: { path: { id } } }))
}

/* `version` est celle du dossier affiché : le backend refuse une décision sur un dossier qui a changé. */

export function approveCompany({ id, version }: CompanyReview) {
  return send(
    api.POST('/api/v1/admin/companies/{id}/approve', {
      params: { path: { id } },
      body: { version },
    }),
  )
}

export function rejectCompany({ id, version }: CompanyReview, reason: string) {
  return send(
    api.POST('/api/v1/admin/companies/{id}/reject', {
      params: { path: { id } },
      body: { version, reason },
    }),
  )
}
