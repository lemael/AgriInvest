import { describe, expect, it } from 'vitest'

import type { components } from '@/types/api'

import { field, follow, submit, value } from './form'
import { fakeServer, json, open, problem } from './open'

type Profile = components['schemas']['CompanyProfile']

const ME = '/api/v1/companies/me'
const profile: Profile = {
  id: 'c1',
  name: 'AgroPlus',
  legalForm: 'SARL',
  sector: 'LIVESTOCK',
  subSector: 'Volaille',
  foundedOn: '2020-03-15',
  registrationNumber: 'RC-1',
  taxNumber: null,
  city: 'Bafoussam',
  region: 'WEST',
  country: 'CM',
  phone: '+237690000000',
  email: 'contact@example.com',
  website: 'https://example.com',
  managerName: 'Awa Ngo',
  employeeCount: 12,
  totalAreaHa: 2.5,
  verificationStatus: 'PENDING',
  rejectionReason: null,
}
const details = {
  name: 'AgroPlus',
  legalForm: 'SARL',
  sector: 'LIVESTOCK',
  subSector: 'Volaille',
  foundedOn: '2020-03-15',
  registrationNumber: 'RC-1',
  taxNumber: null,
  city: 'Bafoussam',
  region: 'WEST',
  phone: '+237690000000',
  email: 'contact@example.com',
  website: 'https://example.com',
  managerName: 'Awa Ngo',
  employeeCount: 12,
  totalAreaHa: 2.5,
}

const server = (changes: Partial<Profile> = {}, answers: Parameters<typeof fakeServer>[1] = {}) =>
  fakeServer('COMPANY', { [`GET ${ME}`]: () => json({ ...profile, ...changes }), ...answers })

describe('espace de l’entreprise', () => {
  it("s'ouvre sur une invitation à remplir le profil", async () => {
    fakeServer('COMPANY')
    const { app, path } = await open('/')

    expect(path()).toBe('/entreprise')
    expect(app.get('h1').text()).toBe('Mon entreprise')
    await follow(app, 'Remplir le profil')

    expect(path()).toBe('/entreprise/profil')
    expect(app.get('h1').text()).toBe("Profil de l'entreprise")
    expect(app.get('nav [aria-current]').text()).toBe('Entreprise')
  })

  it('sépare ce que voient les investisseurs du reste', async () => {
    server()
    const { app } = await open('/entreprise')
    const [shared, hidden] = app.findAll('main section')

    expect(shared!.text()).toContain('Visible par les investisseurs')
    for (const text of ['AgroPlus', 'Élevage', 'Bafoussam', 'Ouest', '15 mars 2020', '12', '2,5 ha'])
      expect(shared!.text()).toContain(text)
    expect(hidden!.text()).toContain('Privé')
    for (const text of ['SARL', 'Volaille', 'RC-1', '+237690000000', 'contact@example.com', 'Awa Ngo'])
      expect(hidden!.text()).toContain(text)
    expect(value(app, 'Numéro fiscal')).toBe('Non renseigné')
  })

  it.each([
    ['PENDING', "Votre entreprise attend sa vérification. Les investisseurs ne la voient pas encore."],
    ['VERIFIED', 'Votre entreprise est vérifiée. Les investisseurs peuvent la voir.'],
  ] as const)('explique le statut %s', async (verificationStatus, text) => {
    server({ verificationStatus })

    expect((await open('/entreprise')).app.get('[role=status]').text()).toBe(text)
  })

  it('mène aux projets', async () => {
    server({}, {
      'GET /api/v1/companies/me/projects': () =>
        json({ items: [], page: 0, size: 20, totalItems: 0 }),
    })
    const { app, path } = await open('/entreprise')
    await follow(app, 'Mes projets')

    expect(path()).toBe('/entreprise/projets')
  })

  it('montre le motif du refus et comment le corriger', async () => {
    server({ verificationStatus: 'REJECTED', rejectionReason: 'Le numéro est illisible.' })
    const text = (await open('/entreprise')).app.get('main').text()

    expect(text).toContain("Votre entreprise n'a pas été acceptée.")
    expect(text).toContain('Le numéro est illisible.')
    expect(text).toContain('Corrigez votre profil et enregistrez-le')
  })

  it('reste fermé aux autres rôles', async () => {
    fakeServer('INVESTOR')

    expect((await open('/entreprise')).path()).toBe('/projets')
  })
})

