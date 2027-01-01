import { createRouter, type Router, type RouterHistory } from 'vue-router'

import ProjectsPage from '@/pages/ProjectsPage.vue'

/** Rubriques de la barre de navigation. */
export type Section = 'projects' | 'portfolio' | 'account'

declare module 'vue-router' {
  interface RouteMeta {
    title: string
    /** Rubrique signalée dans la barre. Absente si la page n'appartient à aucune. */
    section?: Section
  }
}

/** Seule la première page est chargée au démarrage. Les autres le sont à leur première ouverture. */
export function createAppRouter(history: RouterHistory): Router {
  const router = createRouter({
    history,
    routes: [
      { path: '/', redirect: '/projets' },
      {
        path: '/projets',
        name: 'projects',
        component: ProjectsPage,
        meta: { title: 'Projets à financer', section: 'projects' },
      },
      {
        path: '/entreprises/:id',
        name: 'company',
        component: () => import('@/pages/CompanyPage.vue'),
        meta: { title: 'Entreprise', section: 'projects' },
      },
      {
        path: '/portefeuille',
        name: 'portfolio',
        component: () => import('@/pages/PortfolioPage.vue'),
        meta: { title: 'Mon portefeuille', section: 'portfolio' },
      },
      {
        path: '/compte',
        name: 'account',
        component: () => import('@/pages/AccountPage.vue'),
        meta: { title: 'Mon compte', section: 'account' },
      },
      {
        path: '/:unknown(.*)*',
        name: 'not-found',
        component: () => import('@/pages/NotFoundPage.vue'),
        meta: { title: 'Page introuvable' },
      },
    ],
    /** Le bouton « Retour » retrouve la position dans la page précédente. */
    scrollBehavior: (_to, _from, savedPosition) => savedPosition ?? { top: 0 },
  })

  router.afterEach((to, _from, failure) => {
    if (!failure) {
      document.title = `${to.meta.title} – AgriInvest`
    }
  })
  return router
}
