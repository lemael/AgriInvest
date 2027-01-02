import { describe, expect, it } from 'vitest'

import { formatMoney, formatMonths, formatPercent } from '@/texts/format'

/** Les espaces insécables d'Intl sont remplacées, pour des attentes lisibles. */
const plain = (text: string) => text.replace(/\s/g, ' ')

describe('formats', () => {
  it('écrit les montants en francs CFA, sans décimales', () => {
    expect(plain(formatMoney(1500000, 'XAF'))).toBe('1 500 000 FCFA')
  })

  it.each([
    [12, '12 %'],
    [7.5, '7,5 %'],
    [0, '0 %'],
  ])('écrit le taux %s', (rate, text) => {
    expect(plain(formatPercent(rate))).toBe(text)
  })

  it('écrit les durées', () => {
    expect(formatMonths(1)).toBe('1 mois')
    expect(formatMonths(24)).toBe('24 mois')
  })
})
