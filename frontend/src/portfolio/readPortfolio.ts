import { api, ApiError, send } from '@/services/api'

/** Totaux du portefeuille, ou `null` si la personne n'a encore rien prêté. */
export async function readPortfolio() {
  try {
    const portfolio = await send(api.GET('/api/v1/investors/me/portfolio'))
    return portfolio.investmentCount > 0 ? portfolio : null
  } catch (error) {
    // Sans profil d'investisseur, aucune demande n'a pu être envoyée.
    if (error instanceof ApiError && error.code === 'investor-not-found') return null
    throw error
  }
}
