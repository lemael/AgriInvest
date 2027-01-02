import type { VueWrapper } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'

import type { components } from '@/types/api'

import { button, click, field, follow, plain, submit, value } from './form'
import { fakeServer, json, open, problem } from './open'

type Project = components['schemas']['ProjectSummary']

const OWN = '/api/v1/companies/me/projects'
const need: NonNullable<Project['fundingNeed']> = {
  amount: 1000000,
  remainingAmount: 1000000,
  minimumInvestment: 50000,
  interestRatePercent: 7.5,
  durationMonths: 12,
  repaymentMode: 'MONTHLY',
  currency: 'XAF',
  totalToRepay: 1075000,
  expenses: [
    { label: 'Bâtiment', amount: 800000 },
    { label: 'Poussins', amount: 200000 },
  ],
}
const project = (changes: Partial<Project> = {}): Project => ({
  id: '1',
  title: 'Poulailler',
  description: 'Agrandir le bâtiment.',
  status: 'DRAFT',
  publishedAt: null,
  withdrawnAt: null,
  fundingNeed: need,
  ...changes,
})
const published = { status: 'PUBLISHED', publishedAt: '2027-01-02T12:00:00Z' } as const

/** Garde le projet, comme le backend. */
function server(initial: Project, answers: Parameters<typeof fakeServer>[1] = {}) {
  let current = initial
  const change = (changes: Partial<Project>) => json((current = { ...current, ...changes }))
  return fakeServer('COMPANY', {
    [`GET ${OWN}`]: () => json({ items: [current], page: 0, size: 20, totalItems: 1 }),
    [`GET ${OWN}/1`]: () => json(current),
    [`POST ${OWN}`]: (body) => change(body as Partial<Project>),
    [`PUT ${OWN}/1`]: (body) => change(body as Partial<Project>),
    [`PUT ${OWN}/1/funding-need`]: (body) => change({ fundingNeed: { ...need, ...(body as object) } }),
    [`POST ${OWN}/1/publish`]: () => change(published),
    [`POST ${OWN}/1/withdraw`]: () => change({ status: 'WITHDRAWN', withdrawnAt: published.publishedAt }),
    [`GET ${OWN}/1/investment-requests`]: () =>
      json({ items: [], page: 0, size: 20, totalItems: 0 }),
    ...answers,
  })
}
const sent = (requests: ReturnType<typeof fakeServer>, route: string) =>
  requests.filter((request) => request.route === route).map(({ body }) => body)

/** Remplit la dépense numéro `index`. */
async function spend(app: VueWrapper, index: number, label: string, amount: string) {
  const [name, sum] = app.findAll('main fieldset')[index]!.findAll('input')
  await name!.setValue(label)
  await sum!.setValue(amount)
}

describe('projets de l’entreprise', () => {
  it('les montre avec leur état et leur montant', async () => {
    server(project(published))
    const { app, path } = await open('/entreprise/projets')

    expect(app.get('h1').text()).toBe('Mes projets')
    const card = app.get('main li')
    expect(card.text()).toContain('Poulailler')
    expect(card.text()).toContain('Publié')
    expect(plain(card.text())).toContain('1 000 000 FCFA')
    expect(app.get('nav [aria-current]').text()).toBe('Entreprise')
    await follow(app, 'Poulailler')
    await follow(app, 'Mes projets')
    expect(path()).toBe('/entreprise/projets')
  })

  it("s'ouvrent depuis « Mon entreprise », si le profil existe", async () => {
    fakeServer('COMPANY')
    const { app } = await open('/entreprise')

    expect(app.findAll('main a').map((link) => link.text())).not.toContain('Mes projets')
  })

  it('invite à créer le premier', async () => {
    server(project(), {
      [`GET ${OWN}`]: () => json({ items: [], page: 0, size: 20, totalItems: 0 }),
    })
    const { app, path } = await open('/entreprise/projets')
    expect(app.get('main').text()).toContain("Vous n'avez pas encore de projet.")

    await follow(app, 'Créer un projet')
    expect(path()).toBe('/entreprise/projets/nouveau')
  })

  it('restent fermés aux autres rôles', async () => {
    const requests = fakeServer('INVESTOR')

    expect((await open('/entreprise/projets/1')).path()).toBe('/projets')
    expect(requests.some(({ route }) => route.includes(OWN))).toBe(false)
  })
})

