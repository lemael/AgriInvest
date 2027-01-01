import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'

import AlertMessage from '@/components/AlertMessage.vue'

describe('AlertMessage', () => {
  it('annonce une erreur immédiatement', () => {
    const message = mount(AlertMessage, {
      props: { variant: 'error' },
      slots: { default: 'Connexion impossible.' },
    })

    expect(message.attributes('role')).toBe('alert')
    // La couleur ne suffit pas à reconnaître une erreur.
    expect(message.text()).toBe('Erreur : Connexion impossible.')
  })

  it.each(['info', 'success'] as const)("annonce « %s » sans interrompre la lecture", (variant) => {
    const message = mount(AlertMessage, { props: { variant }, slots: { default: 'Profil enregistré.' } })

    expect(message.attributes('role')).toBe('status')
    expect(message.text()).toBe('Profil enregistré.')
  })
})
