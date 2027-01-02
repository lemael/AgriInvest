import type { components } from '@/types/api'

type Company = components['schemas']['VerifiedCompany']
type FundingNeed = components['schemas']['FundingNeedSummary']

/* Une valeur ajoutée à l'API sans son nom en français est une erreur de types. */

export const sectors: Record<Company['sector'], string> = {
  AGRICULTURE: 'Agriculture',
  LIVESTOCK: 'Élevage',
}

export const legalForms: Record<components['schemas']['CompanyDetails']['legalForm'], string> = {
  SOLE_PROPRIETORSHIP: 'Entreprise individuelle',
  SARL: 'SARL',
  SA: 'SA',
  SAS: 'SAS',
  COOPERATIVE: 'Coopérative',
  GIC: "Groupe d'initiative commune (GIC)",
  OTHER: 'Autre',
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

export const projectStatuses: Record<components['schemas']['ProjectSummary']['status'], string> = {
  DRAFT: 'Brouillon',
  PUBLISHED: 'Publié',
  WITHDRAWN: 'Retiré',
}

type RequestStatus = components['schemas']['InvestmentRequestSummary']['status']

export const requestStatuses: Record<RequestStatus, string> = {
  PENDING: 'En attente de réponse',
  ACCEPTED: 'Acceptée',
  LENT: 'Prêt commencé',
  REJECTED: 'Refusée',
  CANCELLED: 'Annulée',
  UNPAID: "Abandonnée, car l'argent n'a pas été versé",
}

type InvestorType = components['schemas']['RequestingInvestor']['type']

export const investorTypes: Record<InvestorType, string> = {
  INDIVIDUAL: 'Un particulier',
  ORGANIZATION: 'Une organisation',
}

type PaymentStatus = components['schemas']['RepaymentSummary']['status']

export const paymentStatuses: Record<PaymentStatus, string> = {
  DECLARED: 'Attend votre réponse',
  CONFIRMED: 'Confirmé',
  DISPUTED: 'Contesté',
  CANCELLED: "Annulé par l'entreprise",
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
