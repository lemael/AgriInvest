import type { VueWrapper } from '@vue/test-utils'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { fakeServer, json, open, problem, settle } from './open'
import { catalog, project } from './projects'

const LIST = 'GET /api/v1/projects'
const plain = (text: string) => text.replace(/\s+/g, ' ')
const many = (count: number) => Array.from({ length: count }, (_, index) => project(`${index + 1}`))

afterEach(() => vi.useRealTimers())

function button(app: VueWrapper, name: string) {
  const found = app.findAll('main button').find((candidate) => candidate.text() === name)
  if (!found) throw new Error(`Bouton absent : ${name}`)
  return found
}

function field(app: VueWrapper, name: string) {
  const label = app.findAll('label').find((candidate) => candidate.text() === name)
  if (!label) throw new Error(`Champ absent : ${name}`)
  return app.get(`[id="${label.attributes('for')}"]`)
}

async function click(app: VueWrapper, name: string) {
  await button(app, name).trigger('click')
  await settle()
}

const titles = (app: VueWrapper) => app.findAll('main li h2').map((title) => title.text())
const lists = (requests: ReturnType<typeof fakeServer>) =>
  requests.filter(({ route }) => route === LIST).map(({ query }) => query)

describe('liste des projets', () => {
  it("résume chaque projet pour aider à choisir", async () => {
    fakeServer('INVESTOR', { [LIST]: catalog([project('1', { title: 'Poulailler' })]) })
    const { app } = await open('/projets')

    expect(titles(app)).toEqual(['Poulailler'])
    const card = plain(app.get('main li').text())
    for (const text of ['AgroPlus', 'Bafoussam, Ouest', '1 500 000 FCFA', '12 %', '18 mois']) {
      expect(card).toContain(text)
    }
    expect(app.get('main [role=status]').text()).toBe('1 projet')
  })

  it('charge la suite sans répéter un projet', async () => {
    const all = many(25)
    fakeServer('INVESTOR', { [LIST]: catalog(all) })
    const { app } = await open('/projets')
    expect(titles(app)).toHaveLength(20)
    expect(app.get('main [role=status]').text()).toBe('25 projets')

    // Un nouveau projet décale les pages : le vingtième revient en tête de la suite.
    all.unshift(project('nouveau'))
    await click(app, 'Voir plus')

    expect(titles(app)).toEqual(many(25).map(({ title }) => title))
    expect(app.findAll('main button').map((found) => found.text())).not.toContain('Voir plus')
  })

  it('place le lecteur d’écran sur le premier projet ajouté', async () => {
    fakeServer('INVESTOR', { [LIST]: catalog(many(25)) })
    const { app } = await open('/projets')

    await click(app, 'Voir plus')

    expect(document.activeElement).toBe(app.findAll('main li')[20]!.element)
  })

  it('garde les projets affichés si la suite échoue', async () => {
    const answer = catalog(many(25))
    let broken = true
    fakeServer('INVESTOR', {
      [LIST]: (body, query) =>
        broken && query.get('page') === '1'
          ? problem(500, 'internal-server-error', 'Une erreur inattendue est survenue.')
          : answer(body, query),
    })
    const { app } = await open('/projets')

    await click(app, 'Voir plus')
    expect(app.get('[role=alert]').text()).toContain('Une erreur inattendue est survenue.')
    expect(titles(app)).toHaveLength(20)

    broken = false
    await click(app, 'Voir plus')
    expect(titles(app)).toHaveLength(25)
    expect(app.find('[role=alert]').exists()).toBe(false)
  })

  it('permet de réessayer si la liste ne charge pas', async () => {
    let broken = true
    fakeServer('INVESTOR', {
      [LIST]: (body, query) =>
        broken ? Promise.reject(new TypeError()) : catalog(many(1))(body, query),
    })
    const { app } = await open('/projets')
    expect(app.get('[role=alert]').text()).toContain('Connexion impossible.')

    broken = false
    await click(app, 'Réessayer')

    expect(titles(app)).toEqual(['Projet 1'])
  })

  it("le dit s'il n'y a aucun projet", async () => {
    fakeServer('INVESTOR')

    expect((await open('/projets')).app.get('main').text()).toContain(
      'Aucun projet à financer pour le moment.',
    )
  })
})

