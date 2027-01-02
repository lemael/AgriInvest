import type { VueWrapper } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'

import { fakeServer, json, open, problem, settle } from './open'
import { catalog, project } from './projects'

const READ = 'GET /api/v1/projects/1'
const need = project('1').fundingNeed
const plain = (text: string) => text.replace(/\s+/g, ' ')

/** Lit une valeur d'après son nom. */
function value(app: VueWrapper, name: string) {
  const term = app.findAll('main dt').find((candidate) => candidate.text() === name)
  return term && plain(term.element.nextElementSibling?.textContent ?? '').trim()
}

describe("détail d'un projet", () => {
  it("s'ouvre depuis la liste et permet d'y revenir", async () => {
    fakeServer('INVESTOR', {
      'GET /api/v1/projects': catalog([project('1', { title: 'Poulailler' })]),
      [READ]: () => json(project('1', { title: 'Poulailler' })),
    })
    const { app, path } = await open('/projets?region=WEST')

    await app.get('main li h2 a').trigger('click')
    await settle()

    expect(path()).toBe('/projets/1')
    expect(app.findAll('h1').map((title) => title.text())).toEqual(['Poulailler'])
    expect(document.title).toBe('Poulailler – AgriInvest')
    expect(app.get('nav [aria-current]').text()).toBe('Projets')
  })

  it('présente le projet et son entreprise', async () => {
    fakeServer('INVESTOR', { [READ]: () => json(project('1')) })
    const { app } = await open('/projets/1')

    const main = app.get('main')
    expect(main.text()).toContain('Construire un poulailler.\nAcheter les poussins.')
    expect(main.text()).toContain('Bafoussam, Ouest')
    expect(main.get('a[href="/entreprises/7"]').text()).toBe('AgroPlus')
  })

  it('donne le montant recherché, ce qui est déjà financé et les conditions', async () => {
    fakeServer('INVESTOR', { [READ]: () => json(project('1')) })
    const { app } = await open('/projets/1')

    expect(value(app, 'Montant recherché')).toBe('2 000 000 FCFA')
    expect(value(app, 'Reste à financer')).toBe('1 500 000 FCFA')
    expect(value(app, 'Investissement minimum')).toBe('50 000 FCFA')
    expect(value(app, 'Intérêt total')).toBe('12 %')
    expect(value(app, 'Durée')).toBe('18 mois')
    expect(value(app, 'Remboursement')).toBe('Chaque mois')
    expect(value(app, "Total à rembourser par l'entreprise")).toBe('2 240 000 FCFA')
    expect(app.get('progress').attributes()).toMatchObject({ value: '25', max: '100' })
    expect(app.get('progress').element.parentElement?.textContent).toMatch(/25\s%\sfinancé/)
  })

  it("détaille l'utilisation des fonds", async () => {
    fakeServer('INVESTOR', { [READ]: () => json(project('1')) })
    const { app } = await open('/projets/1')

    expect(value(app, 'Bâtiment')).toBe('1 200 000 FCFA')
    expect(value(app, 'Poussins')).toBe('800 000 FCFA')
  })

  it.each([
    [1, '99 %'],
    [1999999, '0 %'],
  ])('ne dit jamais « 100 % » tant qu’il reste %s FCFA', async (remainingAmount, text) => {
    const fundingNeed = { ...need, remainingAmount }
    fakeServer('INVESTOR', { [READ]: () => json(project('1', { fundingNeed })) })
    const { app } = await open('/projets/1')

    expect(plain(app.get('main').text())).toContain(`${text} financé`)
  })

  it('signale un projet entièrement financé', async () => {
    const fundingNeed = { ...need, remainingAmount: 0 }
    fakeServer('INVESTOR', { [READ]: () => json(project('1', { fundingNeed })) })
    const { app } = await open('/projets/1')

    expect(app.get('main').text()).toContain('Ce projet est entièrement financé.')
  })

  it.each([
    [404, 'project-not-found', 'Ce projet est introuvable.'],
    [400, 'bad-request', 'Failed to convert'],
  ])("explique qu'un projet n'est plus disponible (%s)", async (status, code, detail) => {
    fakeServer('INVESTOR', { [READ]: () => problem(status, code, detail) })
    const { app } = await open('/projets/1')

    expect(app.get('h1').text()).toBe('Projet introuvable')
    expect(app.get('main a').attributes('href')).toBe('/projets')
    expect(document.title).toBe('Projet introuvable – AgriInvest')
  })

  it('permet de réessayer après une coupure', async () => {
    let broken = true
    fakeServer('INVESTOR', {
      [READ]: () => (broken ? Promise.reject(new TypeError()) : json(project('1'))),
    })
    const { app } = await open('/projets/1')
    expect(app.get('[role=alert]').text()).toContain('Connexion impossible.')

    broken = false
    await app.get('main button').trigger('click')
    await settle()

    expect(app.get('h1').text()).toBe('Projet 1')
    expect(app.find('[role=alert]').exists()).toBe(false)
  })

  it("passe d'un projet à l'autre sans mélanger leurs informations", async () => {
    fakeServer('INVESTOR', {
      [READ]: () => json(project('1')),
      'GET /api/v1/projects/2': () => json(project('2')),
    })
    const { app, router } = await open('/projets/1')

    await router.push('/projets/2')
    await settle()

    expect(app.get('h1').text()).toBe('Projet 2')
  })

  it('reste réservé aux investisseurs', async () => {
    fakeServer('COMPANY')

    expect((await open('/projets/1')).path()).toBe('/compte')
  })
})
