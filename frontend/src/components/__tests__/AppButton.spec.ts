import { mount } from '@vue/test-utils'
import { describe, expect, it, vi } from 'vitest'

import AppButton from '@/components/AppButton.vue'

describe('AppButton', () => {
  it('affiche son texte et réagit au clic', async () => {
    const onClick = vi.fn()
    const button = mount(AppButton, { slots: { default: 'Investir' }, attrs: { onClick } })

    await button.trigger('click')

    expect(button.text()).toBe('Investir')
    expect(onClick).toHaveBeenCalledOnce()
  })

  it("n'envoie pas de formulaire sans qu'on le demande", () => {
    expect(mount(AppButton).attributes('type')).toBe('button')
    expect(mount(AppButton, { props: { type: 'submit' } }).attributes('type')).toBe('submit')
  })

  it('bloque un deuxième clic pendant le chargement, en gardant son texte', async () => {
    const onClick = vi.fn()
    const button = mount(AppButton, {
      props: { loading: true },
      slots: { default: 'Envoyer' },
      attrs: { onClick },
    })

    await button.trigger('click')

    expect(onClick).not.toHaveBeenCalled()
    expect(button.attributes('disabled')).toBeDefined()
    expect(button.attributes('aria-busy')).toBe('true')
    expect(button.text()).toBe('Envoyer')
  })

  it('peut être désactivé', () => {
    const button = mount(AppButton, { props: { disabled: true } })

    expect(button.attributes('disabled')).toBeDefined()
    expect(button.attributes('aria-busy')).toBeUndefined()
  })
})
