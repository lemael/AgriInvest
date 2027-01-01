import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'

import TextField from '@/components/TextField.vue'

describe('TextField', () => {
  it('relie le nom du champ à la zone de saisie', () => {
    const field = mount(TextField, { props: { label: 'Ville', modelValue: 'Douala' } })

    expect(field.get('label').text()).toBe('Ville')
    expect(field.get('label').attributes('for')).toBe(field.get('input').attributes('id'))
    expect(field.get('input').element.value).toBe('Douala')
  })

  it('transmet la saisie', async () => {
    const field = mount(TextField, { props: { label: 'Ville', modelValue: '' } })

    await field.get('input').setValue('Bafoussam')

    expect(field.emitted('update:modelValue')).toEqual([['Bafoussam']])
  })

  it('transmet les attributs à la zone de saisie', () => {
    const input = mount(TextField, {
      props: { label: 'E-mail', modelValue: '' },
      attrs: { type: 'email', autocomplete: 'email', required: true },
    }).get('input')

    expect(input.attributes()).toMatchObject({ type: 'email', autocomplete: 'email' })
    expect(input.attributes('required')).toBeDefined()
  })

  it("lit l'aide avec le champ", () => {
    const field = mount(TextField, {
      props: { label: 'Téléphone', modelValue: '', hint: 'Exemple : +237690000000' },
    })

    const input = field.get('input')
    expect(field.get(`[id="${input.attributes('aria-describedby')}"]`).text()).toBe(
      'Exemple : +237690000000',
    )
    expect(input.attributes('aria-invalid')).toBeUndefined()
  })

  it("signale l'erreur sans cacher l'aide", () => {
    const field = mount(TextField, {
      props: { label: 'Téléphone', modelValue: '12', hint: 'Exemple', error: 'Numéro invalide.' },
    })

    const input = field.get('input')
    const descriptions = input
      .attributes('aria-describedby')!
      .split(' ')
      .map((id) => field.get(`[id="${id}"]`).text())
    expect(descriptions).toEqual(['Numéro invalide.', 'Exemple'])
    expect(input.attributes('aria-invalid')).toBe('true')
  })

  it('ne décrit rien sans aide ni erreur', () => {
    const field = mount(TextField, { props: { label: 'Ville', modelValue: '' } })

    expect(field.get('input').attributes('aria-describedby')).toBeUndefined()
  })

  it('donne un identifiant différent à chaque champ', () => {
    const form = mount({
      components: { TextField },
      template: '<form><TextField label="A" model-value="" /><TextField label="B" model-value="" /></form>',
    })

    const ids = form.findAll('input').map((input) => input.attributes('id'))
    expect(new Set(ids).size).toBe(2)
  })
})
