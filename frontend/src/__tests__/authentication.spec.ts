import type { VueWrapper } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'

import { api, send } from '@/services/api'

import { fakeServer, json, open, PASSWORD, problem, settle } from './open'

const LOGIN = 'POST /api/v1/auth/login'
const REGISTER = 'POST /api/v1/auth/register'

function field(app: VueWrapper, name: string) {
  const label = app.findAll('label').find((candidate) => candidate.text() === name)
  if (!label) throw new Error(`Champ absent : ${name}`)
  return label.attributes('for')
    ? app.get(`[id="${label.attributes('for')}"]`)
    : label.get('input')
}

async function signIn(app: VueWrapper, password = PASSWORD) {
  await field(app, 'Adresse e-mail').setValue('awa@example.com')
  await field(app, 'Mot de passe').setValue(password)
  await app.get('form').trigger('submit')
  await settle()
}

describe('accès aux pages', () => {
  it("demande de se connecter, puis ouvre l'application sur les projets", async () => {
    fakeServer()
    const { app, path } = await open('/')

    expect(path()).toBe('/connexion')
    expect(app.get('h1').text()).toBe('Connexion')
    expect(app.find('nav').exists()).toBe(false)

    await signIn(app)

    expect(path()).toBe('/projets')
    expect(app.findAll('nav a')).toHaveLength(3)
  })

  it('revient à la page demandée après la connexion', async () => {
    fakeServer()
    const { app, path } = await open('/entreprises/42')

    expect(path()).toBe('/connexion?retour=/entreprises/42')
    await signIn(app)

    expect(path()).toBe('/entreprises/42')
  })

  it.each(['//pirate.example', 'https://pirate.example', 'projets'])(
    "ne suit pas l'adresse de retour « %s »",
    async (target) => {
      fakeServer()
      const { app, path } = await open(`/connexion?retour=${encodeURIComponent(target)}`)

      await signIn(app)

      expect(path()).toBe('/projets')
    },
  )

  it.each(['/connexion', '/inscription'])('« %s » ne sert plus une fois connecté', async (page) => {
    fakeServer('INVESTOR')

    expect((await open(page)).path()).toBe('/projets')
  })

  it.each(['COMPANY', 'ADMIN'] as const)(
    'le rôle %s ne voit pas les pages des investisseurs',
    async (role) => {
      fakeServer(role)
      const { app, router, path } = await open('/')

      expect(path()).toBe('/compte')
      expect(app.findAll('nav a').map((link) => link.text())).toEqual(['Compte'])
      for (const page of ['/projets', '/portefeuille', '/entreprises/42']) {
        await router.push(page)
        expect(path()).toBe('/compte')
      }
    },
  )

  it('une adresse inconnue reste expliquée sans connexion', async () => {
    fakeServer()

    expect((await open('/inconnue')).app.get('h1').text()).toBe('Page introuvable')
  })

  it('ne demande le compte au serveur qu’une fois', async () => {
    const requests = fakeServer('INVESTOR')
    const { router } = await open('/projets')
    await router.push('/portefeuille')

    expect(requests.filter(({ route }) => route === 'GET /api/v1/auth/me')).toHaveLength(1)
  })

  it('propose de réessayer si le serveur ne répond pas', async () => {
    fakeServer(undefined, {
      'GET /api/v1/auth/me': () => Promise.reject(new TypeError('Failed to fetch')),
    })
    const { app } = await open('/projets')

    expect(app.get('[role=alert]').text()).toContain('Connexion impossible.')
    expect(app.get('main a').text()).toBe('Réessayer')
    expect(app.get('main a').attributes('href')).toBe('')
  })

  it('indique que la page charge', async () => {
    fakeServer(undefined, { 'GET /api/v1/auth/me': () => new Promise(() => {}) })
    const opening = open('/projets')
    await settle()

    expect(document.querySelector('main [role=status]')?.textContent).toContain('Chargement')
    void opening
  })
})

describe('connexion', () => {
  it('explique un refus et permet de recommencer', async () => {
    fakeServer()
    const { app, path } = await open('/connexion')

    await signIn(app, 'mauvais')

    expect(app.get('[role=alert]').text()).toContain('Adresse e-mail ou mot de passe incorrect.')
    expect(path()).toBe('/connexion')

    await signIn(app)

    expect(path()).toBe('/projets')
  })

  it("n'envoie la demande qu'une fois", async () => {
    const requests = fakeServer(undefined, { [LOGIN]: () => new Promise(() => {}) })
    const { app } = await open('/connexion')

    await signIn(app)
    await app.get('form').trigger('submit')
    await settle()

    expect(requests.filter(({ route }) => route === LOGIN)).toHaveLength(1)
    expect(app.get('button[type=submit]').attributes('aria-busy')).toBe('true')
  })

  it('aide le téléphone à remplir les champs', async () => {
    fakeServer()
    const { app } = await open('/connexion')

    expect(field(app, 'Adresse e-mail').attributes()).toMatchObject({
      type: 'email',
      autocomplete: 'username',
    })
    expect(field(app, 'Mot de passe').attributes()).toMatchObject({
      type: 'password',
      autocomplete: 'current-password',
    })
  })

  it('peut montrer le mot de passe', async () => {
    fakeServer()
    const { app } = await open('/connexion')

    await field(app, 'Afficher le mot de passe').setValue(true)

    expect(field(app, 'Mot de passe').attributes('type')).toBe('text')
  })
})

