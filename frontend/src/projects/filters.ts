import type { LocationQuery } from 'vue-router'

import { regions, repaymentModes, sectors } from '@/texts/labels'

/** Filtres tels qu'écrits dans l'adresse de la page, et dans les champs du formulaire. */
export const filterNames = ['secteur', 'region', 'min', 'max', 'duree', 'remboursement'] as const
export type Filters = Partial<Record<(typeof filterNames)[number], string>>

export const durations = ['6', '12', '24', '36', '60']

const isAmount = (value: string) => /^\d{1,12}$/.test(value)
const isValid: Record<keyof Filters, (value: string) => boolean> = {
  secteur: (value) => Object.hasOwn(sectors, value),
  region: (value) => Object.hasOwn(regions, value),
  min: isAmount,
  max: isAmount,
  duree: (value) => durations.includes(value),
  remboursement: (value) => Object.hasOwn(repaymentModes, value),
}

/** Garde seulement les valeurs connues : une adresse peut être modifiée à la main. */
export function readFilters(values: LocationQuery | Filters): Filters {
  const filters: Filters = {}
  for (const name of filterNames) {
    const value = values[name]
    if (typeof value === 'string' && isValid[name](value)) filters[name] = value
  }
  return filters
}

/** Traduit les filtres en paramètres de l'API. */
export function toApiQuery(filters: Filters) {
  return {
    sector: filters.secteur as keyof typeof sectors | undefined,
    region: filters.region as keyof typeof regions | undefined,
    minAmount: toNumber(filters.min),
    maxAmount: toNumber(filters.max),
    maxDurationMonths: toNumber(filters.duree),
    repaymentMode: filters.remboursement as keyof typeof repaymentModes | undefined,
  }
}

function toNumber(value?: string): number | undefined {
  return value === undefined ? undefined : Number(value)
}
