import { describe, expect, it } from 'vitest'

import type { components } from '@/types/api'

import { button, click, plain, value } from './form'
import { fakeServer, json, open, problem } from './open'

type Investment = components['schemas']['Investment']
type Portfolio = components['schemas']['Portfolio']
type Loan = NonNullable<Investment['loan']>

const TOTALS = 'GET /api/v1/investors/me/portfolio'
const LIST = 'GET /api/v1/investors/me/investments'

const totals: Portfolio = {
  currency: 'XAF',
  investmentCount: 2,
  lateLoanCount: 0,
  lent: 300000,
  notStarted: 100000,
  repaid: 50000,
  remaining: 174000,
  overdue: 0,
  gain: 0,
}
const loan: Loan = {
  status: 'ONGOING',
  startedOn: '2027-01-15',
  totalToRepay: 224000,
  repayments: { confirmed: 50000, unconfirmed: 0 },
  remaining: 174000,
  overdue: 0,
  gain: 0,
  nextInstallment: { dueOn: '2027-03-15', amount: 18667, paid: 0, late: false },
}

function investment(id: string, changes: Partial<Investment> = {}): Investment {
  return {
    requestId: id,
    lent: 200000,
    currency: 'XAF',
    project: {
      id: `p${id}`,
      title: `Projet ${id}`,
      available: true,
      company: { id: 'c1', name: 'AgroPlus', verified: true },
    },
    loan,
    ...changes,
  }
}

function server(items: Investment[], portfolio: Partial<Portfolio> = {}) {
  return fakeServer('INVESTOR', {
    [TOTALS]: () => json({ ...totals, ...portfolio }),
    [LIST]: (_body, query) => {
      const page = Number(query.get('page'))
      const size = Number(query.get('size'))
      const part = items.slice(page * size, (page + 1) * size)
      return json({ items: part, page, size, totalItems: items.length })
    },
  })
}

describe('portefeuille', () => {
  it('résume les investissements', async () => {
    server([investment('1')])
    const { app } = await open('/portefeuille')

    expect(value(app, 'Argent prêté')).toBe('300 000 FCFA')
    expect(value(app, 'dont prêts pas encore commencés')).toBe('100 000 FCFA')
    expect(value(app, 'Déjà remboursé')).toBe('50 000 FCFA')
    expect(value(app, 'Encore attendu, sans garantie')).toBe('174 000 FCFA')
    expect(value(app, 'Gain reçu')).toBe('0 FCFA')
    expect(value(app, 'En retard')).toBeUndefined()
  })

  it('met les retards en évidence', async () => {
    server([investment('1', { loan: { ...loan, status: 'LATE', overdue: 18667 } })], {
      overdue: 18667,
      lateLoanCount: 1,
    })
    const { app } = await open('/portefeuille')

    expect(value(app, 'En retard')).toBe('18 667 FCFA')
    expect(plain(app.get('main li').text())).toContain('En retard de 18 667 FCFA')
  })

  it("montre l'état de chaque prêt", async () => {
    server([investment('1')])
    const { app } = await open('/portefeuille')

    const item = app.get('main li')
    const text = plain(item.text())
    expect(item.get('h3').text()).toBe('Projet 1')
    expect(item.get('h3 a').attributes('href')).toBe('/projets/p1')
    for (const part of [
      'AgroPlus',
      'En cours',
      'Prêté200 000 FCFA',
      'Remboursé50 000 FCFA sur 224 000 FCFA',
      'Prochaine échéance18 667 FCFA le 15 mars 2027',
    ]) {
      expect(text).toContain(part)
    }
  })

  it('une échéance en partie payée ne montre que le reste', async () => {
    const nextInstallment = { dueOn: '2027-03-01', amount: 18667, paid: 8667, late: false }
    server([investment('1', { loan: { ...loan, nextInstallment } })])

    expect(plain((await open('/portefeuille')).app.get('main li').text())).toContain(
      'Prochaine échéance10 000 FCFA le 1 mars 2027',
    )
  })

  it('explique un prêt qui n’a pas commencé et un prêt terminé', async () => {
    server([
      investment('1', { loan: null }),
      investment('2', {
        loan: { ...loan, status: 'REPAID', remaining: 0, gain: 24000, nextInstallment: null },
      }),
    ])
    const [waiting, done] = (await open('/portefeuille')).app.findAll('main li')

    expect(waiting!.text()).toContain('Pas encore commencé')
    expect(waiting!.text()).not.toContain('Prochaine échéance')
    expect(done!.text()).toContain('Remboursé')
    expect(plain(done!.text())).toContain('Gain24 000 FCFA')
  })

  it("garde visible un projet retiré ou une entreprise qui n'est plus vérifiée", async () => {
    const { project } = investment('1')
    server([
      investment('1', { project: { ...project, available: false } }),
      investment('2', {
        project: { ...project, available: false, company: { ...project.company, verified: false } },
      }),
    ])
    const [withdrawn, unverified] = (await open('/portefeuille')).app.findAll('main li')

    // Seul lien restant : les paiements. Ni le projet ni l'entreprise ne s'ouvrent.
    expect(withdrawn!.findAll('a').map((link) => link.attributes('href'))).toEqual([
      '/portefeuille/1',
    ])
    expect(withdrawn!.text()).toContain("Ce projet n'est plus proposé.")
    expect(unverified!.text()).toContain("Cette entreprise n'est plus vérifiée.")
  })

  it('charge la suite', async () => {
    server(Array.from({ length: 21 }, (_, index) => investment(`${index}`)))
    const { app } = await open('/portefeuille')
    expect(app.findAll('main li')).toHaveLength(20)

    await click(app, 'Voir plus')

    expect(app.findAll('main li')).toHaveLength(21)
    expect(document.activeElement).toBe(app.findAll('main li')[20]!.element)
  })

  it('invite à découvrir les projets quand il est vide', async () => {
    server([], { investmentCount: 0, lent: 0 })
    const { app } = await open('/portefeuille')

    expect(app.get('main').text()).toContain("Vous n'avez pas encore d'investissement.")
    expect(app.get('main a').attributes('href')).toBe('/projets')
    expect(app.find('main dl').exists()).toBe(false)
  })

  it('est vide, sans erreur, avant de remplir son profil', async () => {
    const missing = () => problem(404, 'investor-not-found', "Votre profil n'existe pas.")
    fakeServer('INVESTOR', { [TOTALS]: missing, [LIST]: missing })
    const { app } = await open('/portefeuille')

    expect(app.get('main').text()).toContain("Vous n'avez pas encore d'investissement.")
    expect(app.find('[role=alert]').exists()).toBe(false)
  })

  it('permet de réessayer après une coupure', async () => {
    let broken = true
    fakeServer('INVESTOR', {
      [TOTALS]: () => (broken ? Promise.reject(new TypeError()) : json(totals)),
      [LIST]: () =>
        broken
          ? Promise.reject(new TypeError())
          : json({ items: [investment('1')], page: 0, size: 20, totalItems: 1 }),
    })
    const { app } = await open('/portefeuille')
    expect(app.findAll('[role=alert]')).toHaveLength(1)
    expect(button(app, 'Réessayer').element).toBeTruthy()

    broken = false
    await click(app, 'Réessayer')

    expect(app.findAll('main li')).toHaveLength(1)
  })
})
