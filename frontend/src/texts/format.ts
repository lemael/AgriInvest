const percent = new Intl.NumberFormat('fr-FR', { style: 'percent', maximumFractionDigits: 2 })
const longDate = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'long', timeZone: 'UTC' })

/** Par exemple « 1 500 000 FCFA ». */
export function formatMoney(amount: number, currency: string): string {
  return new Intl.NumberFormat('fr-FR', { style: 'currency', currency }).format(amount)
}

/** Le backend envoie 12 pour 12 %. */
export function formatPercent(rate: number): string {
  return percent.format(rate / 100)
}

/** Jour envoyé par l'API (« 2027-03-15 »), écrit « 15 mars 2027 ». Il ne dépend pas du fuseau horaire. */
export function formatDay(day: string): string {
  return longDate.format(new Date(`${day}T00:00:00Z`))
}

const localDate = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'long' })

/** Jour d'un instant envoyé par l'API (« 2027-01-15T12:00:00Z »), à l'heure du téléphone. */
export function formatInstant(instant: string): string {
  return localDate.format(new Date(instant))
}

export function formatMonths(count: number): string {
  return `${count} mois`
}

const number = new Intl.NumberFormat('fr-FR')

export function formatCount(count: number): string {
  return number.format(count)
}

/** Par exemple « 2,5 ha ». */
export function formatArea(hectares: number): string {
  return `${number.format(hectares)} ha`
}
