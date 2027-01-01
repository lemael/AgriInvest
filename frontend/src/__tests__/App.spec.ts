import { flushPromises, mount } from '@vue/test-utils'
import { afterEach, describe, expect, it } from 'vitest'
import { createMemoryHistory } from 'vue-router'

import App from '@/App.vue'
import { createAppRouter } from '@/router'

let unmount = () => {}
afterEach(() => unmount())

/** Ouvre l'application à cette adresse, comme un navigateur. */
async function open(path: string) {
  const router = createAppRouter(createMemoryHistory())
  await router.push(path)
  const app = mount(App, { global: { plugins: [router] }, attachTo: document.body })
  unmount = () => app.unmount()
  await flushPromises()
  return { app, router }
}

describe('App', () => {
  it("s'ouvre sur les projets, avec le nom et le but de l'application", async () => {
    const { app, router } = await open('/')

    expect(router.currentRoute.value.path).toBe('/projets')
    expect(app.get('header').text()).toBe('AgriInvest')
    expect(app.get('h1').text()).toBe('Projets à financer')
    expect(app.get('main').text()).toContain(
      "Découvrez et financez des entreprises agricoles et d'élevage.",
    )
  })

  it.each([
    ['/projets', 'Projets à financer', 'Projets'],
    ['/portefeuille', 'Mon portefeuille', 'Portefeuille'],
    ['/compte', 'Mon compte', 'Compte'],
    // Le profil d'une entreprise s'ouvre depuis un de ses projets.
    ['/entreprises/42', 'Entreprise', 'Projets'],
  ])('« %s » affiche « %s » et signale « %s » dans la barre', async (path, heading, tab) => {
    const { app } = await open(path)

    expect(app.findAll('h1').map((title) => title.text())).toEqual([heading])
    expect(app.findAll('nav [aria-current]').map((link) => link.text())).toEqual([tab])
    expect(document.title).toBe(`${heading} – AgriInvest`)
  })

  it('distingue la page ouverte de sa rubrique', async () => {
    const page = (await open('/projets')).app.get('nav [aria-current]')
    expect(page.attributes('aria-current')).toBe('page')
    unmount()

    const section = (await open('/entreprises/42')).app.get('nav [aria-current]')
    expect(section.attributes('aria-current')).toBe('true')
  })

  it('change de page avec la barre et y place le lecteur d’écran', async () => {
    const { app } = await open('/projets')
    const links = app.findAll('nav a')
    expect(links.map((link) => [link.text(), link.attributes('href')])).toEqual([
      ['Projets', '/projets'],
      ['Portefeuille', '/portefeuille'],
      ['Compte', '/compte'],
    ])

    await links[1]!.trigger('click')
    await flushPromises()

    expect(app.get('h1').text()).toBe('Mon portefeuille')
    expect(document.activeElement).toBe(app.get('main').element)
  })

  it("ne déplace pas le lecteur d'écran à l'ouverture", async () => {
    await open('/projets')

    expect(document.activeElement).toBe(document.body)
  })

  it('aide à revenir depuis une adresse inconnue', async () => {
    const { app } = await open('/inconnue')

    expect(app.get('h1').text()).toBe('Page introuvable')
    expect(app.find('nav [aria-current]').exists()).toBe(false)
    expect(app.get('main a').attributes('href')).toBe('/projets')
  })
})
