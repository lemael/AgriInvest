import { api, ApiError, send } from '@/services/api'
import type { components } from '@/types/api'

export type CompanyProfile = components['schemas']['CompanyProfile']
type Details = components['schemas']['CompanyDetails']

/** Profil de l'entreprise connectée, ou `null` si elle ne l'a pas encore rempli. */
export async function readCompanyProfile() {
  try {
    return await send(api.GET('/api/v1/companies/me'))
  } catch (error) {
    if (error instanceof ApiError && error.code === 'company-not-found') return null
    throw error
  }
}

export function saveCompanyProfile(details: Details, exists: boolean) {
  return exists
    ? send(api.PUT('/api/v1/companies/me', { body: details }))
    : send(api.POST('/api/v1/companies', { body: details }))
}
