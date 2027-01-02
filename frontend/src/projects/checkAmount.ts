import { formatMoney } from '@/texts/format'
import type { components } from '@/types/api'

type FundingNeed = components['schemas']['FundingNeedSummary']

/** Limites d'une demande. Un reste inférieur au minimum peut être financé en entier, comme au backend. */
export function amountLimits({ minimumInvestment, remainingAmount }: FundingNeed) {
  return { min: Math.min(minimumInvestment, remainingAmount), max: remainingAmount }
}

/** Montant saisi en chiffres, ou `undefined`. « 200 000 » est accepté. */
export function parseAmount(text: string): number | undefined {
  const digits = text.replace(/\s/g, '')
  return /^\d{1,15}$/.test(digits) ? Number(digits) : undefined
}

/** Explique pourquoi ce montant est refusé, sinon `undefined`. */
export function refuseAmount(text: string, need: FundingNeed): string | undefined {
  const amount = parseAmount(text)
  const { min, max } = amountLimits(need)
  if (amount === undefined) return 'Indiquez un montant en chiffres, sans virgule.'
  if (amount < min) return `Le montant minimum est de ${formatMoney(min, need.currency)}.`
  if (amount > max) return `Il ne reste que ${formatMoney(max, need.currency)} à financer.`
  return undefined
}

/** Intérêt total prévu, arrondi au franc le plus proche, comme au backend. */
export function expectedInterest(amount: number, ratePercent: number): number {
  // Le taux a deux décimales au maximum : calculer en entiers évite les erreurs d'arrondi.
  return Math.round((amount * Math.round(ratePercent * 100)) / 10_000)
}
