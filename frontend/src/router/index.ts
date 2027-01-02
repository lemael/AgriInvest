import {
  createRouter,
  type RouteLocationNormalized,
  type RouteLocationRaw,
  type Router,
  type RouterHistory,
} from 'vue-router'

import ProjectsPage from '@/pages/ProjectsPage.vue'
import { onSignedOut } from '@/services/api'
import { type Account, useSession } from '@/stores/session'

/** Rubriques de la barre de navigation. */
export type Section = 'projects' | 'portfolio' | 'my-company' | 'verifications' | 'account'

/** Première page de chaque rôle. */
const homes: Record<Account['role'], RouteLocationRaw> = {
  INVESTOR: { name: 'projects' },
  COMPANY: { name: 'my-company' },
  ADMIN: { name: 'verifications' },
}

declare module 'vue-router' {
  interface RouteMeta {
    title: string
    /** Rubrique signalée dans la barre. Absente si la page n'appartient à aucune. */
    section?: Section
    /** `visitor` : avant la connexion. `everyone` : toujours. Sinon, il faut être connecté. */
    access?: 'visitor' | 'everyone'
    /** Réserve la page à ce rôle. */
    role?: Account['role']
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
        meta: { title: 'Projets à financer', section: 'projects', role: 'INVESTOR' },
      },
      {
        path: '/projets/:id',
        name: 'project',
        component: () => import('@/pages/ProjectPage.vue'),
        props: true,
        meta: { title: 'Projet', section: 'projects', role: 'INVESTOR' },
      },
      {
        path: '/projets/:id/investir',
        name: 'investment',
        component: () => import('@/pages/InvestPage.vue'),
        props: true,
        meta: { title: 'Investir', section: 'projects', role: 'INVESTOR' },
      },
      {
        path: '/entreprises/:id',
        name: 'company',
        component: () => import('@/pages/CompanyPage.vue'),
        meta: { title: 'Entreprise', section: 'projects', role: 'INVESTOR' },
      },
      {
        path: '/portefeuille',
        name: 'portfolio',
        component: () => import('@/pages/PortfolioPage.vue'),
        meta: { title: 'Mon portefeuille', section: 'portfolio', role: 'INVESTOR' },
      },
      {
        path: '/portefeuille/:requestId',
        name: 'payments',
        component: () => import('@/pages/PaymentsPage.vue'),
        props: true,
        meta: { title: 'Versements et remboursements', section: 'portfolio', role: 'INVESTOR' },
      },
      {
        path: '/entreprise',
        name: 'my-company',
        component: () => import('@/pages/MyCompanyPage.vue'),
        meta: { title: 'Mon entreprise', section: 'my-company', role: 'COMPANY' },
      },
      {
        path: '/entreprise/profil',
        name: 'company-profile',
        component: () => import('@/pages/CompanyProfilePage.vue'),
        meta: { title: "Profil de l'entreprise", section: 'my-company', role: 'COMPANY' },
      },
      {
        path: '/entreprise/projets',
        name: 'company-projects',
        component: () => import('@/pages/CompanyProjectsPage.vue'),
        meta: { title: 'Mes projets', section: 'my-company', role: 'COMPANY' },
      },
      {
        path: '/entreprise/projets/nouveau',
        name: 'new-project',
        component: () => import('@/pages/NewProjectPage.vue'),
        meta: { title: 'Créer un projet', section: 'my-company', role: 'COMPANY' },
      },
      {
        path: '/entreprise/projets/:id',
        name: 'company-project',
        component: () => import('@/pages/CompanyProjectPage.vue'),
        props: true,
        meta: { title: 'Projet', section: 'my-company', role: 'COMPANY' },
      },
      {
        path: '/entreprise/projets/:id/presentation',
        name: 'project-presentation',
        component: () => import('@/pages/ProjectPresentationPage.vue'),
        props: true,
        meta: { title: 'Titre et description', section: 'my-company', role: 'COMPANY' },
      },
      {
        path: '/entreprise/projets/:id/financement',
        name: 'project-funding',
        component: () => import('@/pages/ProjectFundingPage.vue'),
        props: true,
        meta: { title: 'Besoin de financement', section: 'my-company', role: 'COMPANY' },
      },
      {
        path: '/entreprise/projets/:id/publier',
        name: 'project-publication',
        component: () => import('@/pages/ProjectPublicationPage.vue'),
        props: true,
        meta: { title: 'Vérifiez avant de publier', section: 'my-company', role: 'COMPANY' },
      },
      {
        path: '/verifications',
        name: 'verifications',
        component: () => import('@/pages/VerificationsPage.vue'),
        meta: { title: 'Vérifications', section: 'verifications', role: 'ADMIN' },
      },
      {
        path: '/verifications/:id',
        name: 'verification',
        component: () => import('@/pages/VerificationPage.vue'),
        props: true,
        meta: { title: "Dossier d'une entreprise", section: 'verifications', role: 'ADMIN' },
      },
      {
        path: '/compte',
        name: 'account',
        component: () => import('@/pages/AccountPage.vue'),
        meta: { title: 'Mon compte', section: 'account' },
      },
      {
        path: '/compte/profil',
        name: 'investor-profile',
        component: () => import('@/pages/InvestorProfilePage.vue'),
        meta: { title: "Profil d'investisseur", section: 'account', role: 'INVESTOR' },
      },
      {
        path: '/connexion',
        name: 'login',
        component: () => import('@/pages/LoginPage.vue'),
        meta: { title: 'Connexion', access: 'visitor' },
      },
      {
        path: '/inscription',
        name: 'registration',
        component: () => import('@/pages/RegistrationPage.vue'),
        meta: { title: 'Créer un compte', access: 'visitor' },
      },
      {
        path: '/:unknown(.*)*',
        name: 'not-found',
        component: () => import('@/pages/NotFoundPage.vue'),
        meta: { title: 'Page introuvable', access: 'everyone' },
      },
    ],
    /** Le bouton « Retour » retrouve la position dans la page précédente. */
    scrollBehavior: (_to, _from, savedPosition) => savedPosition ?? { top: 0 },
  })

  router.beforeEach(async (to) => {
    const session = useSession()
    // Si le serveur ne répond pas, la page ne s'ouvre pas : App.vue propose de réessayer.
    await session.load()
    if (to.meta.access === 'everyone') return true
    if (!session.account) return to.meta.access === 'visitor' || signInThenReturnTo(to)
    if (to.meta.access === 'visitor') return '/'
    return !to.meta.role || to.meta.role === session.account.role || homes[session.account.role]
  })

  onSignedOut(() => {
    const session = useSession()
    if (!session.account) return
    session.expire()
    void router.push(signInThenReturnTo(router.currentRoute.value))
  })

  router.afterEach((to, _from, failure) => {
    if (!failure) {
      document.title = `${to.meta.title} – AgriInvest`
    }
  })
  return router
}

function signInThenReturnTo({ fullPath }: RouteLocationNormalized): RouteLocationRaw {
  return { name: 'login', query: fullPath === '/projets' ? {} : { retour: fullPath } }
}
