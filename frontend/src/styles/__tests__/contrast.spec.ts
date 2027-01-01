import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'

import { describe, expect, it } from 'vitest'

const css = readFileSync(resolve('src/styles/main.css'), 'utf8')

function luminance(color: string): number {
  const hex = css.match(new RegExp(`--color-${color}:\\s*#([0-9a-f]{6});`))?.[1]
  if (!hex) throw new Error(`Couleur absente : ${color}`)
  const [red, green, blue] = [0, 2, 4].map((start) => {
    const value = parseInt(hex.slice(start, start + 2), 16) / 255
    return value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4
  }) as [number, number, number]
  return 0.2126 * red + 0.7152 * green + 0.0722 * blue
}

function contrast(first: string, second: string): number {
  const [light, dark] = [luminance(first), luminance(second)].sort((a, b) => b - a) as [number, number]
  return (light + 0.05) / (dark + 0.05)
}

/** Seuils des règles d'accessibilité WCAG 2.2, niveau AA. */
describe('contraste des couleurs', () => {
  it.each([
    ['ink', 'ground'],
    ['ink', 'surface'],
    ['ink-soft', 'ground'],
    ['ink-soft', 'surface'],
    ['leaf', 'surface'],
    ['leaf', 'ground'],
    ['surface', 'leaf'],
    ['surface', 'leaf-dark'],
    ['leaf-dark', 'leaf-soft'],
    ['ink', 'maize'],
    ['danger', 'surface'],
    ['danger', 'danger-soft'],
  ])('le texte « %s » est lisible sur « %s »', (text, background) => {
    expect(contrast(text, background)).toBeGreaterThanOrEqual(4.5)
  })

  it.each([
    ['outline', 'surface'],
    ['outline', 'ground'],
    ['leaf', 'ground'],
    ['leaf', 'leaf-soft'],
  ])('le contour ou l\'icône « %s » est visible sur « %s »', (border, background) => {
    expect(contrast(border, background)).toBeGreaterThanOrEqual(3)
  })
})