describe('brouillon', () => {
  it('se crée avec un titre et une description, puis demande le financement', async () => {
    const requests = server(project({ fundingNeed: null }))
    const { app, path } = await open('/entreprise/projets/nouveau')
    await field(app, 'Titre').setValue('Porcherie')
    await field(app, 'Description').setValue('Dix truies.')
    await submit(app)

    expect(sent(requests, `POST ${OWN}`)).toEqual([
      { title: 'Porcherie', description: 'Dix truies.' },
    ])
    expect(path()).toBe('/entreprise/projets/1/financement')
  })

  it('change de titre et de description', async () => {
    const requests = server(project())
    const { app, path } = await open('/entreprise/projets/1/presentation')
    expect((field(app, 'Titre').element as HTMLInputElement).value).toBe('Poulailler')
    await field(app, 'Titre').setValue('Grand poulailler')
    await submit(app)

    expect(sent(requests, `PUT ${OWN}/1`)).toEqual([
      { title: 'Grand poulailler', description: 'Agrandir le bâtiment.' },
    ])
    expect(path()).toBe('/entreprise/projets/1')
    expect(app.get('h1').text()).toBe('Grand poulailler')
  })

  it("montre l'erreur du serveur près de son champ", async () => {
    server(project(), {
      [`PUT ${OWN}/1`]: () =>
        problem(400, 'validation-failed', 'Invalide.', [
          { field: 'title', message: 'Le titre est obligatoire.' },
        ]),
    })
    const { app } = await open('/entreprise/projets/1/presentation')
    await submit(app)

    expect(document.activeElement).toBe(field(app, 'Titre').element)
    expect(app.get('main').text()).toContain('Le titre est obligatoire.')
  })

  it('ne se publie pas sans financement', async () => {
    server(project({ fundingNeed: null }))
    const { app } = await open('/entreprise/projets/1')
    const links = app.findAll('main a').map((link) => link.text())

    expect(links).toContain('Indiquer le financement')
    expect(links).not.toContain('Publier le projet')
  })
})

describe('besoin de financement', () => {
  async function fillTerms(app: VueWrapper) {
    await field(app, 'Montant minimum par investisseur (FCFA)').setValue('50 000')
    await field(app, 'Intérêt total (%)').setValue('7,5')
    await field(app, 'Durée (mois)').setValue('12')
    await field(app, 'Remboursement').setValue('MONTHLY')
  }

  it('calcule le montant recherché à partir des dépenses', async () => {
    const requests = server(project({ fundingNeed: null }))
    const { app, path } = await open('/entreprise/projets/1/financement')
    await spend(app, 0, 'Bâtiment', '800 000')
    await click(app, 'Ajouter une dépense')
    const added = app.findAll('main fieldset')[1]!.get('input')
    expect(document.activeElement).toBe(added.element)
    await spend(app, 1, 'Poussins', '200000')
    await fillTerms(app)

    expect(value(app, 'Montant recherché')).toBe('1 000 000 FCFA')
    expect(value(app, 'Total à rembourser')).toBe('1 075 000 FCFA')
    expect(app.get('main').text()).toContain('sur toute la durée du prêt')
    await submit(app)

    expect(sent(requests, `PUT ${OWN}/1/funding-need`)).toEqual([
      {
        amount: 1000000,
        minimumInvestment: 50000,
        interestRatePercent: 7.5,
        durationMonths: 12,
        repaymentMode: 'MONTHLY',
        expenses: need.expenses,
      },
    ])
    expect(path()).toBe('/entreprise/projets/1')
  })

  it('reprend les valeurs enregistrées et supprime une dépense', async () => {
    const requests = server(project())
    const { app } = await open('/entreprise/projets/1/financement')
    await click(app, 'Supprimer la dépense 1')
    expect(value(app, 'Montant recherché')).toBe('200 000 FCFA')
    expect(document.activeElement).toBe(button(app, 'Ajouter une dépense').element)
    // Il faut toujours au moins une dépense.
    expect(app.text()).not.toContain('Supprimer la dépense')
    await submit(app)

    expect(sent(requests, `PUT ${OWN}/1/funding-need`)).toMatchObject([
      { amount: 200000, interestRatePercent: 7.5, expenses: [{ label: 'Poussins', amount: 200000 }] },
    ])
  })

  it('explique chaque valeur impossible sans rien envoyer', async () => {
    const requests = server(project({ fundingNeed: null }))
    const { app } = await open('/entreprise/projets/1/financement')
    await spend(app, 0, ' ', '0')
    await field(app, 'Montant minimum par investisseur (FCFA)').setValue('abc')
    await field(app, 'Intérêt total (%)').setValue('100,5')
    await field(app, 'Durée (mois)').setValue('121')
    await submit(app)

    expect(app.findAll('main [aria-invalid=true]')).toHaveLength(6)
    expect(document.activeElement).toBe(app.get('main fieldset input').element)
    expect(requests.every(({ route }) => route.startsWith('GET'))).toBe(true)
  })

  it('refuse un minimum supérieur au montant recherché', async () => {
    server(project({ fundingNeed: null }))
    const { app } = await open('/entreprise/projets/1/financement')
    await spend(app, 0, 'Bâtiment', '40000')
    await fillTerms(app)
    await submit(app)

    expect(app.get('main').text()).toContain('ne peut pas dépasser le montant recherché')
  })
})

