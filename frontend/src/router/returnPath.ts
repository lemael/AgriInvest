import type { RouteLocationNormalizedLoaded } from 'vue-router'

/**
 * Page demandée avant la connexion, sinon l'accueil. Seul un chemin de l'application est accepté :
 * un lien piégé ne doit pas envoyer la personne vers un autre site.
 */
export function returnPath(route: RouteLocationNormalizedLoaded): string {
  const path = route.query.retour
  return typeof path === 'string' && /^\/(?![/\\])/.test(path) ? path : '/'
}
