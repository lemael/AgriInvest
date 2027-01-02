import type { components } from '@/types/api'

type Company = components['schemas']['VerifiedCompany']
type FundingNeed = components['schemas']['FundingNeedSummary']

/* Une valeur ajoutée à l'API sans son nom en français est une erreur de types. */

export const sectors: Record<Company['sector'], string> = {
  AGRICULTURE: 'Agriculture',
  LIVESTOCK: 'Élevage',
}

export const regions: Record<Company['region'], string> = {
  ADAMAWA: 'Adamaoua',
  CENTRE: 'Centre',
  EAST: 'Est',
  FAR_NORTH: 'Extrême-Nord',
  LITTORAL: 'Littoral',
  NORTH: 'Nord',
  NORTHWEST: 'Nord-Ouest',
  WEST: 'Ouest',
  SOUTH: 'Sud',
  SOUTHWEST: 'Sud-Ouest',
}

export const loanStatuses: Record<components['schemas']['LoanProgress']['status'], string> = {
  ONGOING: 'En cours',
  LATE: 'En retard',
  REPAID: 'Remboursé',
}

export const repaymentModes: Record<FundingNeed['repaymentMode'], string> = {
  MONTHLY: 'Chaque mois',
  AT_END: 'En une fois, à la fin',
}
