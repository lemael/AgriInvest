import { describe, expect, it } from 'vitest'

import type { components } from '@/types/api'

import { button, click, field, follow, submit } from './form'
import { fakeServer, json, open, problem, settle } from './open'

type Review = components['schemas']['CompanyReview']

const LIST = '/api/v1/admin/companies'
const review = (changes: Partial<Review> = {}): Review => ({
  id: 'c1',
  version: 3,
  updatedAt: '2027-01-02T12:00:00Z',
  name: 'AgroPlus',
  legalForm: 'SARL',
  sector: 'LIVESTOCK',
  subSector: null,
  foundedOn: null,
  registrationNumber: 'RC-1',
  taxNumber: null,
  city: 'Bafoussam',
  region: 'WEST',
  country: 'CM',
  phone: null,
  email: null,
  website: null,
  managerName: 'Awa Ngo',
  employeeCount: null,
  totalAreaHa: null,
  verificationStatus: 'PENDING',
  rejectionReason: null,
  ...changes,
})

function server(companies: Review[], answers: Parameters<typeof fakeServer>[1] = {}) {
  return fakeServer('ADMIN', {
    [`GET ${LIST}`]: (_body, query) => {
      const items = companies.filter((c) => c.verificationStatus === query.get('status'))
      return json({ items, page: 0, size: 20, totalItems: items.length })
    },
    [`GET ${LIST}/c1`]: () => json(companies[0]),
    ...answers,
  })
}

describe('dossiers des entreprises', () => {
  it("s'ouvre sur les dossiers à vérifier", async () => {
    server([review(), review({ id: 'c2', name: 'Autre', verificationStatus: 'VERIFIED' })])
    const { app, path } = await open('/')

    expect(path()).toBe('/verifications')
    expect(app.get('h1').text()).toBe('Vérifications')
    const cards = app.findAll('main li')
    expect(cards).toHaveLength(1)
    expect(cards[0]!.text()).toContain('AgroPlus')
    expect(cards[0]!.text()).toContain('Élevage')
    expect(cards[0]!.text()).toContain('2 janvier 2027')
    expect(cards[0]!.get('a').attributes('href')).toBe('/verifications/c1')
  })

  it("change d'état et le garde dans l'adresse", async () => {
    server([review(), review({ id: 'c2', name: 'Autre', verificationStatus: 'VERIFIED' })])
    const { app, path, router } = await open('/verifications')

    await field(app, 'État des dossiers').setValue('verifies')
    await settle()

    expect(path()).toBe('/verifications?etat=verifies')
    expect(app.get('main ul').text()).toContain('Autre')
    expect(app.get('main ul').text()).not.toContain('AgroPlus')

    await router.push('/verifications?etat=inconnu')
    await settle()
    expect(app.get('main ul').text()).toContain('AgroPlus')
  })

  it('le dit quand il n’y a aucun dossier', async () => {
    server([])

    expect((await open('/verifications')).app.get('main').text()).toContain('Aucun dossier')
  })

  it.each(['COMPANY', 'INVESTOR'] as const)('reste fermé au rôle %s', async (role) => {
    const requests = fakeServer(role)
    await open('/verifications')
    await open('/verifications/c1')

    expect(requests.some(({ route }) => route.includes('/admin/'))).toBe(false)
  })
})

describe('décision sur une entreprise', () => {
  it('accepte la version lue, après confirmation', async () => {
    const approve = `POST ${LIST}/c1/approve`
    const requests = server([review()], {
      [approve]: () => json(review({ version: 4, verificationStatus: 'VERIFIED' })),
    })
    const { app } = await open('/verifications/c1')
    expect(app.get('h1').text()).toBe('AgroPlus')
    expect(app.get('main').text()).toContain('RC-1')
    expect(document.title).toBe('AgroPlus – AgriInvest')

    await click(app, "Accepter l'entreprise")
    expect(requests.some(({ route }) => route === approve)).toBe(false)
    expect(document.activeElement).toBe(button(app, 'Retour').element)
    await click(app, 'Oui, accepter')

    expect(requests.find(({ route }) => route === approve)?.body).toEqual({ version: 3 })
    expect(app.get('main [role=status]').text()).toContain('est vérifiée')
    expect(app.findAll('main button').map((found) => found.text())).toEqual([
      'Retirer la vérification',
    ])
  })

  it('refuse avec un motif que l’entreprise lira', async () => {
    const reject = `POST ${LIST}/c1/reject`
    const reason = 'Le numéro est illisible.'
    const requests = server([review()], {
      [reject]: () => json(review({ verificationStatus: 'REJECTED', rejectionReason: reason })),
    })
    const { app } = await open('/verifications/c1')

    await click(app, "Refuser l'entreprise")
    expect(document.activeElement).toBe(field(app, 'Motif').element)
    expect(app.get('main form').text()).toContain("L'entreprise lira ce motif")
    await field(app, 'Motif').setValue(reason)
    await submit(app)

    expect(requests.find(({ route }) => route === reject)?.body).toEqual({ version: 3, reason })
    expect(app.get('main').text()).toContain(reason)
    expect(app.findAll('main button').map((found) => found.text())).toEqual([
      "Accepter l'entreprise",
    ])
  })

  it('montre un motif refusé près de son champ', async () => {
    server([review()], {
      [`POST ${LIST}/c1/reject`]: () =>
        problem(400, 'validation-failed', 'Invalide.', [
          { field: 'reason', message: 'Le motif est obligatoire.' },
        ]),
    })
    const { app } = await open('/verifications/c1')
    await click(app, "Refuser l'entreprise")
    await submit(app)

    expect(field(app, 'Motif').attributes('aria-invalid')).toBe('true')
    expect(app.get('main form').text()).toContain('Le motif est obligatoire.')
  })

  it.each(['company-changed', 'decision-already-taken'])(
    'relit le dossier si la décision ne correspond plus (%s)',
    async (code) => {
      const companies = [review()]
      const requests = server(companies, {
        [`POST ${LIST}/c1/approve`]: () => {
          companies[0] = review({ version: 4, name: 'Nom changé' })
          return problem(409, code, 'Ce dossier a changé.')
        },
      })
      const { app } = await open('/verifications/c1')
      await click(app, "Accepter l'entreprise")
      await click(app, 'Oui, accepter')

      expect(app.get('[role=alert]').text()).toContain('Ce dossier a changé.')
      expect(app.get('h1').text()).toBe('Nom changé')
      // Il faut relire avant de décider à nouveau.
      await click(app, "Accepter l'entreprise")
      await click(app, 'Oui, accepter')
      expect(requests.at(-2)?.body).toEqual({ version: 4 })
    },
  )

  it('explique un dossier introuvable et permet de revenir', async () => {
    server([], {
      [`GET ${LIST}/c1`]: () => problem(404, 'company-not-found', "Cette entreprise n'existe pas."),
    })
    const { app, path } = await open('/verifications/c1')
    expect(app.get('[role=alert]').text()).toContain("Cette entreprise n'existe pas.")

    await follow(app, 'Retour aux dossiers')
    expect(path()).toBe('/verifications')
  })
})
