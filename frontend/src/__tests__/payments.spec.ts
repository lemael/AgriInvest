import { describe, expect, it } from 'vitest'

import type { components } from '@/types/api'

import { button, click, field, plain, submit } from './form'
import { fakeServer, json, open, problem } from './open'

type Disbursement = components['schemas']['DisbursementSummary']
type Repayment = components['schemas']['RepaymentSummary']

const API = '/api/v1/investment-requests/1'
const common = {
  currency: 'XAF',
  declaredAt: '2027-02-01T12:00:00Z',
  answeredAt: null,
  disputeReason: null,
  status: 'DECLARED' as const,
}
const disbursement = (changes: Partial<Disbursement> = {}): Disbursement => ({
  id: 'd1',
  amount: 200000,
  receivedOn: '2027-01-20',
  ...common,
  ...changes,
})
const repayment = (changes: Partial<Repayment> = {}): Repayment => ({
  id: 'r1',
  amount: 15000,
  repaidOn: '2027-02-10',
  ...common,
  ...changes,
})

const page = (items: object[]) => json({ items, page: 0, size: 20, totalItems: items.length })
const request = {
  id: '1',
  amount: 200000,
  currency: 'XAF',
  status: 'LENT',
  createdAt: '2027-01-15T12:00:00Z',
  rejectionReason: null,
  disbursements: { confirmed: 0, unconfirmed: 200000 },
  project: { id: 'p1', title: 'Poulailler', available: true },
}

function server(
  data: { disbursements?: Disbursement[]; repayments?: Repayment[] },
  answers: Parameters<typeof fakeServer>[1] = {},
) {
  return fakeServer('INVESTOR', {
    'GET /api/v1/investors/me/investment-requests': () => page([request]),
    [`GET ${API}/disbursements`]: () => page(data.disbursements ?? []),
    [`GET ${API}/repayments`]: () => page(data.repayments ?? []),
    ...answers,
  })
}

describe('versements et remboursements', () => {
  it('distingue l’argent versé de l’argent remboursé', async () => {
    server({ disbursements: [disbursement()], repayments: [repayment()] })
    const { app } = await open('/portefeuille/1')

    expect(app.get('h1').text()).toBe('Versements et remboursements')
    expect(app.get('main').text()).toContain('Poulailler')
    const [paid, received] = app.findAll('main section')
    expect(paid!.get('h2').text()).toBe('Vos versements')
    expect(plain(paid!.get('li').text())).toContain('200 000 FCFA')
    expect(paid!.get('li').text()).toContain('20 janvier 2027')
    expect(received!.get('h2').text()).toBe('Remboursements reçus')
    expect(plain(received!.get('li').text())).toContain('15 000 FCFA')
    expect(received!.get('li').text()).toContain('10 février 2027')
    expect(app.get('nav [aria-current]').text()).toBe('Portefeuille')
  })

  it.each([
    ['disbursements', "J'ai bien versé cette somme", 'd1', disbursement],
    ['repayments', "J'ai bien reçu cette somme", 'r1', repayment],
  ] as const)('confirme après vérification (%s)', async (kind, label, id, make) => {
    const confirm = `POST ${API}/${kind}/${id}/confirm`
    const requests = server(
      { [kind]: [make()] },
      { [confirm]: () => json(make({ status: 'CONFIRMED' })) },
    )
    const sent = () => requests.filter(({ route }) => route === confirm).length
    const { app } = await open('/portefeuille/1')

    await click(app, label)
    expect(sent()).toBe(0)
    expect(app.get('main li').text()).toContain('Vous ne pourrez plus changer cette réponse.')
    expect(document.activeElement).toBe(button(app, 'Retour').element)

    await click(app, 'Oui, confirmer')

    expect(sent()).toBe(1)
    expect(app.get('main li').text()).toContain('Confirmé')
    expect(app.find('main li button').exists()).toBe(false)
    expect(document.activeElement).toBe(app.get('main li').element)
  })

  it.each([
    ['disbursements', 'd1', disbursement],
    ['repayments', 'r1', repayment],
  ] as const)('conteste avec un motif (%s)', async (kind, id, make) => {
    const dispute = `POST ${API}/${kind}/${id}/dispute`
    const requests = server(
      { [kind]: [make()] },
      {
        [dispute]: (body) =>
          json(make({ status: 'DISPUTED', disputeReason: (body as { reason: string }).reason })),
      },
    )
    const { app } = await open('/portefeuille/1')

    await click(app, 'Contester')
    expect(document.activeElement).toBe(field(app, 'Pourquoi contestez-vous ?').element)
    await field(app, 'Pourquoi contestez-vous ?').setValue('Le montant est faux.')
    await submit(app)

    expect(requests.find(({ route }) => route === dispute)?.body).toEqual({
      reason: 'Le montant est faux.',
    })
    expect(app.get('main li').text()).toContain('Contesté')
    expect(app.get('main li').text()).toContain('Le montant est faux.')
    // Une contestation peut encore se régler.
    expect(app.findAll('main li button').map((found) => found.text())).toEqual([
      kind === 'repayments' ? "J'ai bien reçu cette somme" : "J'ai bien versé cette somme",
      'Changer le motif',
    ])
  })

  it('montre un motif refusé près de son champ', async () => {
    server(
      { repayments: [repayment()] },
      {
        [`POST ${API}/repayments/r1/dispute`]: () =>
          problem(400, 'validation-failed', 'Invalide.', [
            { field: 'reason', message: 'Expliquez pourquoi vous contestez ce paiement.' },
          ]),
      },
    )
    const { app } = await open('/portefeuille/1')
    await click(app, 'Contester')
    await submit(app)

    const reason = field(app, 'Pourquoi contestez-vous ?')
    expect(reason.attributes('aria-invalid')).toBe('true')
    expect(app.get('main li').text()).toContain('Expliquez pourquoi')
  })

  it("si l'entreprise a annulé entre-temps, l'explique et montre le nouvel état", async () => {
    const data = { repayments: [repayment()] }
    server(data, {
      [`POST ${API}/repayments/r1/confirm`]: () => {
        data.repayments = [repayment({ status: 'CANCELLED' })]
        return problem(409, 'repayment-closed', 'Ce remboursement est déjà confirmé ou annulé.')
      },
    })
    const { app } = await open('/portefeuille/1')
    await click(app, "J'ai bien reçu cette somme")
    await click(app, 'Oui, confirmer')

    expect(app.get('[role=alert]').text()).toContain('déjà confirmé ou annulé')
    expect(app.get('main li').text()).toContain("Annulé par l'entreprise")
    expect(app.find('main li button').exists()).toBe(false)
  })

  it('le dit quand rien n’est encore déclaré', async () => {
    server({})
    const text = (await open('/portefeuille/1')).app.get('main').text()

    expect(text).toContain("L'entreprise n'a encore déclaré aucun versement.")
    expect(text).toContain("L'entreprise n'a encore déclaré aucun remboursement.")
  })

  it('explique une demande introuvable', async () => {
    const missing = () =>
      problem(404, 'investment-request-not-found', "Cette demande n'existe pas.")
    server({}, {
      [`GET ${API}/disbursements`]: missing,
      [`GET ${API}/repayments`]: missing,
    })

    expect((await open('/portefeuille/1')).app.get('[role=alert]').text()).toContain(
      "Cette demande n'existe pas.",
    )
  })
})