describe('publication', () => {
  it('montre un récapitulatif avant de publier', async () => {
    const requests = server(project())
    const { app, path } = await open('/entreprise/projets/1')
    await follow(app, 'Publier le projet')

    expect(path()).toBe('/entreprise/projets/1/publier')
    expect(app.get('h1').text()).toBe('Vérifiez avant de publier')
    const text = plain(app.get('main').text())
    for (const part of ['Poulailler', 'Agrandir le bâtiment.', '1 000 000 FCFA', '7,5 %', '12 mois', 'Poussins'])
      expect(text).toContain(part)
    expect(text).toContain('ne pourrez plus le modifier')
    expect(sent(requests, `POST ${OWN}/1/publish`)).toHaveLength(0)

    await click(app, 'Publier')

    expect(sent(requests, `POST ${OWN}/1/publish`)).toHaveLength(1)
    expect(path()).toBe('/entreprise/projets/1')
    expect(app.get('main').text()).toContain('Publié')
    expect(app.get('main').text()).not.toContain('Modifier')
  })

  it("explique pourquoi une entreprise pas encore vérifiée ne peut pas publier", async () => {
    server(project(), {
      [`POST ${OWN}/1/publish`]: () =>
        problem(422, 'company-not-verified', 'Votre entreprise doit être vérifiée.'),
    })
    const { app, path } = await open('/entreprise/projets/1/publier')
    await click(app, 'Publier')

    expect(app.get('[role=alert]').text()).toContain('Votre entreprise doit être vérifiée.')
    expect(path()).toBe('/entreprise/projets/1/publier')
  })

  it.each(['presentation', 'financement', 'publier'])(
    'un projet déjà publié ne passe plus par « %s »',
    async (step) => {
      server(project(published))

      expect((await open(`/entreprise/projets/1/${step}`)).path()).toBe('/entreprise/projets/1')
    },
  )

  it('se retire définitivement après confirmation', async () => {
    const requests = server(project(published))
    const { app } = await open('/entreprise/projets/1')
    await click(app, 'Retirer le projet')
    expect(app.get('main').text()).toContain('définitif')
    expect(document.activeElement).toBe(button(app, 'Retour').element)
    expect(sent(requests, `POST ${OWN}/1/withdraw`)).toHaveLength(0)

    await click(app, 'Oui, retirer')

    expect(sent(requests, `POST ${OWN}/1/withdraw`)).toHaveLength(1)
    expect(app.get('main').text()).toContain('Retiré')
    expect(app.findAll('main button')).toHaveLength(0)
  })
})
