import type { components } from '@/types/api'

import { api, ApiError, send } from './api'

type Details = components['schemas']['InvestorDetails']

/** Profil de l'investisseur connecté, ou `null` s'il ne l'a pas encore rempli. */
export async function readInvestorProfile() {
  try {
    return await send(api.GET('/api/v1/investors/me'))
  } catch (error) {
    if (error instanceof ApiError && error.code === 'investor-not-found') return null
    throw error
  }
}

export function saveInvestorProfile(details: Details, exists: boolean) {
  return exists
    ? send(api.PUT('/api/v1/investors/me', { body: details }))
    : send(api.POST('/api/v1/investors', { body: details }))
}