describe('filtres', () => {
  it("s'appliquent, se gardent dans l'adresse et se comptent", async () => {
    const requests = fakeServer('INVESTOR', { [LIST]: catalog(many(1)) })
    const { app, path } = await open('/projets')
    expect(app.find('main form').exists()).toBe(false)

    await click(app, 'Filtrer')
    expect(button(app, 'Filtrer').attributes('aria-expanded')).toBe('true')
    await field(app, 'Secteur').setValue('LIVESTOCK')
    await field(app, 'Région').setValue('WEST')
    await field(app, 'Montant recherché, au minimum (FCFA)').setValue('100000')
    await field(app, 'Montant recherché, au maximum (FCFA)').setValue('5000000')
    await field(app, 'Durée').setValue('24')
    await field(app, 'Remboursement').setValue('AT_END')
    await app.get('main form').trigger('submit')
    await settle()

    expect(path()).toBe(
      '/projets?secteur=LIVESTOCK&region=WEST&min=100000&max=5000000&duree=24&remboursement=AT_END',
    )
    const sent = new URLSearchParams(lists(requests).at(-1))
    expect(Object.fromEntries(sent)).toEqual({
      sector: 'LIVESTOCK',
      region: 'WEST',
      minAmount: '100000',
      maxAmount: '5000000',
      maxDurationMonths: '24',
      repaymentMode: 'AT_END',
      page: '0',
      size: '20',
    })
    expect(app.find('main form').exists()).toBe(false)
    expect(document.activeElement).toBe(button(app, 'Filtrer (6)').element)
  })

  it("se retrouvent depuis l'adresse, avec « Voir plus » et avec le bouton « Retour »", async () => {
    const requests = fakeServer('INVESTOR', { [LIST]: catalog(many(25)) })
    const { app, router, path } = await open('/projets?region=WEST')

    await click(app, 'Filtrer (1)')
    expect((field(app, 'Région').element as HTMLSelectElement).value).toBe('WEST')
    await click(app, 'Voir plus')
    expect(lists(requests).at(-1)).toBe('region=WEST&page=1&size=20')

    await click(app, 'Effacer les filtres')
    expect(path()).toBe('/projets')
    expect(lists(requests).at(-1)).toBe('page=0&size=20')

    router.back()
    await settle()
    expect(path()).toBe('/projets?region=WEST')
    expect(lists(requests).at(-1)).toBe('region=WEST&page=0&size=20')
  })

  it("ignorent une valeur inconnue dans l'adresse", async () => {
    const requests = fakeServer('INVESTOR')
    const { app } = await open('/projets?region=MARS&min=-5&duree=abc&secteur=LIVESTOCK&max=')

    expect(lists(requests)).toEqual(['sector=LIVESTOCK&page=0&size=20'])
    expect(button(app, 'Filtrer (1)').exists()).toBe(true)
  })

  it('se vident facilement quand rien ne correspond', async () => {
    fakeServer('INVESTOR')
    const { app, path } = await open('/projets?region=WEST')
    expect(app.get('main').text()).toContain('Aucun projet ne correspond à ces filtres.')

    await click(app, 'Effacer les filtres')

    expect(path()).toBe('/projets')
  })

  it('une réponse en retard ne remplace pas la dernière demande', async () => {
    let answerLate = (_response: Response) => {}
    fakeServer('INVESTOR', {
      [LIST]: (_body, query) =>
        query.get('region') === 'EAST'
          ? new Promise((resolve) => (answerLate = resolve))
          : json({ items: [project('ouest')], page: 0, size: 20, totalItems: 1 }),
    })
    const { app, router } = await open('/projets?region=EAST')
    await router.push('/projets?region=WEST')
    await settle()

    answerLate(json({ items: [project('est')], page: 0, size: 20, totalItems: 1 }))
    await settle()

    expect(titles(app)).toEqual(['Projet ouest'])
  })
})

describe('retour sur la liste', () => {
  it('garde les projets déjà chargés, puis les actualise après cinq minutes', async () => {
    const requests = fakeServer('INVESTOR', { [LIST]: catalog(many(25)) })
    const { app, router } = await open('/projets')
    await click(app, 'Voir plus')

    await router.push('/compte?region=WEST')
    await router.push('/projets')
    await settle()
    expect(titles(app)).toHaveLength(25)
    expect(lists(requests)).toHaveLength(2)

    await router.push('/compte')
    vi.useFakeTimers({ toFake: ['Date'], now: Date.now() + 6 * 60_000 })
    await router.push('/projets')
    await settle()
    expect(lists(requests)).toHaveLength(3)
  })
})
