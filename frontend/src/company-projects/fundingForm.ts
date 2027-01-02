import { parseAmount } from '@/projects/checkAmount'
import type { components } from '@/types/api'

import type { FundingNeedDetails, OwnProject } from './ownProjects'

type RepaymentMode = components['schemas']['FundingNeedDetails']['repaymentMode']

/** Ce que contiennent les champs : toujours du texte. */
export interface FundingValues {
  /** `key` suit chaque dépense à l'écran quand une autre est supprimée. */
  expenses: { key: number; label: string; amount: string }[]
  minimumInvestment: string
  interestRatePercent: string
  durationMonths: string
  repaymentMode: RepaymentMode | ''
}

/** `expenses.0.label` pour le nom de la première dépense. */
type Errors = Record<string, string>

/** Limite du backend pour un montant. */
const MAX_AMOUNT = 999_999_999_999_999
export const MAX_EXPENSES = 50

let lastKey = 0
export const newExpense = (label = '', amount = '') => ({ key: ++lastKey, label, amount })

export function toFundingForm(need: OwnProject['fundingNeed']): FundingValues {
  return {
    expenses: need
      ? need.expenses.map(({ label, amount }) => newExpense(label, String(amount)))
      : [newExpense()],
    minimumInvestment: String(need?.minimumInvestment ?? ''),
    interestRatePercent: String(need?.interestRatePercent ?? '').replace('.', ','),
    durationMonths: String(need?.durationMonths ?? ''),
    repaymentMode: need?.repaymentMode ?? '',
  }
}

/** Le montant recherché est toujours le total des dépenses. Une dépense illisible compte pour zéro. */
export function totalExpenses({ expenses }: FundingValues): number {
  return expenses.reduce((total, { amount }) => total + (parseAmount(amount) ?? 0), 0)
}

/** Taux saisi, par exemple « 7,5 », ou `undefined`. */
export function parseRate(text: string): number | undefined {
  const digits = text.replace(/[\s%]/g, '').replace(',', '.')
  const rate = /^\d{1,3}(\.\d{1,2})?$/.test(digits) ? Number(digits) : undefined
  return rate !== undefined && rate <= 100 ? rate : undefined
}

export function checkFunding(values: FundingValues): Errors {
  const errors: Errors = {}
  values.expenses.forEach(({ label, amount }, index) => {
    if (!label.trim()) errors[`expenses.${index}.label`] = 'Écrivez à quoi sert cet argent.'
    if (!parseAmount(amount)) errors[`expenses.${index}.amount`] = 'Indiquez un montant en chiffres.'
  })
  const minimum = parseAmount(values.minimumInvestment)
  const total = totalExpenses(values)
  if (!minimum) errors.minimumInvestment = 'Indiquez un montant en chiffres.'
  else if (total > 0 && minimum > total) {
    errors.minimumInvestment = 'Le minimum ne peut pas dépasser le montant recherché.'
  }
  if (total > MAX_AMOUNT) errors.amount = 'Le montant recherché est trop grand.'
  if (parseRate(values.interestRatePercent) === undefined) {
    errors.interestRatePercent = 'Indiquez un taux entre 0 et 100, par exemple 7,5.'
  }
  const months = parseAmount(values.durationMonths)
  if (!months || months > 120) errors.durationMonths = 'Indiquez une durée entre 1 et 120 mois.'
  if (!values.repaymentMode) errors.repaymentMode = 'Choisissez le mode de remboursement.'
  return errors
}

/** À appeler seulement si `checkFunding` ne trouve aucune erreur. */
export function toFundingNeed(values: FundingValues): FundingNeedDetails {
  return {
    amount: totalExpenses(values),
    minimumInvestment: parseAmount(values.minimumInvestment)!,
    interestRatePercent: parseRate(values.interestRatePercent)!,
    durationMonths: parseAmount(values.durationMonths)!,
    repaymentMode: values.repaymentMode as RepaymentMode,
    expenses: values.expenses.map(({ label, amount }) => ({ label, amount: parseAmount(amount)! })),
  }
}