describe('accès depuis le portefeuille', () => {
  it('signale une demande acceptée avec de l’argent pas encore confirmé', async () => {
    server(
      {},
      {
        'GET /api/v1/investors/me/portfolio': () =>
          problem(404, 'investor-not-found', "Votre profil n'existe pas."),
        'GET /api/v1/investors/me/investment-requests': () =>
          page([
            { ...request, status: 'ACCEPTED' },
            { ...request, id: '2', status: 'PENDING' },
          ]),
      },
    )
    const { app } = await open('/portefeuille')
    const [accepted, pending] = app.findAll('main li')

    expect(plain(accepted!.text())).toContain('200 000 FCFA de versements à confirmer')
    const links = accepted!.findAll('a').map((link) => [link.text(), link.attributes('href')])
    expect(links).toContainEqual(['Versements et remboursements', '/portefeuille/1'])
    expect(pending!.text()).not.toContain('Versements et remboursements')
  })

  it('signale les remboursements pas encore confirmés d’un prêt', async () => {
    const loan = {
      status: 'ONGOING',
      startedOn: '2027-01-15',
      totalToRepay: 224000,
      repayments: { confirmed: 0, unconfirmed: 15000 },
      remaining: 224000,
      overdue: 0,
      gain: 0,
      nextInstallment: null,
    }
    const company = { id: 'c1', name: 'AgroPlus', verified: true }
    const project = { ...request.project, company }
    fakeServer('INVESTOR', {
      'GET /api/v1/investors/me/portfolio': () =>
        json({
          currency: 'XAF',
          investmentCount: 1,
          lateLoanCount: 0,
          lent: 200000,
          notStarted: 0,
          repaid: 0,
          remaining: 224000,
          overdue: 0,
          gain: 0,
        }),
      'GET /api/v1/investors/me/investments': () =>
        page([{ requestId: '1', currency: 'XAF', lent: 200000, project, loan }]),
    })
    const card = (await open('/portefeuille')).app.get('main li')

    expect(plain(card.text())).toContain('15 000 FCFA de remboursements à confirmer')
    expect(card.findAll('a').map((link) => link.attributes('href'))).toContain('/portefeuille/1')
  })
})
