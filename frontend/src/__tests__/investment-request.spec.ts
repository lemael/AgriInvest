import { describe, expect, it } from 'vitest'

import { button, click, field, follow, plain, submit, value } from './form'
import { fakeServer, json, open, problem, settle } from './open'
import { project } from './projects'

const PROJECT = 'GET /api/v1/projects/1'
const PROFILE = 'GET /api/v1/investors/me'
const CREATE = 'POST /api/v1/investors'
const UPDATE = 'PUT /api/v1/investors/me'
const REQUEST = 'POST /api/v1/projects/1/investment-requests'

const details = {
  type: 'INDIVIDUAL',
  name: 'Ngo',
  firstName: 'Awa',
  phone: '+237690000000',
  city: 'Douala',
  country: 'CM',
}
const need = project('1').fundingNeed

type Answers = Parameters<typeof fakeServer>[1]

function server(answers: Answers = {}, profile: object | null = { id: '9', ...details }) {
  let saved = profile
  return fakeServer('INVESTOR', {
    [PROJECT]: () => json(project('1')),
    [PROFILE]: () =>
      saved ? json(saved) : problem(404, 'investor-not-found', "Votre profil n'existe pas."),
    [CREATE]: (body) => json((saved = { id: '9', ...(body as object) }), 201),
    [UPDATE]: (body) => json((saved = { id: '9', ...(body as object) })),
    'GET /api/v1/investors/me/portfolio': () =>
      problem(404, 'investor-not-found', "Votre profil n'existe pas."),
    [REQUEST]: () => json({ id: '5', status: 'PENDING' }, 201),
    ...answers,
  })
}

const bodies = (requests: ReturnType<typeof fakeServer>, wanted: string) =>
  requests.filter(({ route }) => route === wanted).map(({ body }) => body)

describe("demande d'investissement", () => {
  it('se prépare, se vérifie puis s’envoie une seule fois', async () => {
    const requests = server()
    const { app, path } = await open('/projets/1')

    await follow(app, 'Investir')
    expect(path()).toBe('/projets/1/investir')
    expect(app.get('h1').text()).toBe('Investir')
    expect(app.get('main').text()).toContain('Projet 1')
    expect(plain(app.get('main form').text())).toContain('Entre 50 000 FCFA et 1 500 000 FCFA')

    await field(app, 'Montant (FCFA)').setValue('200 000')
    await submit(app)

    expect(bodies(requests, REQUEST)).toEqual([])
    expect(value(app, 'Vous prêtez')).toBe('200 000 FCFA')
    expect(value(app, 'Intérêt prévu (12 %)')).toBe('24 000 FCFA')
    expect(value(app, 'Total attendu')).toBe('224 000 FCFA')
    expect(value(app, 'Durée')).toBe('18 mois')
    expect(value(app, 'Remboursement')).toBe('Chaque mois')
    const main = app.get('main')
    expect(main.text()).toContain("AgriInvest ne prélève pas d'argent")
    expect(main.text()).toContain("n'est pas garanti")
    expect(document.activeElement).toBe(main.get('h2').element)

    await click(app, 'Envoyer la demande')

    expect(bodies(requests, REQUEST)).toEqual([{ amount: 200000 }])
    expect(app.get('main [role=status]').text()).toContain('Votre demande est envoyée.')
    expect(app.findAll('main button')).toHaveLength(0)
    await follow(app, 'Suivre ma demande')
    expect(path()).toBe('/portefeuille')
  })

  it('arrondit l’intérêt au franc le plus proche, comme le backend', async () => {
    const fundingNeed = { ...need, interestRatePercent: 7.25, minimumInvestment: 1 }
    server({ [PROJECT]: () => json(project('1', { fundingNeed })) })
    const { app } = await open('/projets/1/investir')

    await field(app, 'Montant (FCFA)').setValue('200')
    await submit(app)

    expect(value(app, 'Intérêt prévu (7,25 %)')).toBe('15 FCFA')
  })

  it('permet de changer le montant avant l’envoi', async () => {
    server()
    const { app } = await open('/projets/1/investir')
    await field(app, 'Montant (FCFA)').setValue('200000')
    await submit(app)

    await click(app, 'Modifier le montant')

    const amount = field(app, 'Montant (FCFA)')
    expect((amount.element as HTMLInputElement).value).toBe('200000')
    expect(document.activeElement).toBe(amount.element)
  })

  it.each([
    ['', 'Indiquez un montant en chiffres, sans virgule.'],
    ['12,5', 'Indiquez un montant en chiffres, sans virgule.'],
    ['49999', 'Le montant minimum est de 50 000 FCFA.'],
    ['1500001', 'Il ne reste que 1 500 000 FCFA à financer.'],
  ])('refuse le montant « %s » avant de l’envoyer', async (amount, message) => {
    server()
    const { app } = await open('/projets/1/investir')

    await field(app, 'Montant (FCFA)').setValue(amount)
    await submit(app)

    expect(plain(app.get('main form').text())).toContain(message)
    expect(document.activeElement).toBe(field(app, 'Montant (FCFA)').element)
  })

  it('accepte le reste exact quand il est inférieur au minimum', async () => {
    const fundingNeed = { ...need, remainingAmount: 20000 }
    server({ [PROJECT]: () => json(project('1', { fundingNeed })) })
    const { app } = await open('/projets/1/investir')
    expect(plain(app.get('main form').text())).toContain('Il reste 20 000 FCFA à financer')

    await field(app, 'Montant (FCFA)').setValue('20000')
    await submit(app)

    expect(value(app, 'Vous prêtez')).toBe('20 000 FCFA')
  })

  it.each([
    [409, 'investment-request-already-pending', 'Vous avez déjà une demande en attente.'],
    [422, 'amount-above-need', 'Le montant dépasse le reste à financer.'],
  ])('explique le refus « %s %s »', async (status, code, detail) => {
    server({ [REQUEST]: () => problem(status, code, detail) })
    const { app } = await open('/projets/1/investir')
    await field(app, 'Montant (FCFA)').setValue('200000')
    await submit(app)

    await click(app, 'Envoyer la demande')

    expect(app.get('[role=alert]').text()).toContain(detail)
    expect(button(app, 'Modifier le montant').exists()).toBe(true)
  })

  it("n'est pas proposée pour un projet entièrement financé", async () => {
    const fundingNeed = { ...need, remainingAmount: 0 }
    server({ [PROJECT]: () => json(project('1', { fundingNeed })) })
    const { app, router, path } = await open('/projets/1')
    expect(app.findAll('main a').map((link) => link.text())).not.toContain('Investir')

    await router.push('/projets/1/investir')
    await settle()

    expect(path()).toBe('/projets/1/investir')
    expect(app.get('main').text()).toContain('Ce projet est entièrement financé.')
    expect(app.find('main form').exists()).toBe(false)
  })

  it('explique un projet introuvable', async () => {
    server({ [PROJECT]: () => problem(404, 'project-not-found', "Ce projet n'existe pas.") })
    const { app } = await open('/projets/1/investir')

    expect(app.get('[role=alert]').text()).toContain("Ce projet n'existe pas.")
  })
})

