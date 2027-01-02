import { api, ApiError, send } from '@/services/api'

/** Demandes d'investissement de la personne. Sans profil d'investisseur, elle n'en a aucune. */
export async function readRequests(query: { page: number; size: number }) {
  try {
    return await send(api.GET('/api/v1/investors/me/investment-requests', { params: { query } }))
  } catch (error) {
    if (error instanceof ApiError && error.code === 'investor-not-found') {
      return { ...query, items: [], totalItems: 0 }
    }
    throw error
  }
}
