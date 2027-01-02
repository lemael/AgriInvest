import type { VueWrapper } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'

import type { components } from '@/types/api'

import { button, click, plain } from './form'
import { fakeServer, json, open, problem } from './open'

type Request = components['schemas']['InvestmentRequestSummary']

const LIST = 'GET /api/v1/investors/me/investment-requests'
const TOTALS = 'GET /api/v1/investors/me/portfolio'
const CANCEL = 'POST /api/v1/investment-requests/1/cancel'

function request(id: string, changes: Partial<Request> = {}): Request {
  return {
    id,
    amount: 200000,
    currency: 'XAF',
    status: 'PENDING',
    createdAt: '2027-01-15T12:00:00Z',
    cancelledAt: null,
    decidedAt: null,
    rejectionReason: null,
    unpaidAt: null,
    disbursements: { confirmed: 0, unconfirmed: 0 },
    project: { id: `p${id}`, title: `Projet ${id}`, available: true },
    ...changes,
  }
}

function server(items: Request[], answers: Parameters<typeof fakeServer>[1] = {}) {
  return fakeServer('INVESTOR', {
    [TOTALS]: () => problem(404, 'investor-not-found', "Votre profil n'existe pas."),
    [LIST]: (_body, query) => {
      const [page, size] = [Number(query.get('page')), Number(query.get('size'))]
      const part = items.slice(page * size, (page + 1) * size)
      return json({ items: part, page, size, totalItems: items.length })
    },
    [CANCEL]: () => json(request('1', { status: 'CANCELLED' })),
    ...answers,
  })
}

const cards = (app: VueWrapper) => app.findAll('main li')

describe('mes demandes', () => {
  it('montre chaque demande, même sans investissement', async () => {
    server([request('1')])
    const { app } = await open('/portefeuille')

    expect(app.findAll('main h2').map((title) => title.text())).toContain('Mes demandes')
    const text = plain(cards(app)[0]!.text())
    for (const part of ['Projet 1', '200 000 FCFA', 'En attente de réponse', '15 janvier 2027']) {
      expect(text).toContain(part)
    }
    expect(cards(app)[0]!.get('a').attributes('href')).toBe('/projets/p1')
    expect(app.get('main').text()).toContain("Vous n'avez pas encore d'investissement.")
  })

  it.each([
    ['ACCEPTED', 'Acceptée'],
    ['LENT', 'Prêt commencé'],
    ['REJECTED', 'Refusée'],
    ['CANCELLED', 'Annulée'],
    ['UNPAID', "Abandonnée, car l'argent n'a pas été versé"],
  ] as const)('une demande %s est « %s » et ne s’annule plus', async (status, text) => {
    server([request('1', { status })])
    const { app } = await open('/portefeuille')

    expect(cards(app)[0]!.text()).toContain(text)
    expect(cards(app)[0]!.find('button').exists()).toBe(false)
  })

  it('donne le motif d’un refus', async () => {
    server([request('1', { status: 'REJECTED', rejectionReason: 'Besoin déjà couvert.' })])

    expect((await open('/portefeuille')).app.get('main li').text()).toContain(
      'Besoin déjà couvert.',
    )
  })

  it("garde le nom d'un projet qui n'est plus proposé, sans lien", async () => {
    server([request('1', { project: { id: 'p1', title: 'Projet 1', available: false } })])
    const card = (await open('/portefeuille')).app.get('main li')

    expect(card.find('a').exists()).toBe(false)
    expect(card.text()).toContain("Ce projet n'est plus proposé.")
  })

  it('annule une demande après confirmation', async () => {
    const requests = server([request('1'), request('2')])
    const { app } = await open('/portefeuille')
    const sent = () => requests.filter(({ route }) => route === CANCEL).length

    await click(app, 'Annuler la demande')
    expect(sent()).toBe(0)
    expect(document.activeElement).toBe(button(app, 'Non, la garder').element)
    await click(app, 'Non, la garder')
    expect(sent()).toBe(0)
    expect(document.activeElement).toBe(button(app, 'Annuler la demande').element)

    await click(app, 'Annuler la demande')
    await click(app, 'Oui, annuler')

    expect(sent()).toBe(1)
    expect(cards(app)[0]!.text()).toContain('Annulée')
    expect(cards(app)[1]!.text()).toContain('En attente de réponse')
    expect(document.activeElement).toBe(cards(app)[0]!.element)
  })

  it("si l'entreprise a répondu entre-temps, l'explique et montre le nouvel état", async () => {
    const items = [request('1')]
    server(items, {
      [CANCEL]: () => {
        items[0] = request('1', { status: 'ACCEPTED' })
        return problem(409, 'investment-request-not-pending', "Cette demande n'est plus en attente.")
      },
    })
    const { app } = await open('/portefeuille')

    await click(app, 'Annuler la demande')
    await click(app, 'Oui, annuler')

    expect(app.get('[role=alert]').text()).toContain("Cette demande n'est plus en attente.")
    expect(cards(app)[0]!.text()).toContain('Acceptée')
  })

  it('permet de recommencer une annulation coupée', async () => {
    server([request('1')], { [CANCEL]: () => Promise.reject(new TypeError()) })
    const { app } = await open('/portefeuille')

    await click(app, 'Annuler la demande')
    await click(app, 'Oui, annuler')

    expect(app.get('[role=alert]').text()).toContain('Connexion impossible.')
    expect(button(app, 'Oui, annuler').attributes('disabled')).toBeUndefined()
  })

  it('montre les cinq dernières, puis la suite', async () => {
    server(Array.from({ length: 7 }, (_, index) => request(`${index}`)))
    const { app } = await open('/portefeuille')
    expect(cards(app)).toHaveLength(5)

    await click(app, 'Voir plus de demandes')

    expect(cards(app)).toHaveLength(7)
  })

  it("ne s'affiche pas sans demande ou sans profil", async () => {
    server([], { [LIST]: () => problem(404, 'investor-not-found', "Votre profil n'existe pas.") })
    const { app } = await open('/portefeuille')

    expect(app.get('main').text()).not.toContain('Mes demandes')
    expect(app.find('[role=alert]').exists()).toBe(false)
  })
})