describe("profil d'investisseur", () => {
  it('est demandé avant la première demande, puis ramène au projet', async () => {
    const requests = server({}, null)
    const { app, path } = await open('/projets/1/investir')

    expect(path()).toBe('/compte/profil?retour=/projets/1/investir')
    expect(app.get('h1').text()).toBe("Profil d'investisseur")
    expect(app.get('main').text()).toContain('avant votre première demande')

    await field(app, 'Un particulier').setValue(true)
    await field(app, 'Prénom').setValue('Awa')
    await field(app, 'Nom').setValue('Ngo')
    await field(app, 'Téléphone').setValue('+237 690 00 00 00')
    await field(app, 'Ville').setValue('Douala')
    expect((field(app, 'Pays').element as HTMLSelectElement).value).toBe('CM')
    await submit(app)

    expect(bodies(requests, CREATE)).toEqual([details])
    expect(path()).toBe('/projets/1/investir')
    expect(field(app, 'Montant (FCFA)').attributes('inputmode')).toBe('numeric')
  })

  it('une organisation a une raison sociale et pas de prénom', async () => {
    const requests = server({}, null)
    const { app, path } = await open('/compte/profil')

    await field(app, 'Un particulier').setValue(true)
    await field(app, 'Prénom').setValue('Awa')
    await field(app, 'Une organisation').setValue(true)
    expect(app.text()).not.toContain('Prénom')
    await field(app, 'Raison sociale').setValue('Coopérative de Dschang')
    await field(app, 'Téléphone').setValue('+237690000000')
    await field(app, 'Ville').setValue('Dschang')
    await field(app, 'Pays').setValue('FR')
    await submit(app)

    expect(bodies(requests, CREATE)).toEqual([
      {
        type: 'ORGANIZATION',
        name: 'Coopérative de Dschang',
        firstName: null,
        phone: '+237690000000',
        city: 'Dschang',
        country: 'FR',
      },
    ])
    expect(path()).toBe('/compte')
  })

  it('se modifie depuis le compte', async () => {
    const requests = server()
    const { app, path } = await open('/compte')

    await follow(app, "Mon profil d'investisseur")
    expect(path()).toBe('/compte/profil')
    expect((field(app, 'Nom').element as HTMLInputElement).value).toBe('Ngo')
    await field(app, 'Ville').setValue('Yaoundé')
    await submit(app)

    expect(bodies(requests, UPDATE)).toEqual([{ ...details, city: 'Yaoundé' }])
    expect(path()).toBe('/compte')
  })

  it('montre chaque erreur près de son champ', async () => {
    server({
      [UPDATE]: () =>
        problem(400, 'validation-failed', 'Invalide.', [
          { field: 'phone', message: 'Le téléphone est invalide.' },
        ]),
    })
    const { app } = await open('/compte/profil')

    await submit(app)

    expect(field(app, 'Téléphone').attributes('aria-invalid')).toBe('true')
    expect(app.text()).toContain('Le téléphone est invalide.')
    expect(document.activeElement).toBe(field(app, 'Téléphone').element)
  })

  it('explique à quoi servent ces informations', async () => {
    server()

    expect((await open('/compte/profil')).app.get('main').text()).toContain(
      "L'entreprise ne voit votre téléphone et votre adresse e-mail qu'après avoir accepté votre demande.",
    )
  })

  it("n'est pas proposé à une entreprise", async () => {
    fakeServer('COMPANY')
    const { app, router, path } = await open('/compte')
    expect(app.findAll('main a')).toHaveLength(0)

    await router.push('/compte/profil')
    expect(path()).toBe('/entreprise')
  })
})
