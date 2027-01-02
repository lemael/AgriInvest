import { describe, expect, it } from 'vitest'

import type { components } from '@/types/api'

import { button, click, field, plain, submit, value } from './form'
import { fakeServer, json, open, problem } from './open'

type Received = components['schemas']['ReceivedRequest']
type Status = components['schemas']['ProjectSummary']['status']

const PROJECT = '/api/v1/companies/me/projects/1'
const LIST = `${PROJECT}/investment-requests`
const request = (changes: Partial<Received> = {}): Received => ({
  id: 'r1',
  amount: 200000,
  currency: 'XAF',
  status: 'PENDING',
  createdAt: '2027-01-02T12:00:00Z',
  decidedAt: null,
  unpaidAt: null,
  rejectionReason: null,
  disbursements: { confirmed: 0, unconfirmed: 0 },
  investor: {
    type: 'INDIVIDUAL',
    firstName: 'Awa',
    name: 'Ngo',
    city: 'Douala',
    country: 'CM',
    phone: null,
    email: null,
  },
  ...changes,
})
const accepted = request({
  status: 'ACCEPTED',
  investor: { ...request().investor, phone: '+237690000000', email: 'awa@example.com' },
})

function server(
  requests: Received[],
  answers: Parameters<typeof fakeServer>[1] = {},
  status: Status = 'PUBLISHED',
) {
  return fakeServer('COMPANY', {
    [`GET ${PROJECT}`]: () =>
      json({
        id: '1',
        title: 'Poulailler',
        description: 'Agrandir.',
        status,
        publishedAt: null,
        withdrawnAt: null,
        fundingNeed: {
          amount: 1000000,
          remainingAmount: 1000000,
          minimumInvestment: 50000,
          interestRatePercent: 7.5,
          durationMonths: 12,
          repaymentMode: 'MONTHLY',
          currency: 'XAF',
          totalToRepay: 1075000,
          expenses: [{ label: 'Bâtiment', amount: 1000000 }],
        },
      }),
    [`GET ${LIST}`]: () =>
      json({ items: requests, page: 0, size: 20, totalItems: requests.length }),
    ...answers,
  })
}
const page = '/entreprise/projets/1'

describe('demandes reçues', () => {
  it("montrent l'investisseur sans ses coordonnées", async () => {
    server([request()])
    const { app } = await open(page)
    const card = app.get('main li')

    expect(app.get('main').text()).toContain('Demandes reçues')
    for (const text of ['Awa Ngo', 'Un particulier', 'Douala, Cameroun', '200 000 FCFA', '2 janvier 2027'])
      expect(plain(card.text())).toContain(text)
    expect(card.text()).toContain('après votre accord')
    expect(card.find('a').exists()).toBe(false)
  })

  it('montrent les coordonnées après l’accord', async () => {
    server([accepted])
    const card = (await open(page)).app.get('main li')

    expect(card.findAll('a').map((link) => link.attributes('href'))).toEqual([
      'tel:+237690000000',
      'mailto:awa@example.com',
    ])
    expect(card.find('button').exists()).toBe(false)
  })

  it("s'acceptent en entier après confirmation", async () => {
    const accept = `POST ${LIST}/r1/accept`
    const requests = server([request()], { [accept]: () => json(accepted) })
    const sent = () => requests.filter(({ route }) => route === accept).length
    const { app } = await open(page)
    await click(app, 'Accepter')
    expect(app.get('main li').text()).toContain('définitive')
    expect(document.activeElement).toBe(button(app, 'Retour').element)
    expect(sent()).toBe(0)

    await click(app, 'Oui, accepter')

    expect(sent()).toBe(1)
    expect(app.get('main li').text()).toContain('+237690000000')
    expect(value(app, 'Reste à financer')).toBe('800 000 FCFA')
    expect(document.activeElement).toBe(app.get('main li').element)
  })

  it('se refusent avec un motif', async () => {
    const reject = `POST ${LIST}/r1/reject`
    const reason = 'Le montant est trop élevé.'
    const requests = server([request()], {
      [reject]: () => json(request({ status: 'REJECTED', rejectionReason: reason })),
    })
    const { app } = await open(page)
    await click(app, 'Refuser')
    expect(app.get('main li').text()).toContain("L'investisseur lira ce motif")
    await field(app, 'Motif').setValue(reason)
    await submit(app)

    expect(requests.find(({ route }) => route === reject)?.body).toEqual({ reason })
    expect(app.get('main li').text()).toContain('Refusée')
    expect(app.get('main li').text()).toContain(reason)
    expect(value(app, 'Reste à financer')).toBe('1 000 000 FCFA')
  })

  it('montrent un motif refusé près de son champ', async () => {
    server([request()], {
      [`POST ${LIST}/r1/reject`]: () =>
        problem(400, 'validation-failed', 'Invalide.', [
          { field: 'reason', message: 'Le motif est obligatoire.' },
        ]),
    })
    const { app } = await open(page)
    await click(app, 'Refuser')
    await submit(app)

    expect(document.activeElement).toBe(field(app, 'Motif').element)
    expect(app.get('main li').text()).toContain('Le motif est obligatoire.')
  })

  it("expliquent qu'une demande dépasse le reste à financer", async () => {
    server([request()], {
      [`POST ${LIST}/r1/accept`]: () =>
        problem(422, 'amount-above-need', 'Le montant dépasse le reste à financer.'),
    })
    const { app } = await open(page)
    await click(app, 'Accepter')
    await click(app, 'Oui, accepter')

    expect(app.get('main li [role=alert]').text()).toContain('dépasse le reste à financer')
  })

  it("se relisent si l'investisseur a annulé entre-temps", async () => {
    const received = [request()]
    server(received, {
      [`POST ${LIST}/r1/accept`]: () => {
        received.pop()
        return problem(409, 'investment-request-not-pending', "Cette demande n'attend plus.")
      },
    })
    const { app } = await open(page)
    await click(app, 'Accepter')
    await click(app, 'Oui, accepter')

    expect(app.get('[role=alert]').text()).toContain("Cette demande n'attend plus.")
    expect(app.find('main li').exists()).toBe(false)
  })

  it('ne peuvent plus être acceptées si le projet est retiré', async () => {
    server([request()], {}, 'WITHDRAWN')
    const { app } = await open(page)

    expect(app.findAll('main li button').map((found) => found.text())).toEqual(['Refuser'])
  })

  it('le disent quand il n’y en a pas', async () => {
    server([])

    expect((await open(page)).app.get('main').text()).toContain('Aucune demande pour le moment.')
  })

  it("n'existent pas pour un brouillon", async () => {
    const requests = server([], {}, 'DRAFT')
    const { app } = await open(page)

    expect(app.get('main').text()).not.toContain('Demandes reçues')
    expect(requests.some(({ route }) => route.endsWith('investment-requests'))).toBe(false)
  })
})
