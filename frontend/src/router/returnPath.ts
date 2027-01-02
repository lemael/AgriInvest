import type { RouteLocationNormalizedLoaded } from 'vue-router'

/**
 * Page à rouvrir après la connexion ou le profil, sinon `home`. Seul un chemin de l'application est accepté :
 * un lien piégé ne doit pas envoyer la personne vers un autre site.
 */
export function returnPath(route: RouteLocationNormalizedLoaded, home = '/'): string {
  const path = route.query.retour
  return typeof path === 'string' && /^\/(?![/\\])/.test(path) ? path : home
}