describe('inscription', () => {
  async function fill(app: VueWrapper, choice: string) {
    await field(app, choice).setValue(true)
    await signIn(app)
  }

  it.each([
    ['Je veux investir', 'INVESTOR', '/projets'],
    ['Je cherche un financement', 'COMPANY', '/compte'],
  ])('« %s » crée un compte %s, le connecte et ouvre %s', async (choice, role, home) => {
    const requests = fakeServer()
    const { app, path } = await open('/inscription')
    expect(app.get('h1').text()).toBe('Créer un compte')

    await fill(app, choice)

    expect(requests.find(({ route }) => route === REGISTER)?.body).toEqual({
      email: 'awa@example.com',
      password: PASSWORD,
      role,
    })
    expect(path()).toBe(home)
  })

  it('ne choisit pas le type de compte à la place de la personne', async () => {
    fakeServer()
    const { app } = await open('/inscription')

    const choices = app.findAll<HTMLInputElement>('fieldset input[type=radio]')
    expect(choices.map((choice) => choice.element.checked)).toEqual([false, false])
    expect(choices.every((choice) => choice.element.required)).toBe(true)
  })

  it('affiche chaque erreur près de son champ et y place le curseur', async () => {
    fakeServer(undefined, {
      [REGISTER]: () =>
        problem(400, 'validation-failed', 'Certaines informations sont invalides.', [
          { field: 'password', message: 'Trop court.' },
        ]),
    })
    const { app } = await open('/inscription')

    await fill(app, 'Je veux investir')

    const password = field(app, 'Mot de passe')
    expect(password.attributes('aria-invalid')).toBe('true')
    expect(app.text()).toContain('Trop court.')
    expect(app.find('[role=alert]').exists()).toBe(false)
    expect(document.activeElement).toBe(password.element)
  })

  it('signale une adresse déjà utilisée sur son champ', async () => {
    fakeServer(undefined, {
      [REGISTER]: () => problem(409, 'email-already-used', 'Cette adresse est déjà utilisée.'),
    })
    const { app } = await open('/inscription')

    await fill(app, 'Je veux investir')

    expect(field(app, 'Adresse e-mail').attributes('aria-invalid')).toBe('true')
    expect(app.text()).toContain('Cette adresse est déjà utilisée.')
  })

  it('si le compte est créé mais pas connecté, invite à se connecter', async () => {
    fakeServer(undefined, {
      [LOGIN]: () => Promise.reject(new TypeError('Failed to fetch')),
    })
    const { app, path } = await open('/inscription')

    await fill(app, 'Je veux investir')

    expect(path()).toBe('/connexion')
  })

  it('garde la page demandée en passant de la connexion à l’inscription', async () => {
    fakeServer()
    const { app, path } = await open('/entreprises/42')

    await app.get('main a').trigger('click')
    await settle()
    expect(path()).toBe('/inscription?retour=/entreprises/42')
    await fill(app, 'Je veux investir')

    expect(path()).toBe('/entreprises/42')
  })
})

describe('session', () => {
  it('se termine avec le bouton du compte', async () => {
    const requests = fakeServer('COMPANY')
    const { app, router, path } = await open('/compte')
    expect(app.get('main').text()).toContain('awa@example.com')
    expect(app.get('main').text()).toContain('Entreprise')

    await app.get('main button').trigger('click')
    await settle()

    expect(requests.at(-1)?.route).toBe('POST /api/v1/auth/logout')
    expect(path()).toBe('/connexion')
    await router.push('/compte')
    expect(path()).toBe('/connexion?retour=/compte')
  })

  it('reste ouverte si la déconnexion échoue', async () => {
    fakeServer('INVESTOR', {
      'POST /api/v1/auth/logout': () => Promise.reject(new TypeError('Failed to fetch')),
    })
    const { app, path } = await open('/compte')

    await app.get('main button').trigger('click')
    await settle()

    expect(path()).toBe('/compte')
    expect(app.get('[role=alert]').text()).toContain('Connexion impossible.')
  })

  it('si elle expire, demande de se reconnecter puis revient à la page', async () => {
    fakeServer('INVESTOR', {
      'GET /api/v1/investors/me/portfolio': () =>
        problem(401, 'not-authenticated', 'Vous devez être connecté.'),
    })
    const { app, path } = await open('/portefeuille')

    await send(api.GET('/api/v1/investors/me/portfolio')).catch(() => {})
    await settle()

    expect(path()).toBe('/connexion?retour=/portefeuille')
    expect(app.get('[role=status]').text()).toBe('Votre session a expiré. Reconnectez-vous.')

    await signIn(app)
    expect(path()).toBe('/portefeuille')
  })

  it("n'annonce pas de session expirée à un nouveau visiteur", async () => {
    fakeServer()

    expect((await open('/')).app.text()).not.toContain('expiré')
  })

  it('un autre refus ne déconnecte pas', async () => {
    fakeServer('INVESTOR', { 'GET /api/v1/animal-species': () => json({}, 500) })
    const { path } = await open('/portefeuille')

    await send(api.GET('/api/v1/animal-species')).catch(() => {})
    await settle()

    expect(path()).toBe('/portefeuille')
  })
})
