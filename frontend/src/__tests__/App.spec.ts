import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'

import App from '@/App.vue'

describe('App', () => {
  it("présente le nom et le but de l'application", () => {
    const app = mount(App)

    expect(app.get('h1').text()).toBe('AgriInvest')
    expect(app.get('main').text()).toContain(
      "Découvrez et financez des entreprises agricoles et d'élevage.",
    )
  })
})
