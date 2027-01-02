import type { VueWrapper } from '@vue/test-utils'

import { settle } from './open'

/** Trouve un champ par son nom, comme une personne. */
export function field(app: VueWrapper, name: string) {
  const label = app.findAll('label').find((candidate) => candidate.text() === name)
  if (!label) throw new Error(`Champ absent : ${name}`)
  const id = label.attributes('for')
  return id ? app.get(`[id="${id}"]`) : label.get('input')
}

export function button(app: VueWrapper, name: string) {
  const found = app.findAll('main button').find((candidate) => candidate.text() === name)
  if (!found) throw new Error(`Bouton absent : ${name}`)
  return found
}

export async function click(app: VueWrapper, name: string) {
  await button(app, name).trigger('click')
  await settle()
}

export async function follow(app: VueWrapper, name: string) {
  const link = app.findAll('main a').find((candidate) => candidate.text() === name)
  if (!link) throw new Error(`Lien absent : ${name}`)
  await link.trigger('click')
  await settle()
}

export async function submit(app: VueWrapper) {
  await app.get('main form').trigger('submit')
  await settle()
}

/** Lit une valeur d'après son nom, avec des espaces ordinaires. */
export function value(app: VueWrapper, name: string) {
  const term = app.findAll('main dt').find((candidate) => plain(candidate.text()) === name)
  return term && plain(term.element.nextElementSibling?.textContent ?? '').trim()
}

export const plain = (text: string) => text.replace(/\s+/g, ' ')
