import { cleanPhone } from '@/texts/phone'
import type { components } from '@/types/api'

import type { CompanyProfile } from './companyProfile'

type Details = components['schemas']['CompanyDetails']

/** Ce que contiennent les champs : toujours du texte, vide si l'information manque. */
export type FormValues = Record<keyof Details, string>
type Errors = Partial<Record<keyof Details, string>>

export function toForm(profile: CompanyProfile | null): FormValues {
  const text = (name: keyof Details) => String(profile?.[name] ?? '')
  return {
    name: text('name'),
    legalForm: text('legalForm'),
    sector: text('sector'),
    subSector: text('subSector'),
    foundedOn: text('foundedOn'),
    registrationNumber: text('registrationNumber'),
    taxNumber: text('taxNumber'),
    city: text('city'),
    region: text('region'),
    phone: text('phone'),
    email: text('email'),
    website: text('website'),
    managerName: text('managerName'),
    employeeCount: text('employeeCount'),
    totalAreaHa: text('totalAreaHa').replace('.', ','),
  }
}

/** Erreurs que l'API ne peut pas expliquer : un choix absent, ou un texte à la place d'un nombre. */
export function checkForm(values: FormValues): Errors {
  const errors: Errors = {}
  if (!values.legalForm) errors.legalForm = 'Choisissez la forme juridique.'
  if (!values.sector) errors.sector = 'Choisissez le secteur.'
  if (!values.region) errors.region = 'Choisissez la région.'
  if (!/^\d{0,9}$/.test(compact(values.employeeCount))) {
    errors.employeeCount = 'Indiquez un nombre entier, par exemple 12.'
  }
  if (!/^(\d{1,10}([.,]\d{1,2})?)?$/.test(compact(values.totalAreaHa))) {
    errors.totalAreaHa = 'Indiquez un nombre avec deux décimales au maximum, par exemple 2,5.'
  }
  return errors
}

/** À appeler seulement si `checkForm` ne trouve aucune erreur. */
export function toDetails(values: FormValues): Details {
  const area = compact(values.totalAreaHa).replace(',', '.')
  const website = values.website.trim()
  return {
    name: values.name,
    legalForm: values.legalForm as Details['legalForm'],
    sector: values.sector as Details['sector'],
    subSector: optional(values.subSector),
    foundedOn: optional(values.foundedOn),
    registrationNumber: optional(values.registrationNumber),
    taxNumber: optional(values.taxNumber),
    city: values.city,
    region: values.region as Details['region'],
    phone: optional(cleanPhone(values.phone)),
    email: optional(values.email),
    // On écrit souvent « www.exemple.com », que l'API refuse.
    website: optional(/^www\./i.test(website) ? `https://${website}` : website),
    managerName: optional(values.managerName),
    employeeCount: toNumber(compact(values.employeeCount)),
    totalAreaHa: toNumber(area),
  }
}

const compact = (text: string) => text.replace(/\s/g, '')
const optional = (text: string) => text.trim() || null
const toNumber = (text: string) => (text ? Number(text) : null)