describe('profil de l’entreprise', () => {
  async function fill(app: Awaited<ReturnType<typeof open>>['app'], values: Record<string, string>) {
    for (const [name, text] of Object.entries(values)) await field(app, name).setValue(text)
  }

  it('crée le profil avec les seules informations obligatoires', async () => {
    let created: Profile | undefined
    const requests = fakeServer('COMPANY', {
      [`GET ${ME}`]: () =>
        created ? json(created) : problem(404, 'company-not-found', 'Pas encore créé.'),
      'POST /api/v1/companies': () => json((created = profile), 201),
    })
    const { app, path } = await open('/entreprise/profil')
    await fill(app, {
      "Nom de l'entreprise": 'AgroPlus',
      'Forme juridique': 'SARL',
      Secteur: 'LIVESTOCK',
      Ville: 'Bafoussam',
      Région: 'WEST',
    })
    await submit(app)

    expect(requests.find(({ route }) => route === 'POST /api/v1/companies')?.body).toEqual({
      name: 'AgroPlus',
      legalForm: 'SARL',
      sector: 'LIVESTOCK',
      subSector: null,
      foundedOn: null,
      registrationNumber: null,
      taxNumber: null,
      city: 'Bafoussam',
      region: 'WEST',
      phone: null,
      email: null,
      website: null,
      managerName: null,
      employeeCount: null,
      totalAreaHa: null,
    })
    expect(path()).toBe('/entreprise')
    expect(app.get('main').text()).toContain('attend sa vérification')
  })

  it('renvoie le profil sans rien perdre', async () => {
    const requests = server({}, { [`PUT ${ME}`]: () => json(profile) })
    const { app, path } = await open('/entreprise/profil')
    await submit(app)

    expect(requests.find(({ route }) => route === `PUT ${ME}`)?.body).toEqual(details)
    expect(path()).toBe('/entreprise')
  })

  it('accepte les écritures habituelles', async () => {
    const requests = server({}, { [`PUT ${ME}`]: () => json(profile) })
    const { app } = await open('/entreprise/profil')
    await fill(app, {
      Téléphone: '+237 690-00.00 00',
      'Site web': 'www.example.com',
      "Nombre d'employés": '1 200',
      'Superficie (hectares)': '10,25',
    })
    await submit(app)

    expect(requests.find(({ route }) => route === `PUT ${ME}`)?.body).toMatchObject({
      phone: '+237690000000',
      website: 'https://www.example.com',
      employeeCount: 1200,
      totalAreaHa: 10.25,
    })
  })

  it('explique les choix manquants et les nombres illisibles sans rien envoyer', async () => {
    const requests = fakeServer('COMPANY')
    const { app } = await open('/entreprise/profil')
    await fill(app, { "Nombre d'employés": 'douze', 'Superficie (hectares)': '-3' })
    await submit(app)

    for (const name of [
      'Forme juridique',
      'Secteur',
      'Région',
      "Nombre d'employés",
      'Superficie (hectares)',
    ])
      expect(field(app, name).attributes('aria-invalid'), name).toBe('true')
    expect(requests.every(({ route }) => route.startsWith('GET'))).toBe(true)
    expect(document.activeElement?.getAttribute('aria-invalid')).toBe('true')
  })

  it("montre l'erreur du serveur près de son champ", async () => {
    server(
      {},
      {
        [`PUT ${ME}`]: () =>
          problem(400, 'validation-failed', 'Invalide.', [
            { field: 'foundedOn', message: 'La date de création ne peut pas être dans le futur.' },
          ]),
      },
    )
    const { app } = await open('/entreprise/profil')
    await submit(app)

    expect(document.activeElement).toBe(field(app, 'Date de création').element)
    expect(app.get('main').text()).toContain('ne peut pas être dans le futur')
  })

  it.each([
    ['VERIFIED', true],
    ['PENDING', false],
  ] as const)('prévient qu’un changement d’identité relance la vérification (%s)', async (verificationStatus, warned) => {
    server({ verificationStatus })
    const text = (await open('/entreprise/profil')).app.get('main').text()

    expect(text.includes('sera vérifiée à nouveau')).toBe(warned)
  })
})
